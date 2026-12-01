package com.wallpaperstudio.app.museum

import com.wallpaperstudio.app.credentials.ApiCredentialRepository
import com.wallpaperstudio.app.credentials.ApiProviderConnectionTester
import com.wallpaperstudio.app.credentials.ApiProviderHealthStore
import com.wallpaperstudio.app.credentials.ApiProviderRegistry
import com.wallpaperstudio.app.credentials.KeystoreApiKeyStore
import com.wallpaperstudio.app.domain.model.ArtCategory
import com.wallpaperstudio.app.domain.model.ArtPeriod
import com.wallpaperstudio.app.domain.model.MuseumArtwork
import com.wallpaperstudio.app.domain.model.MuseumSourceId
import com.wallpaperstudio.app.museum.sources.ArtworkSource
import com.wallpaperstudio.app.util.suspendRunCatching
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/** A browse request across every enabled provider. */
data class MuseumQuery(
    val text: String = "",
    val sources: Set<MuseumSourceId> = emptySet(),
    val period: ArtPeriod? = null,
    val category: ArtCategory? = null,
    val artist: String? = null,
    val page: Int = 0,
    val pageSize: Int = 12
)

/** A merged page plus the providers that could not be reached. */
data class MuseumFeed(
    val artworks: List<MuseumArtwork>,
    val hasMore: Boolean,
    val failedSources: List<MuseumSourceId> = emptyList()
)

/**
 * Unified catalog over all museum providers.
 *
 * Results from every enabled source are fetched concurrently, interleaved so one
 * museum cannot dominate a page, de-duplicated by `<museum>:<object id>`, and
 * then filtered by the local period/category/artist buckets (the museum APIs do
 * not know about them). A provider that fails does not sink the page: its id is
 * reported in [MuseumFeed.failedSources] and the rest still render.
 *
 * The provider list is read from [sourcesProvider] on every call, so a key saved
 * or removed in the Provider Manager changes the active catalog immediately.
 */
class MuseumCatalogRepository(
    private val sourcesProvider: () -> List<ArtworkSource>,
    /** Failure sink (wired to logcat in the app, silent in unit tests). */
    private val log: (String) -> Unit = {}
) {

    /** Fixed-list constructor, used by unit tests and any offline catalog. */
    constructor(sources: List<ArtworkSource>, log: (String) -> Unit = {}) :
        this({ sources }, log)

    private val sources: List<ArtworkSource> get() = sourcesProvider()

    val availableSources: List<MuseumSourceId> get() = sources.map { it.id }

    /**
     * Featured row memo. Re-entering the gallery used to re-run the curated
     * lookup on every provider again; the curated set does not change during a
     * session, so the merged result is reused. Only a non-empty result is kept,
     * so a provider outage on first entry can still recover on the next try.
     */
    @Volatile
    private var featuredCache: List<MuseumArtwork>? = null

    /** Called after a credential change so featured rows reflect the new provider set. */
    fun invalidateCaches() {
        featuredCache = null
    }

    fun sourceFor(id: MuseumSourceId): ArtworkSource? = sources.firstOrNull { it.id == id }

    suspend fun page(query: MuseumQuery): MuseumFeed = coroutineScope {
        val active = sources.filter { query.sources.isEmpty() || it.id in query.sources }
        val results = active.map { source ->
            async {
                val outcome = suspendRunCatching { source.search(query.text, query.page, query.pageSize) }
                outcome.exceptionOrNull()?.let { failure ->
                    log("${source.id.key} page ${query.page} failed: ${failure.javaClass.simpleName}: ${failure.message}")
                }
                Triple(source.id, outcome.getOrNull(), outcome.isFailure)
            }
        }.awaitAll()

        val pages = results.mapNotNull { it.second }
        val failed = results.filter { it.third }.map { it.first }
        val merged = interleave(pages.map { it.artworks })
            .distinctBy { it.key }
            .filter { art -> query.period == null || art.period == query.period }
            .filter { art -> query.category == null || art.category == query.category }
            .filter { art ->
                val artist = query.artist
                artist == null || art.artist.equals(artist, ignoreCase = true)
            }
            // Safety net: any provider that bypasses its mapper still renders clean text.
            .map { it.sanitized() }

        MuseumFeed(
            artworks = merged,
            hasMore = pages.any { it.hasMore },
            failedSources = failed
        )
    }

    suspend fun featured(perSource: Int = 3): List<MuseumArtwork> = coroutineScope {
        featuredCache?.let { return@coroutineScope it }
        val lists = sources.map { source ->
            async { suspendRunCatching { source.featured(perSource) }.getOrDefault(emptyList()) }
        }.awaitAll()
        val merged = interleave(lists).distinctBy { it.key }.map { it.sanitized() }
        if (merged.isNotEmpty()) featuredCache = merged
        merged
    }

    suspend fun artwork(source: MuseumSourceId, sourceId: String): MuseumArtwork? {
        val provider = sourceFor(source) ?: return null
        return suspendRunCatching { provider.artworkById(sourceId) }.getOrNull()?.sanitized()
    }

    private fun interleave(lists: List<List<MuseumArtwork>>): List<MuseumArtwork> {
        val out = ArrayList<MuseumArtwork>()
        var index = 0
        while (true) {
            var added = false
            lists.forEach { list ->
                if (index < list.size) {
                    out += list[index]
                    added = true
                }
            }
            if (!added) break
            index++
        }
        return out
    }
}

/** Shared, long-lived graph for the museum feature (one HTTP cache for all screens). */
object MuseumGraph {

    /** Shared HTTP fetcher, reused by the motion providers and daily live worker. */
    val http: HttpFetcher by lazy { CachingFetcher(UrlFetcher(), maxEntries = 400) }

    @Volatile
    private var credentialsRef: ApiCredentialRepository? = null

    /** Providers rebuilt from the stored keys on every read. */
    private val registry by lazy { ApiProviderRegistry { credentialsRef?.configuredKeys().orEmpty() } }

    /**
     * Runtime credentials. Installed from [com.wallpaperstudio.app.WallpaperStudioApp]
     * before any screen or worker runs, because the encrypted store needs a Context.
     */
    val credentials: ApiCredentialRepository
        get() = credentialsRef ?: error("MuseumGraph.init(context) must run first")

    val catalog: MuseumCatalogRepository by lazy {
        MuseumCatalogRepository(
            { registry.sources(http) },
            log = { message -> android.util.Log.w("MuseumCatalog", Redaction.of(message)) }
        )
    }

    fun init(context: android.content.Context) {
        if (credentialsRef != null) return
        synchronized(this) {
            if (credentialsRef != null) return
            val appContext = context.applicationContext
            val tester = ApiProviderConnectionTester(http) { sourceId -> catalog.sourceFor(sourceId) }
            credentialsRef = ApiCredentialRepository(
                store = KeystoreApiKeyStore(appContext),
                healthStore = ApiProviderHealthStore(appContext),
                tester = tester,
                onSourcesChanged = { catalog.invalidateCaches() }
            )
        }
    }

    fun favorites(context: android.content.Context): MuseumFavoritesRepository =
        MuseumFavoritesRepository(context.applicationContext)

    fun media(context: android.content.Context): ArtworkMediaStore =
        ArtworkMediaStore(context.applicationContext)
}
