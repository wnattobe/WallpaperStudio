package com.wallpaperstudio.app.wallpaper

import android.content.Context
import android.graphics.BitmapFactory
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.PowerManager
import com.wallpaperstudio.app.data.SampleArtwork
import com.wallpaperstudio.app.data.SampleWallpapers
import com.wallpaperstudio.app.data.local.AppDatabase
import com.wallpaperstudio.app.data.local.RotationHistoryEntity
import com.wallpaperstudio.app.data.prefs.RotationStatusStore
import com.wallpaperstudio.app.data.prefs.SettingsRepository
import com.wallpaperstudio.app.domain.model.ArtCategory
import com.wallpaperstudio.app.domain.model.DailyArtwork
import com.wallpaperstudio.app.domain.model.DailyWallpaperConfig
import com.wallpaperstudio.app.domain.model.LocalRotationSource
import com.wallpaperstudio.app.domain.model.MuseumArtwork
import com.wallpaperstudio.app.domain.model.MuseumSourceId
import com.wallpaperstudio.app.domain.model.RotationStage
import com.wallpaperstudio.app.domain.model.RotationStatus
import com.wallpaperstudio.app.domain.model.WallpaperCategory
import com.wallpaperstudio.app.domain.model.WallpaperItem
import com.wallpaperstudio.app.museum.ArtworkMetadataCache
import com.wallpaperstudio.app.museum.MuseumGraph
import com.wallpaperstudio.app.util.suspendRunCatching
import com.wallpaperstudio.app.worker.DailyRotationEngine
import com.wallpaperstudio.app.worker.RotationCandidatePager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.IOException

data class RotationResult(
    val ok: Boolean,
    val stage: RotationStage,
    val message: String,
    val providerId: String = "",
    val itemId: String = "",
    val target: String = "",
    val status: RotationStatus
)

/**
 * The single production rotation pipeline. The scheduled worker, "Şimdi Test Et"
 * and "Şimdi Değiştir" all call [rotate], so no shortcut can bypass provider
 * selection, validation, duplicate prevention or the wallpaper apply step.
 *
 * Only [DailyWallpaperConfig] is read here: legacy AutoChangeSettings is gone
 * from the runtime path entirely.
 */
class DailyWallpaperRepository(private val context: Context) {
    private val settings = SettingsRepository(context)
    private val db = AppDatabase.get(context.applicationContext)
    private val statusStore = RotationStatusStore(context)
    private val media = MuseumGraph.media(context)
    private val applier = ArtworkWallpaperApplier(context)
    private val localApplier = ApplyInteractor(context)

    val status: RotationStatus get() = statusStore.status.value

    private sealed class Candidate {
        data class Remote(val art: MuseumArtwork) : Candidate()
        data class Local(val item: WallpaperItem) : Candidate()
        data class Bundled(val art: DailyArtwork) : Candidate()
    }

    private data class Wrapped(
        val key: String,
        val provider: String,
        val category: String,
        val candidate: Candidate
    )

    /**
     * @param homeOnly forces `FLAG_SYSTEM` only. Used by QA so the lock screen is
     *   never touched; production callers leave it false and honour saved targets.
     *
     * All callers (scheduled worker, manual buttons and QA bridge) share one
     * non-reentrant lock so two rotations can never race each other into
     * WallpaperManager, history and the status store.
     */
    suspend fun rotate(
        configOverride: DailyWallpaperConfig? = null,
        homeOnly: Boolean = false
    ): RotationResult {
        if (!ROTATION_MUTEX.tryLock()) {
            val s = statusStore.update(
                RotationStage.SKIPPED,
                "Başka bir rotasyon zaten çalışıyor; bu tetikleme atlandı."
            )
            return RotationResult(false, s.stage, s.message, status = s)
        }
        return try {
            rotateInternal(configOverride, homeOnly)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.e(TAG, "rotation failed", e)
            val s = statusStore.update(RotationStage.FAILED, e.message ?: "Rotasyon tamamlanamadı")
            RotationResult(false, s.stage, s.message, status = s)
        } finally {
            ROTATION_MUTEX.unlock()
        }
    }

