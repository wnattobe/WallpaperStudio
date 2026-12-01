package com.wallpaperstudio.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.wallpaperstudio.app.credentials.ApiProviderId
import com.wallpaperstudio.app.data.FavoritesRepository
import com.wallpaperstudio.app.data.SampleWallpapers
import com.wallpaperstudio.app.data.prefs.SettingsRepository
import com.wallpaperstudio.app.domain.model.DailyWallpaperConfig
import com.wallpaperstudio.app.domain.model.RotationFrequency
import com.wallpaperstudio.app.live.LiveWallpaperService
import com.wallpaperstudio.app.museum.MuseumGraph
import com.wallpaperstudio.app.museum.MuseumRotation
import com.wallpaperstudio.app.wallpaper.ApplyInteractor
import com.wallpaperstudio.app.wallpaper.StaticWallpaperApplier
import com.wallpaperstudio.app.worker.AutoChangeScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Debug-only QA bridge. Lets automation exercise real repository / platform
 * paths on a physical device even when a launcher or another test runner keeps
 * stealing foreground focus. All actions are inert in release builds.
 */
class QaTestReceiver : BroadcastReceiver() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        if (!BuildConfig.DEBUG) return
        val action = intent.action ?: return
        val pending = goAsync()
        scope.launch {
            try {
                when (action) {
                    ACTION_FAVORITE -> {
                        val id = intent.getLongExtra(EXTRA_ID, -1L)
                        val repo = FavoritesRepository(context)
                        val now = repo.toggleFavorite(id)
                        Log.i(TAG, "favorite id=$id now=$now")
                    }
                    ACTION_CREATE_COLLECTION -> {
                        val name = intent.getStringExtra(EXTRA_NAME) ?: "QA"
                        val id = FavoritesRepository(context).createCollection(name)
                        Log.i(TAG, "collection_created id=$id name=$name")
                    }
                    ACTION_RENAME_COLLECTION -> {
                        val id = intent.getLongExtra(EXTRA_ID, -1L)
                        val name = intent.getStringExtra(EXTRA_NAME) ?: "QA-renamed"
                        FavoritesRepository(context).renameCollection(id, name)
                        Log.i(TAG, "collection_renamed id=$id name=$name")
                    }
                    ACTION_DELETE_COLLECTION -> {
                        val id = intent.getLongExtra(EXTRA_ID, -1L)
                        FavoritesRepository(context).deleteCollection(id)
                        Log.i(TAG, "collection_deleted id=$id")
                    }
                    ACTION_ADD_TO_COLLECTION -> {
                        val collectionId = intent.getLongExtra(EXTRA_ID, -1L)
                        val wallpaperId = intent.getLongExtra(EXTRA_WALLPAPER_ID, -1L)
                        FavoritesRepository(context).addToCollection(collectionId, wallpaperId)
                        Log.i(TAG, "collection_added collection=$collectionId wallpaper=$wallpaperId")
                    }
                    ACTION_APPLY -> {
                        val item = SampleWallpapers.byId(intent.getLongExtra(EXTRA_ID, -1L))
                        val target = when (intent.getIntExtra(EXTRA_TARGET, 0)) {
                            1 -> StaticWallpaperApplier.Target.LOCK
                            2 -> StaticWallpaperApplier.Target.BOTH
                            else -> StaticWallpaperApplier.Target.HOME
                        }
                        if (item == null) {
                            Log.w(TAG, "apply item not found")
                        } else {
                            val result = ApplyInteractor(context).apply(item, target)
                            Log.i(TAG, "apply wallpaper=${item.id} target=$target result=$result")
                        }
                    }
                    ACTION_AUTO_CONFIGURE -> {
                        val repo = SettingsRepository(context)
                        val enabled = intent.getBooleanExtra(EXTRA_ENABLED, true)
                        val hours = intent.getIntExtra(EXTRA_INTERVAL, 6)
                        val config = DailyWallpaperConfig(
                            enabled = enabled,
                            sourceKeys = setOf("met", "cleveland"),
                            frequency = RotationFrequency.fromHours(hours),
                            targetHome = true,
                            targetLock = false
                        )
                        repo.setDailyWallpaper(config)
                        AutoChangeScheduler.sync(context)
                        Log.i(TAG, "auto_configured canonical=$config")
                    }
                    ACTION_AUTO_TRIGGER -> {
                        AutoChangeScheduler.triggerNow(context)
                        Log.i(TAG, "auto_trigger_enqueued")
                    }
                    ACTION_LIVE_CONFIG -> {
                        LiveWallpaperService.saveConfig(
                            context = context,
                            kind = intent.getStringExtra(EXTRA_KIND) ?: LiveWallpaperService.KIND_PARTICLE,
                            videoUri = intent.getStringExtra(EXTRA_URI)
                        )
                        Log.i(TAG, "live_config_saved")
                    }
                    ACTION_PROVIDER_SAVE -> {
                        val provider = ApiProviderId.fromKey(intent.getStringExtra(EXTRA_PROVIDER))
                        val key = intent.getStringExtra(EXTRA_KEY).orEmpty()
                        if (provider == null) {
                            Log.w(TAG, "provider_unknown")
                        } else {
                            val result = MuseumGraph.credentials.save(provider, key)
                            // Never log the key itself, only the verification outcome.
                            Log.i(TAG, "provider_save ${provider.key} ok=${result.ok} records=${result.sampleRecords} kind=${result.kind} msg=${result.message}")
                        }
                    }
                    ACTION_PROVIDER_SAVE_FILE -> {
                        // Debug automation only: the key comes from a pushed file so it
                        // never appears on a shell command line. The file is removed here.
                        val provider = ApiProviderId.fromKey(intent.getStringExtra(EXTRA_PROVIDER))
                        val path = intent.getStringExtra(EXTRA_PATH)
                        // Only files pushed into this app's private dir are
                        // accepted; a foreign app must not turn this debug
                        // bridge into an arbitrary-file reader.
                        val privateRoot = context.filesDir.canonicalPath
                        val file = path?.let { java.io.File(it) }?.takeIf {
                            it.isFile && it.canonicalPath.startsWith(privateRoot + java.io.File.separator)
                        }
                        val key = file?.readText()?.trim().orEmpty()
                        file?.delete()
                        if (provider == null) {
                            Log.w(TAG, "provider_unknown")
                        } else {
                            val result = MuseumGraph.credentials.save(provider, key)
                            Log.i(TAG, "provider_save ${provider.key} ok=${result.ok} records=${result.sampleRecords} kind=${result.kind} msg=${result.message}")
                        }
                    }
                    ACTION_PROVIDER_TEST -> {
                        val provider = ApiProviderId.fromKey(intent.getStringExtra(EXTRA_PROVIDER))
                        if (provider == null) {
                            Log.w(TAG, "provider_unknown")
                        } else {
                            val result = MuseumGraph.credentials.test(provider)
                            Log.i(TAG, "provider_test ${provider.key} ok=${result.ok} records=${result.sampleRecords} kind=${result.kind} msg=${result.message}")
                        }
                    }
                    ACTION_PROVIDER_DELETE -> {
                        val provider = ApiProviderId.fromKey(intent.getStringExtra(EXTRA_PROVIDER))
                        if (provider == null) {
                            Log.w(TAG, "provider_unknown")
                        } else {
                            MuseumGraph.credentials.delete(provider)
                            Log.i(TAG, "provider_delete ${provider.key}")
                        }
                    }
                    ACTION_PROVIDER_FETCH -> {
                        val key = intent.getStringExtra(EXTRA_PROVIDER)
                        val source = MuseumGraph.catalog.availableSources
                            .firstOrNull { it.key == key }
                            ?.let { MuseumGraph.catalog.sourceFor(it) }
                        if (source == null) {
                            Log.w(TAG, "provider_fetch unavailable $key")
                        } else {
                            val started = System.currentTimeMillis()
                            val page = runCatching { source.search("nature", 0, 20) }.getOrNull()
                            val count = page?.artworks?.count { it.hasImage } ?: 0
                            Log.i(
                                TAG,
                                "provider_fetch ${source.id.key} records=$count " +
                                    "ms=${System.currentTimeMillis() - started} " +
                                    "sample=${page?.artworks?.firstOrNull()?.title.orEmpty()}"
                            )
                        }
                    }
                    ACTION_DECODE_CHECK -> {
                        val key = intent.getStringExtra(EXTRA_PROVIDER)
                        val source = MuseumGraph.catalog.availableSources
                            .firstOrNull { it.key == key }
                            ?.let { MuseumGraph.catalog.sourceFor(it) }
                        if (source == null) {
                            Log.w(TAG, "decode_check unavailable $key")
                        } else {
                            val page = runCatching { source.search("nature", 0, 6) }.getOrNull()
                            var decoded = 0
                            page?.artworks?.take(3)?.forEach { art ->
                                val url = art.imageLargeOrThumb() ?: return@forEach
                                val bytesResult = runCatching {
                                    MuseumGraph.http.getBytes(
                                        url,
                                        com.wallpaperstudio.app.museum.MuseumImageHeaders
                                            .browserHeaders(url)
                                    )
                                }
                                if (bytesResult.isFailure) {
                                    Log.w(
                                        TAG,
                                        "decode_fail ${source.id.key} url=$url " +
                                            "error=${bytesResult.exceptionOrNull()?.javaClass?.simpleName} " +
                                            "msg=${bytesResult.exceptionOrNull()?.message}"
                                    )
                                    return@forEach
                                }
                                val bytes = bytesResult.getOrThrow()
                                val bitmap = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                if (bitmap != null) {
                                    decoded++
                                    Log.i(
                                        TAG,
                                        "decode_ok ${source.id.key} bytes=${bytes.size} " +
                                            "dims=${bitmap.width}x${bitmap.height}"
                                    )
                                    bitmap.recycle()
                                }
                            }
                            Log.i(TAG, "decode_summary ${source.id.key} decoded=$decoded")
                        }
                    }
                    ACTION_DAILY_CONFIGURE -> {
                        val repo = SettingsRepository(context)
                        repo.setDailyWallpaper(
                            com.wallpaperstudio.app.domain.model.DailyWallpaperConfig(
                                enabled = true,
                                sourceKeys = setOf("met", "cleveland", "wallhaven"),
                                categoryNames = emptySet(),
                                frequency = com.wallpaperstudio.app.domain.model.RotationFrequency.EVERY_6,
                                strategy = com.wallpaperstudio.app.domain.model.RotationStrategy.BALANCED,
                                wifiOnly = false,
                                mobileDataAllowed = true,
                                targetHome = true,
                                targetLock = false
                            )
                        )
                        AutoChangeScheduler.sync(context)
                        AutoChangeScheduler.triggerNow(context)
                        Log.i(TAG, "daily_configured enabled=true pool=met,cleveland,wallhaven")
                    }
                    ACTION_ROTATION_SETUP -> {
                        val csv = intent.getStringExtra(EXTRA_SOURCES).orEmpty()
                        val cats = intent.getStringExtra(EXTRA_CATEGORIES).orEmpty()
                        val config = com.wallpaperstudio.app.domain.model.DailyWallpaperConfig(
                            enabled = intent.getBooleanExtra(EXTRA_ENABLED, true),
                            sourceKeys = csv.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
                            localSourceKeys = intent.getStringExtra(EXTRA_LOCAL_SOURCES).orEmpty()
                                .split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
                            categoryNames = cats.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
                            frequency = com.wallpaperstudio.app.domain.model.RotationFrequency
                                .fromHours(intent.getIntExtra(EXTRA_INTERVAL, 6)),
                            strategy = runCatching {
                                com.wallpaperstudio.app.domain.model.RotationStrategy
                                    .valueOf(intent.getStringExtra(EXTRA_STRATEGY) ?: "BALANCED")
                            }.getOrDefault(com.wallpaperstudio.app.domain.model.RotationStrategy.BALANCED),
                            wifiOnly = intent.getBooleanExtra(EXTRA_WIFI_ONLY, false),
                            mobileDataAllowed = intent.getBooleanExtra(EXTRA_MOBILE, true),
                            maxDownloadBytes = intent.getLongExtra(EXTRA_MAX_BYTES, 25L * 1024 * 1024),
                            targetHome = intent.getBooleanExtra(EXTRA_TARGET_HOME, true),
                            targetLock = intent.getBooleanExtra(EXTRA_TARGET_LOCK, false)
                        )
                        SettingsRepository(context).setDailyWallpaper(config)
                        AutoChangeScheduler.sync(context)
                        Log.i(TAG, "rotation_setup enabled=${config.enabled} sources=${config.sourceKeys} " +
                            "categories=${config.categoryNames} freq=${config.frequency.hours} " +
                            "strategy=${config.strategy} wifi=${config.wifiOnly} " +
                            "home=${config.targetHome} lock=${config.targetLock}")
                    }
                    ACTION_PERIODIC_PROBE -> {
                        // Debug-only short-delay WorkManager request using the SAME
                        // worker. Production daily interval is untouched.
                        val request = androidx.work.OneTimeWorkRequestBuilder<com.wallpaperstudio.app.worker.AutoChangeWorker>()
                            .setConstraints(AutoChangeScheduler.constraints(SettingsRepository(context).dailyWallpaper.first()))
                            .setInitialDelay(10, java.util.concurrent.TimeUnit.SECONDS)
                            .setInputData(
                                androidx.work.workDataOf(
                                    com.wallpaperstudio.app.worker.AutoChangeWorker.EXTRA_HOME_ONLY to true
                                )
                            )
                            .addTag("qa_periodic_probe")
                            .build()
                        androidx.work.WorkManager.getInstance(context).enqueueUniqueWork(
                            "qa_periodic_probe",
                            androidx.work.ExistingWorkPolicy.REPLACE,
                            request
                        )
                        Log.i(TAG, "periodic_probe enqueued delay=10s")
                    }
                    ACTION_WALLPAPER_IDS -> {
                        val wm = android.app.WallpaperManager.getInstance(context)
                        Log.i(
                            TAG,
                            "wallpaper_ids home=${wm.getWallpaperId(android.app.WallpaperManager.FLAG_SYSTEM)} " +
                                "lock=${wm.getWallpaperId(android.app.WallpaperManager.FLAG_LOCK)}"
                        )
                    }
                    ACTION_TARGET_PROBE -> {
                        val target = when (intent.getStringExtra(EXTRA_TARGET_MODE)) {
                            "BOTH" -> com.wallpaperstudio.app.wallpaper.StaticWallpaperApplier.Target.BOTH
                            "LOCK" -> com.wallpaperstudio.app.wallpaper.StaticWallpaperApplier.Target.LOCK
                            else -> com.wallpaperstudio.app.wallpaper.StaticWallpaperApplier.Target.HOME
                        }
                        val color = intent.getIntExtra(EXTRA_COLOR, 0xFFFF0000.toInt())
                        val bitmap = android.graphics.Bitmap.createBitmap(
                            240, 240, android.graphics.Bitmap.Config.ARGB_8888
                        )
                        bitmap.eraseColor(color)
                        val applied = com.wallpaperstudio.app.wallpaper.StaticWallpaperApplier(context)
                            .apply(bitmap, target)
                        bitmap.recycle()
                        val wm = android.app.WallpaperManager.getInstance(context)
                        Log.i(
                            TAG,
                            "target_probe target=${target.name} result=$applied " +
                                "homeId=${wm.getWallpaperId(android.app.WallpaperManager.FLAG_SYSTEM)} " +
                                "lockId=${wm.getWallpaperId(android.app.WallpaperManager.FLAG_LOCK)}"
                        )
                    }
                    ACTION_ROTATION_RUN -> {
                        // Calls the production pipeline with the saved target.
                        val result = com.wallpaperstudio.app.wallpaper.DailyWallpaperRepository(context)
                            .rotate()
                        Log.i(
                            TAG,
                            "rotation_run ok=${result.ok} stage=${result.stage} " +
                                "provider=${result.providerId} item=${result.itemId} " +
                                "target=${result.target} msg=${result.message}"
                        )
                    }
                    ACTION_ROTATION_DIAGNOSE -> {
                        val repo = SettingsRepository(context)
                        val daily = repo.dailyWallpaper.first()
                        val power = context.getSystemService(android.os.PowerManager::class.java)
                        val connectivity = context.getSystemService(android.net.ConnectivityManager::class.java)
                        val network = connectivity?.activeNetwork
                        val caps = network?.let { connectivity.getNetworkCapabilities(it) }
                        Log.i(TAG, "diag_canonical enabled=${daily.enabled} sources=${daily.sourceKeys} " +
                            "local=${daily.localSourceKeys} " +
                            "categories=${daily.categoryNames} freq=${daily.frequency.hours} " +
                            "strategy=${daily.strategy} wifi=${daily.wifiOnly} mobile=${daily.mobileDataAllowed} " +
                            "maxBytes=${daily.maxDownloadBytes} targetHome=${daily.targetHome} " +
                            "targetLock=${daily.targetLock}")
                        Log.i(TAG, "diag_device powerSave=${power?.isPowerSaveMode} " +
                            "online=${network != null} wifi=${caps?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) == true} " +
                            "cellular=${caps?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_CELLULAR) == true}")
                        val work = androidx.work.WorkManager.getInstance(context)
                            .getWorkInfosForUniqueWork(com.wallpaperstudio.app.worker.AutoChangeWorker.WORK_NAME)
                            .get()
                        work.forEach { info ->
                            Log.i(TAG, "diag_work id=${info.id} state=${info.state} " +
                                "attempt=${info.runAttemptCount} tags=${info.tags} " +
                                "output=${info.outputData.keyValueMap}")
                        }
                        if (work.isEmpty()) Log.w(TAG, "diag_work NONE registered")
                        val since = System.currentTimeMillis() - 30L * 86_400_000L
                        val history = com.wallpaperstudio.app.data.local.AppDatabase.get(context)
                            .rotationHistoryDao().recent("static", since)
                        Log.i(TAG, "diag_history count=${history.size} " +
                            "recent=${history.take(8).map { "${it.providerId}/${it.remoteItemId}@${it.appliedAt}" }}")
                        val last = com.wallpaperstudio.app.data.prefs.RotationStatusStore(context).read()
                        Log.i(TAG, "diag_status stage=${last.stage} ok=${last.ok} at=${last.at} " +
                            "provider=${last.providerId} item=${last.itemId} target=${last.target} " +
                            "msg=${last.message}")
                    }
                    ACTION_HISTORY_DUMP -> {
                        val since = System.currentTimeMillis() - 30L * 86_400_000L
                        val db = com.wallpaperstudio.app.data.local.AppDatabase.get(context)
                        val staticHistory = db.rotationHistoryDao().recent("static", since)
                        val liveHistory = db.rotationHistoryDao().recent("live", since)
                        val daily = SettingsRepository(context).dailyWallpaper.first()
                        Log.i(
                            TAG,
                            "history_dump static=${staticHistory.size} live=${liveHistory.size} " +
                                "enabled=${daily.enabled} freq=${daily.frequency.hours} " +
                                "pool=${daily.sourceKeys} " +
                                "last=${staticHistory.firstOrNull()?.providerId.orEmpty()}"
                        )
                    }
                    ACTION_MOTION_FETCH -> {
                        val key = intent.getStringExtra(EXTRA_PROVIDER) ?: "wikimedia"
                        val source = com.wallpaperstudio.app.motion.MotionRegistry
                            .sources(MuseumGraph.http).firstOrNull { it.id.key == key }
                        if (source == null) {
                            Log.w(TAG, "motion_fetch unavailable $key")
                        } else {
                            val started = System.currentTimeMillis()
                            val page = runCatching { source.search("", 0, 12) }.getOrNull()
                            val media = page?.items.orEmpty()
                            Log.i(
                                TAG,
                                "motion_fetch ${source.id.key} records=${media.size} " +
                                    "ms=${System.currentTimeMillis() - started} " +
                                    "sample=${media.firstOrNull()?.mediaUrl.orEmpty()}"
                            )
                        }
                    }
                    ACTION_ROTATION_DUMP -> {
                        val candidates = MuseumRotation.candidates(limit = 8)
                        Log.i(
                            TAG,
                            "rotation_sources ${candidates.map { it.source.key }.distinct()}"
                        )
                        Log.i(TAG, "rotation_count ${candidates.size}")
                    }
                    ACTION_PROVIDER_DUMP -> {
                        MuseumGraph.credentials.states.value.forEach { state ->
                            Log.i(
                                TAG,
                                "provider_state ${state.id.key} status=${state.status.name} " +
                                    "hasKey=${state.hasKey} masked=${state.maskedKey} " +
                                    "lastSuccess=${state.lastSuccessAt} error=${state.lastError}"
                            )
                        }
                        Log.i(TAG, "provider_sources ${MuseumGraph.catalog.availableSources.map { it.key }}")
                    }
                    else -> Log.w(TAG, "unknown action $action")
                }
            } catch (e: Exception) {
                Log.e(TAG, "QA action failed: $action", e)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private const val TAG = "WallpaperStudioQA"
        const val ACTION_FAVORITE = "com.wallpaperstudio.app.QA_FAVORITE"
        const val ACTION_CREATE_COLLECTION = "com.wallpaperstudio.app.QA_CREATE_COLLECTION"
        const val ACTION_RENAME_COLLECTION = "com.wallpaperstudio.app.QA_RENAME_COLLECTION"
        const val ACTION_DELETE_COLLECTION = "com.wallpaperstudio.app.QA_DELETE_COLLECTION"
        const val ACTION_ADD_TO_COLLECTION = "com.wallpaperstudio.app.QA_ADD_TO_COLLECTION"
        const val ACTION_APPLY = "com.wallpaperstudio.app.QA_APPLY"
        const val ACTION_AUTO_CONFIGURE = "com.wallpaperstudio.app.QA_AUTO_CONFIGURE"
        const val ACTION_AUTO_TRIGGER = "com.wallpaperstudio.app.QA_AUTO_TRIGGER"
        const val ACTION_LIVE_CONFIG = "com.wallpaperstudio.app.QA_LIVE_CONFIG"
        const val ACTION_PROVIDER_SAVE = "com.wallpaperstudio.app.QA_PROVIDER_SAVE"
        const val ACTION_PROVIDER_SAVE_FILE = "com.wallpaperstudio.app.QA_PROVIDER_SAVE_FILE"
        const val EXTRA_PATH = "path"
        const val ACTION_PROVIDER_TEST = "com.wallpaperstudio.app.QA_PROVIDER_TEST"
        const val ACTION_PROVIDER_DELETE = "com.wallpaperstudio.app.QA_PROVIDER_DELETE"
        const val ACTION_PROVIDER_DUMP = "com.wallpaperstudio.app.QA_PROVIDER_DUMP"
        const val ACTION_ROTATION_DUMP = "com.wallpaperstudio.app.QA_ROTATION_DUMP"
        const val ACTION_PROVIDER_FETCH = "com.wallpaperstudio.app.QA_PROVIDER_FETCH"
        const val ACTION_MOTION_FETCH = "com.wallpaperstudio.app.QA_MOTION_FETCH"
        const val ACTION_DECODE_CHECK = "com.wallpaperstudio.app.QA_DECODE_CHECK"
        const val ACTION_DAILY_CONFIGURE = "com.wallpaperstudio.app.QA_DAILY_CONFIGURE"
        const val ACTION_HISTORY_DUMP = "com.wallpaperstudio.app.QA_HISTORY_DUMP"
        const val ACTION_ROTATION_DIAGNOSE = "com.wallpaperstudio.app.QA_ROTATION_DIAGNOSE"
        const val ACTION_ROTATION_SETUP = "com.wallpaperstudio.app.QA_ROTATION_SETUP"
        const val ACTION_ROTATION_RUN = "com.wallpaperstudio.app.QA_ROTATION_RUN"
        const val ACTION_PERIODIC_PROBE = "com.wallpaperstudio.app.QA_PERIODIC_PROBE"
        const val EXTRA_SOURCES = "sources"
        const val EXTRA_CATEGORIES = "categories"
        const val EXTRA_STRATEGY = "strategy"
        const val EXTRA_WIFI_ONLY = "wifiOnly"
        const val EXTRA_MOBILE = "mobile"
        const val EXTRA_MAX_BYTES = "maxBytes"
        const val ACTION_WALLPAPER_IDS = "com.wallpaperstudio.app.QA_WALLPAPER_IDS"
        const val ACTION_TARGET_PROBE = "com.wallpaperstudio.app.QA_TARGET_PROBE"
        const val EXTRA_TARGET_MODE = "target_mode"
        const val EXTRA_TARGET_HOME = "targetHome"
        const val EXTRA_TARGET_LOCK = "targetLock"
        const val EXTRA_LOCAL_SOURCES = "localSources"
        const val EXTRA_COLOR = "color"
        const val EXTRA_PROVIDER = "provider"
        const val EXTRA_KEY = "key"
        const val EXTRA_ID = "id"
        const val EXTRA_WALLPAPER_ID = "wallpaperId"
        const val EXTRA_NAME = "name"
        const val EXTRA_TARGET = "target"
        const val EXTRA_ENABLED = "enabled"
        const val EXTRA_INTERVAL = "interval"
        const val EXTRA_KIND = "kind"
        const val EXTRA_URI = "uri"
    }
}
