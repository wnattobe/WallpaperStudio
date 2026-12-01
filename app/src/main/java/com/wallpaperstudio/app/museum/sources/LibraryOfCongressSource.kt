package com.wallpaperstudio.app.museum.sources

import com.wallpaperstudio.app.domain.model.MuseumArtwork
import com.wallpaperstudio.app.domain.model.MuseumSourceId
import com.wallpaperstudio.app.museum.HttpFetcher
import com.wallpaperstudio.app.museum.MiniJson
import com.wallpaperstudio.app.museum.asObject
import com.wallpaperstudio.app.museum.child
import com.wallpaperstudio.app.museum.children
import com.wallpaperstudio.app.museum.int
import com.wallpaperstudio.app.museum.locArtwork
import com.wallpaperstudio.app.museum.text
import java.io.IOException
import java.net.URLEncoder

/**
 * Library of Congress photos/prints/drawings (keyless JSON API).
 *
 * `loc.gov/{portal}/?fo=json` returns the page's own data; `at=results,pagination`
 * trims the response to what the gallery needs. The portal sits behind
 * Cloudflare, which can answer a non-browser request with an HTML challenge
 * page — that is surfaced as an [IOException] for the failed-source banner
 * instead of an empty result set.
 */
class LibraryOfCongressSource(private val http: HttpFetcher) : ArtworkSource {

    override val id: MuseumSourceId = MuseumSourceId.LOC
    override val remote: Boolean = true

    override suspend fun search(query: String, page: Int, pageSize: Int): MuseumPage {
        val q = query.trim()
        val url = "$BASE/photos/?fo=json&at=results,pagination&c=$pageSize&sp=${page + 1}" +
            if (q.isBlank()) "" else "&q=${encode(q)}"
        val root = MiniJson.parseObject(http.getText(url, HEADERS))
            ?: throw IOException("Library of Congress yanıtı JSON değil")
        val artworks = root.children("results")
            .mapNotNull { it.asObject()?.let(::locArtwork) }
        val pages = root.child("pagination")?.int("of") ?: 0
        return MuseumPage(artworks, hasMore = page + 1 < pages)
    }

    override suspend fun featured(limit: Int): List<MuseumArtwork> =
        runCatching { search("", 0, limit).artworks }.getOrDefault(emptyList())

    override suspend fun artworkById(sourceId: String): MuseumArtwork? {
        val clean = sourceId.trim('/')
        if (clean.isBlank()) return null
        val body = runCatching {
            http.getText("$BASE/item/$clean/?fo=json&at=item", HEADERS)
        }.getOrNull() ?: return null
        val root = MiniJson.parseObject(body) ?: return null
        val item = root.child("item")?.toMutableMap() ?: root.toMutableMap()
        // The item endpoint does not repeat the result's `id`, so restore it.
        item["id"] = "loc.gov/item/$clean/"
        return locArtwork(item)
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

    companion object {
        private const val BASE = "https://www.loc.gov"

        /** A browser-like set: loc.gov's edge answers bare clients with a challenge. */
        private val HEADERS = mapOf(
            "User-Agent" to com.wallpaperstudio.app.museum.MuseumImageHeaders.BROWSER_USER_AGENT,
            "Accept" to "application/json, text/plain;q=0.8"
        )
    }
}