    private suspend fun rotateInternal(
        configOverride: DailyWallpaperConfig? = null,
        homeOnly: Boolean = false
    ): RotationResult {
        val config = configOverride ?: settings.dailyWallpaper.first()

        // Keys are decrypted asynchronously on cold start. WorkManager can start
        // the pipeline before Application.onCreate's loader finishes; querying the
        // registry early would silently drop every key-gated provider.
        MuseumGraph.credentials.ready.first { it }

        fun stage(s: RotationStage, msg: String, provider: String = "", item: String = "", target: String = ""): RotationStatus {
            android.util.Log.i("RotationPipeline", "${s.name}: $msg")
            return statusStore.update(s, msg, providerId = provider, itemId = item, target = target)
        }

        if (!config.enabled) {
            val s = stage(RotationStage.CONFIG, "Otomatik değişim kapalı; hiçbir işlem yapılmadı.")
            return RotationResult(false, s.stage, s.message, status = s)
        }
        stage(RotationStage.CONFIG, "Ayarlar okundu: ${config.frequency.label}, ${config.strategy.label}.")

        val power = context.getSystemService(PowerManager::class.java)
        if (config.pauseOnBatterySaver && power?.isPowerSaveMode == true) {
            val s = stage(RotationStage.CONSTRAINTS, "Pil tasarrufu açık; rotasyon duraklatıldı.")
            return RotationResult(false, s.stage, s.message, status = s)
        }
        val online = isOnline(config)
        stage(RotationStage.CONSTRAINTS, if (online) "Ağ kullanılabilir." else "Çevrimdışı; yerel adaylar aranacak.")

        if (!config.hasSources) {
            val s = stage(RotationStage.SOURCES, "Hiçbir kaynak seçilmedi; mevcut duvar kâğıdı korundu.")
            return RotationResult(false, s.stage, s.message, status = s)
        }
        stage(
            RotationStage.SOURCES,
            "Seçili kaynaklar: ${(config.sourceKeys + config.localSourceKeys).joinToString(", ")}"
        )

        val since = System.currentTimeMillis() - DailyRotationEngine.DUPLICATE_WINDOW_DAYS * 86_400_000L
        val history = db.rotationHistoryDao().recent("static", since)
        val recentHashes = history.map { it.contentHash }.toSet()

        // Query providers concurrently (bounded) so one slow museum cannot make
        // the whole background rotation linear in the number of sources.
        val eligible = ArrayList<MuseumArtwork>()
        val failures = ArrayList<String>()
        coroutineScope {
            val gate = Semaphore(MAX_CONCURRENT_SOURCES)
            config.sourceKeys.map { key ->
                async { gate.withPermit { fetchFromProvider(key, config, online, recentHashes) } }
            }.awaitAll().forEach { (items, failure) ->
                eligible += items
                if (failure != null) failures += failure
            }
        }

        val localCandidates = if (online || config.localSourceKeys.isNotEmpty()) {
            localCandidates(config)
        } else emptyList()

        val all = ArrayList<Wrapped>()
        eligible.forEach { art ->
            all += Wrapped(
                key = DailyRotationEngine.hash(art.source.key, art.sourceId),
                provider = art.source.key,
                category = art.category.name,
                candidate = Candidate.Remote(art)
            )
        }
        localCandidates.forEach { w -> all += w }

        if (all.isEmpty()) {
            val reason = when {
                failures.isNotEmpty() -> failures.joinToString(" · ")
                !online && config.sourceKeys.isNotEmpty() -> "çevrimdışı ve indirilmiş geçerli görsel yok"
                else -> "uygun görsel bulunamadı"
            }
            val s = stage(
                if (online && failures.isNotEmpty()) RotationStage.FAILED else RotationStage.SKIPPED,
                "Bu taramada yeni ve kullanılabilir eser bulunamadı: $reason"
            )
            return RotationResult(false, s.stage, s.message, status = s)
        }
        stage(
            RotationStage.METADATA,
            "${all.size} uygun aday bulundu." +
                if (failures.isEmpty()) "" else " Başarısız kaynaklar: ${failures.joinToString(" · ")}"
        )

        val chosen = DailyRotationEngine.pick(
            candidates = all,
            recent = history,
            strategy = config.strategy,
            keyOf = { it.key },
            providerOf = { it.provider },
            categoryOf = { it.category }
        )
        if (chosen == null) {
            val s = stage(
                RotationStage.METADATA,
                "Son 30 günde tekrar edilmeyen aday kalmadı; mevcut duvar kâğıdı korundu."
            )
            return RotationResult(false, s.stage, s.message, status = s)
        }

        val url = when (val c = chosen.candidate) {
            is Candidate.Remote -> c.art.imageLargeOrThumb()
            else -> "yerel içerik"
        }
        if (url.isNullOrBlank()) {
            val s = stage(RotationStage.URL, "Seçilen eserin görsel adresi yok.", chosen.provider, chosen.key)
            return RotationResult(false, s.stage, s.message, chosen.provider, chosen.key, status = s)
        }
        stage(RotationStage.URL, "Görsel adresi çözümlendi: ${chosen.provider}.", chosen.provider, chosen.key)

        val target = when {
            homeOnly -> StaticWallpaperApplier.Target.HOME
            config.targetHome && config.targetLock -> StaticWallpaperApplier.Target.BOTH
            config.targetLock -> StaticWallpaperApplier.Target.LOCK
            else -> StaticWallpaperApplier.Target.HOME
        }

        val fallbacks = all.filter { w ->
            w.key != chosen.key && w.key !in recentHashes
        }.take(3)
        val ordered = listOf(chosen) + fallbacks
        var lastFailure = "Görsel indirilemedi"

        for (candidate in ordered) {
            val applied = when (val c = candidate.candidate) {
                is Candidate.Remote -> applyRemote(c.art, candidate, config, target, ::stage)
                is Candidate.Local -> {
                    stage(RotationStage.VALIDATE, "Yerel görsel doğrulandı.", candidate.provider, candidate.key, target.name)
                    stage(RotationStage.APPLY, "Duvar kâğıdı uygulanıyor (${target.name}).", candidate.provider, candidate.key, target.name)
                    localApplier.apply(c.item, target)
                }
                is Candidate.Bundled -> {
                    stage(RotationStage.VALIDATE, "Yerleşik eser doğrulandı.", candidate.provider, candidate.key, target.name)
                    stage(RotationStage.APPLY, "Duvar kâğıdı uygulanıyor (${target.name}).", candidate.provider, candidate.key, target.name)
                    applier.applyBundled(c.art.imageUri, target, config.maxResolution)
                }
            }
            when (applied) {
                is ApplyResult.Success -> {
                    db.rotationHistoryDao().insert(
                        RotationHistoryEntity(
                            contentType = "static",
                            providerId = candidate.provider,
                            remoteItemId = candidate.key.substringAfterLast(':'),
                            contentHash = candidate.key,
                            category = candidate.category,
                            selectedAt = System.currentTimeMillis(),
                            appliedAt = System.currentTimeMillis()
                        )
                    )
                    val s = stage(
                        RotationStage.SUCCESS,
                        "Otomatik değişim başarılı: ${describe(candidate)} · ${candidate.provider}.",
                        candidate.provider, candidate.key, target.name
                    ).copy(ok = true)
                    // Persist ok=true, not only the in-memory status.
                    statusStore.update(
                        RotationStage.SUCCESS, s.message, ok = true,
                        providerId = candidate.provider, itemId = candidate.key, target = target.name
                    )
                    return RotationResult(true, s.stage, s.message,
                        candidate.provider, candidate.key, target.name, s)
                }
                is ApplyResult.Fail -> {
                    lastFailure = "Duvar kâğıdı uygulanamadı: ${applied.message}"
                }
            }
        }
        val s = stage(RotationStage.FAILED, lastFailure, chosen.provider, chosen.key, target.name)
        return RotationResult(false, s.stage, s.message, chosen.provider, chosen.key, target.name, s)
    }

