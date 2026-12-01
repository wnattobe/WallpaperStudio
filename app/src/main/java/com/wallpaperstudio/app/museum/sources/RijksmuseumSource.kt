package com.wallpaperstudio.app.museum.sources

import com.wallpaperstudio.app.domain.model.MuseumArtwork
import com.wallpaperstudio.app.domain.model.MuseumSourceId
import com.wallpaperstudio.app.museum.HttpFetcher
import com.wallpaperstudio.app.museum.MiniJson
import com.wallpaperstudio.app.museum.asObject
import com.wallpaperstudio.app.museum.child
import com.wallpaperstudio.app.museum.children
import com.wallpaperstudio.app.museum.rijksArtwork
import com.wallpaperstudio.app.museum.text
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import java.io.IOException
import java.net.URLEncoder

/**
 * Rijksmuseum Data Services (keyless).
 *
 * The legacy key-gated `rijksmuseum.nl/api` was retired in January 2026. The
 * replacement is a Linked Open Data service: `data.rijksmuseum.nl/search/collection`
 * returns only object identifiers (100 per page, advanced with `pageToken`), and
 * each identifier is hydrated once through the Linked Art resolver
 * (`id.rijksmuseum.nl/{id}?_profile=la-framed`). There is no free-text `q`
 * parameter, so a query is tried as a title search first and as a creator search
 * when the title search finds nothing.
 */
class RijksmuseumSource(private val http: HttpFetcher) : ArtworkSource {

    override val id: MuseumSourceId = MuseumSourceId.RIJKS
    override val remote: Boolean = true

    /** Serialises the pageToken chain: a page beyond the first needs the cursor. */
    private val lock = Mutex()

    private val chains = object : LinkedHashMap<String, Chain>(4, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Chain>?): Boolean =
            size > 6
    }

    private class Chain {
        val ids = mutableListOf<String>()
        var token: String? = null
        var exhausted = false
        var field: String = "title"
    }

    override suspend fun search(query: String, page: Int, pageSize: Int): MuseumPage {
        val q = query.trim()
        val (ids, exhausted) = ensureIds(q, (page + 1) * pageSize)
        val from = page * pageSize
        if (from >= ids.size) return MuseumPage(emptyList(), hasMore = false)
        val slice = ids.subList(from, minOf(ids.size, from + pageSize))
        return MuseumPage(
            artworks = hydrate(slice),
            hasMore = (page + 1) * pageSize < ids.size || !exhausted
        )
    }

    override suspend fun featured(limit: Int): List<MuseumArtwork> =
        hydrate(FEATURED_IDS.take(limit))

    override suspend fun artworkById(sourceId: String): MuseumArtwork? {
        // Only numeric Linked Art ids are resolvable; anything else is not ours.
        if (sourceId.isBlank() || !sourceId.all { it.isDigit() }) return null
        val body = runCatching {
            http.getText("https://id.rijksmuseum.nl/$sourceId?_profile=la-framed", HEADERS)
        }.getOrNull() ?: return null
        val json = MiniJson.parseObject(body) ?: return null
        return rijksArtwork(json)
    }

    private suspend fun ensureIds(query: String, needed: Int): Pair<List<String>, Boolean> =
        lock.withLock {
            val chain = synchronized(chains) { chains.getOrPut(query.lowercase()) { Chain() } }
            while (chain.ids.size < needed && !chain.exhausted) {
                val body = http.getText(searchUrl(query, chain.field, chain.token), HEADERS)
                val root = MiniJson.parseObject(body)
                    ?: throw IOException("Rijksmuseum yanıtı JSON değil")
                val pageIds = root.children("orderedItems").mapNotNull { entry ->
                    entry.asObject()?.text("id")?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
                }
                chain.ids += pageIds
                chain.token = root.child("next")?.text("id")
                    ?.substringAfter("pageToken=", missingDelimiterValue = "")
                    ?.substringBefore('&')
                    ?.takeIf { it.isNotBlank() }

                if (pageIds.isEmpty() || chain.token == null) {
                    // Nothing matched a title search: retry the same words as a
                    // creator search before declaring the query exhausted.
                    if (chain.ids.isEmpty() && query.isNotBlank() && chain.field == "title") {
                        chain.field = "creator"
                        chain.token = null
                        continue
                    }
                    chain.exhausted = true
                }
            }
            chain.ids.toList() to chain.exhausted
        }

    private fun searchUrl(query: String, field: String, token: String?): String {
        val params = mutableListOf("type=painting", "imageAvailable=true")
        if (query.isNotBlank()) params += "$field=${encode(query)}"
        token?.let { params += "pageToken=${encode(it)}" }
        return "$BASE/search/collection?" + params.joinToString("&")
    }

    private suspend fun hydrate(ids: List<String>): List<MuseumArtwork> = coroutineScope {
        val gate = Semaphore(4)
        ids.map { objectId ->
            async { gate.withPermit { runCatching { artworkById(objectId) }.getOrNull() } }
        }.awaitAll().filterNotNull()
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

    companion object {
        private const val BASE = "https://data.rijksmuseum.nl"

        private val HEADERS = mapOf(
            "User-Agent" to "WallpaperStudio/1.0 (personal Android wallpaper app; museum artwork)",
            "Accept" to "application/json"
        )

        /** Verified public-domain highlights (image returns 200 image/jpeg). */
        private val FEATURED_IDS = listOf("200107928", "200108369")
    }
}
