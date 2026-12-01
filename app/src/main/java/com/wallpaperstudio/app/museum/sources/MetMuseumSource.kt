package com.wallpaperstudio.app.museum.sources

import com.wallpaperstudio.app.domain.model.MuseumArtwork
import com.wallpaperstudio.app.domain.model.MuseumSourceId
import com.wallpaperstudio.app.museum.HttpFetcher
import com.wallpaperstudio.app.museum.MiniJson
import com.wallpaperstudio.app.museum.asObject
import com.wallpaperstudio.app.museum.children
import com.wallpaperstudio.app.museum.metArtwork
import com.wallpaperstudio.app.util.suspendRunCatching
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.net.URLEncoder

/**
 * The Metropolitan Museum of Art collection API.
 *
 * Search is `/public/collection/v1.1/search` (the v1 search endpoint was retired
 * on 2026-10-01) and returns object IDs only; each artwork then needs one
 * `/objects/{id}` request. Requests are capped at [CONCURRENCY] in flight and
 * filtered with `isPublicDomain=true`, so only records the museum itself marks
 * as Open Access are surfaced as apply-able.
 */
class MetMuseumSource(private val http: HttpFetcher) : ArtworkSource {

    override val id: MuseumSourceId = MuseumSourceId.MET
    override val remote: Boolean = true

    /** Search windows are at most 100 IDs wide (v1.1 caps a query at 100). */
    private val idCache = object : LinkedHashMap<String, List<Long>>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<Long>>?): Boolean =
            size > 12
    }

    override suspend fun search(query: String, page: Int, pageSize: Int): MuseumPage {
        val ids = idsFor(query)
        val from = page * pageSize
        if (from >= ids.size) return MuseumPage(emptyList(), hasMore = false)
        val slice = ids.subList(from, minOf(ids.size, from + pageSize))
        val artworks = fetchObjects(slice)
        return MuseumPage(artworks, hasMore = from + pageSize < ids.size)
    }

    override suspend fun featured(limit: Int): List<MuseumArtwork> =
        fetchObjects(FEATURED_IDS.take(limit))

    override suspend fun artworkById(sourceId: String): MuseumArtwork? {
        val body = suspendRunCatching { http.getText("$BASE/v1/objects/$sourceId") }.getOrNull() ?: return null
        val obj = MiniJson.parseObject(body) ?: return null
        if (obj["objectID"] == null) return null
        return metArtwork(obj)
    }

    private suspend fun idsFor(query: String): List<Long> {
        val q = query.trim().ifBlank { "painting" }
        val cacheKey = q.lowercase()
        synchronized(idCache) { idCache[cacheKey] }?.let { return it }

        val url = "$BASE/v1.1/search?q=${URLEncoder.encode(q, "UTF-8")}" +
            "&hasImages=true&isPublicDomain=true&limit=100"
        val body = suspendRunCatching { http.getText(url) }.getOrNull() ?: return emptyList()
        val ids = MiniJson.parseObject(body)
            ?.children("objectIDs")
            ?.mapNotNull { (it as? Number)?.toLong() }
            ?: emptyList()
        if (ids.isNotEmpty()) synchronized(idCache) { idCache[cacheKey] = ids }
        return ids
    }

    private suspend fun fetchObjects(ids: List<Long>): List<MuseumArtwork> = coroutineScope {
        val gate = Semaphore(CONCURRENCY)
        ids.map { objectId ->
            async {
                gate.withPermit {
                    artworkById(objectId.toString())
                }
            }
        }.awaitAll().filterNotNull()
    }

    companion object {
        // Unversioned root: search moved to v1.1 (v1/search was retired), while
        // object metadata still lives under v1. Keeping a version in BASE would
        // produce the invalid path /v1/v1.1/search.
        private const val BASE = "https://collectionapi.metmuseum.org/public/collection"
        private const val CONCURRENCY = 4

        /** Curated, verified public-domain highlights (checked against the API). */
        private val FEATURED_IDS = listOf(436535L, 435809L, 39799L, 10154L, 11127L, 436155L, 437310L, 436947L)
    }
}