    /** One provider's candidates plus an optional human-readable failure. */
    private suspend fun fetchFromProvider(
        key: String,
        config: DailyWallpaperConfig,
        online: Boolean,
        recentHashes: Set<String>
    ): Pair<List<MuseumArtwork>, String?> {
        val sourceId = MuseumSourceId.fromKey(key)
        val source = sourceId?.let { MuseumGraph.catalog.sourceFor(it) }
            ?: return emptyList<MuseumArtwork>() to "$key (etkin değil veya anahtar yok)"

        val items = ArrayList<MuseumArtwork>()
        if (online) {
            val startPage = settings.rotationNextPage(key)
            val deadline = android.os.SystemClock.elapsedRealtime() + 35_000L
            val scan = RotationCandidatePager.collect(
                startPage = startPage,
                keyOf = { art: MuseumArtwork -> art.sourceId },
                eligible = { art ->
                    art.isApplyable && matchesCategory(config, art.category.name, key) &&
                        DailyRotationEngine.hash(key, art.sourceId) !in recentHashes
                }
            ) { page ->
                val remaining = deadline - android.os.SystemClock.elapsedRealtime()
                if (remaining <= 0) throw IOException("kaynak tarama süresi doldu")
                val result = withTimeoutOrNull(minOf(15_000L, remaining)) {
                    source.search("", page, 12)
                } ?: throw IOException("kaynak yanıt süresi doldu")
                RotationCandidatePager.Page(result.artworks, result.hasMore)
            }
            settings.setRotationNextPage(key, scan.nextPage)
            items += scan.items
            val sourceError = scan.failure?.message?.take(120).orEmpty()
            android.util.Log.i(TAG, "source $key: start=$startPage next=${scan.nextPage} " +
                "pages=${scan.pagesRead} fresh=${scan.items.size} error=$sourceError")
            if (items.isEmpty()) {
                val featured = suspendRunCatching { withTimeoutOrNull(10_000L) { source.featured(12) }.orEmpty() }
                    .getOrDefault(emptyList())
                    .filter { it.isApplyable && matchesCategory(config, it.category.name, key) }
                    .filter { DailyRotationEngine.hash(key, it.sourceId) !in recentHashes }
                if (featured.isNotEmpty()) {
                    android.util.Log.i(TAG, "source $key: search empty, using verified featured set")
                    items += featured
                } else {
                    return emptyList<MuseumArtwork>() to
                        sourceError.takeIf { it.isNotBlank() }?.let { "$key ($it)" }
                }
            }
        } else {
            val saved = ArtworkMetadataCache(context).all()
                .filter { it.source.key == key }
                .filter { media.savedFile(it) != null }
            items += saved
            if (saved.isEmpty()) {
                return emptyList<MuseumArtwork>() to "$key (çevrimdışı geçerli kopya yok)"
            }
        }
        return items.filter { matchesCategory(config, it.category.name, key) } to null
    }

    private suspend fun applyRemote(
        art: MuseumArtwork,
        w: Wrapped,
        config: DailyWallpaperConfig,
        target: StaticWallpaperApplier.Target,
        stage: (RotationStage, String, String, String, String) -> RotationStatus
    ): ApplyResult {
        val file: File = try {
            stage(RotationStage.DOWNLOAD, "Görsel indiriliyor: ${art.source.shortLabel}.",
                w.provider, w.key, target.name)
            media.savedFile(art) ?: media.download(art)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return ApplyResult.Fail("İndirme başarısız (${art.source.shortLabel}): " +
                (e.message ?: e.javaClass.simpleName))
        }
        if (config.maxDownloadBytes > 0 && file.length() > config.maxDownloadBytes) {
            return ApplyResult.Fail("Görsel indirme sınırını aşıyor (${file.length() / 1024 / 1024} MB)")
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth < 720 || bounds.outHeight < 720) {
            return ApplyResult.Fail("Görsel çok küçük (${bounds.outWidth}x${bounds.outHeight})")
        }
        stage(
            RotationStage.VALIDATE,
            "Görsel doğrulandı: ${bounds.outWidth}x${bounds.outHeight}, ${file.length() / 1024} KB.",
            w.provider, w.key, target.name
        )
        stage(RotationStage.APPLY, "Duvar kâğıdı uygulanıyor (${target.name}).",
            w.provider, w.key, target.name)
        return applier.applyFile(file, target, config.maxResolution)
    }

    private suspend fun localCandidates(config: DailyWallpaperConfig): List<Wrapped> {
        val out = ArrayList<Wrapped>()
        val favoriteIds = db.favoriteDao().observeAll().first().map { it.wallpaperId }.toSet()
        val downloaded = SampleWallpapers.downloadedCatalog(db)
        config.localSourceKeys.forEach { key ->
            when {
                key == LocalRotationSource.FAVORITES -> {
                    SampleWallpapers.catalog
                        .filter { it.id in favoriteIds && it.applyable && !it.isLive }
                        .forEach { wrapLocal(it, "favorites", config)?.let(out::add) }
                }
                key == LocalRotationSource.DOWNLOADS -> {
                    downloaded.filter { !it.isLive }
                        .forEach { wrapLocal(it, "downloads", config)?.let(out::add) }
                }
                key == LocalRotationSource.DAILY_ART -> {
                    SampleArtwork.gallery.filter { it.availableForUse }.forEach { art ->
                        val w = Wrapped(
                            key = DailyRotationEngine.hash("daily_art", art.id.toString()),
                            provider = "daily_art",
                            category = "MUSEUM_ART",
                            candidate = Candidate.Bundled(art)
                        )
                        if (matchesCategory(config, w.category, w.provider, museumLike = true)) out += w
                    }
                }
                LocalRotationSource.collectionId(key) != null -> {
                    val id = LocalRotationSource.collectionId(key)!!
                    val ids = db.collectionWallpaperDao().observeWallpaperIds(id).first().toSet()
                    SampleWallpapers.catalog
                        .filter { it.id in ids && it.applyable && !it.isLive }
                        .forEach { wrapLocal(it, "collection:$id", config)?.let(out::add) }
                }
            }
        }
        return out.distinctBy { it.key }
    }

    private fun wrapLocal(
        item: WallpaperItem,
        provider: String,
        config: DailyWallpaperConfig
    ): Wrapped? {
        val category = when (item.category) {
            WallpaperCategory.LANDSCAPES -> ArtCategory.LANDSCAPE.name
            WallpaperCategory.CARS -> ArtCategory.AUTOMOTIVE.name
            WallpaperCategory.ALL -> ArtCategory.OTHER.name
            else -> runCatching { ArtCategory.valueOf(item.category.name).name }
                .getOrDefault(ArtCategory.OTHER.name)
        }
        if (!matchesCategory(config, category, provider, museumLike = false)) return null
        return Wrapped(
            key = DailyRotationEngine.hash(provider, item.id.toString()),
            provider = provider,
            category = category,
            candidate = Candidate.Local(item)
        )
    }

    private fun matchesCategory(
        config: DailyWallpaperConfig,
        category: String,
        provider: String,
        museumLike: Boolean = provider in MUSEUM_KEYS
    ): Boolean {
        if (config.categoryNames.isEmpty()) return true
        if (ArtCategory.MUSEUM_ART.name in config.categoryNames && museumLike) return true
        return category in config.categoryNames
    }

    private fun describe(w: Wrapped): String = when (val c = w.candidate) {
        is Candidate.Remote -> c.art.title
        is Candidate.Local -> c.item.title
        is Candidate.Bundled -> c.art.title
    }

    private fun isOnline(config: DailyWallpaperConfig): Boolean {
        val manager = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val network = manager.activeNetwork ?: return false
        val caps = manager.getNetworkCapabilities(network) ?: return false
        val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        if (!hasInternet) return false
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> true
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> config.mobileDataAllowed && !config.wifiOnly
            else -> false
        }
    }

    companion object {
        private const val TAG = "RotationPipeline"

        /** Process-wide exclusion: worker, manual test and QA bridge all share this. */
        private val ROTATION_MUTEX = Mutex()

        /** Bounded parallelism: polite to museums, still much faster than serial. */
        private const val MAX_CONCURRENT_SOURCES = 3

        /** Museum providers only — never silently substituted with nature/community sources. */
        val MUSEUM_KEYS: Set<String> = setOf(
            "met", "cleveland", "nga", "artic", "vam", "rijks",
            "smithsonian", "harvard", "europeana"
        )
    }
}
