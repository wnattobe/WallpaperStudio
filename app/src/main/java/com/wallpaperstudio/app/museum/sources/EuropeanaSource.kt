package com.wallpaperstudio.app.museum.sources

import com.wallpaperstudio.app.domain.model.MuseumArtwork
import com.wallpaperstudio.app.domain.model.MuseumSourceId
import com.wallpaperstudio.app.museum.HttpFetcher
import com.wallpaperstudio.app.museum.MiniJson
import com.wallpaperstudio.app.museum.asObject
import com.wallpaperstudio.app.museum.bool
import com.wallpaperstudio.app.museum.child
import com.wallpaperstudio.app.museum.children
import com.wallpaperstudio.app.museum.europeanaArtwork
import com.wallpaperstudio.app.museum.int
import com.wallpaperstudio.app.museum.text
import java.io.IOException
import java.net.URLEncoder

/**
 * Europeana Search API (record v2).
 *
 * Requires a free `wskey`. Results are limited to images that Europeana marks as
 * openly reusable (`reusability=open`, `media=true`, `qf=TYPE:IMAGE`); the
 * per-item rights statement is still copied, and CC BY items stay restricted in
 * this catalog because they require attribution/redistribution conditions.
 */
class EuropeanaSource(
    private val http: HttpFetcher,
    private val apiKey: String
) : ArtworkSource {

    override val id: MuseumSourceId = MuseumSourceId.EUROPEANA
    override val remote: Boolean = true

    override suspend fun search(query: String, page: Int, pageSize: Int): MuseumPage {
        val rows = pageSize.coerceIn(1, 100)
        // Europeana's `start` is 1-based: start=0 answers HTTP 400, so the first
        // page must be start=1 (this was only observable with a real key).
        val start = page * rows + 1
        val q = query.trim().ifBlank { "painting" }
        val url = "$BASE/record/v2/search.json?wskey=${encode(apiKey)}&query=${encode(q)}" +
            "&rows=$rows&start=$start&profile=rich&reusability=open&media=true&qf=TYPE%3AIMAGE"
        val root = MiniJson.parseObject(http.getText(url, HEADERS))
            ?: throw IOException("Europeana yanıtı JSON değil")
        if (root.bool("success") == false) {
            throw IOException("Europeana: ${root.text("error") ?: "istek reddedildi"}")
        }
        val artworks = root.children("items")
            .mapNotNull { it.asObject()?.let(::europeanaArtwork) }
        val total = root.int("totalResults") ?: 0
        return MuseumPage(artworks, hasMore = start + rows - 1 < total)
    }

    override suspend fun featured(limit: Int): List<MuseumArtwork> =
        runCatching { search("painting", 0, limit).artworks }.getOrDefault(emptyList())

    override suspend fun artworkById(sourceId: String): MuseumArtwork? {
        val id = sourceId.trim().takeIf { it.isNotBlank() } ?: return null
        // Record ids look like "/90402/SK_A_2344"; the record endpoint returns
        // the same item shape under `object`.
        val url = "$BASE/record/v2$id.json?wskey=${encode(apiKey)}"
        val body = runCatching { http.getText(url, HEADERS) }.getOrNull() ?: return null
        val root = MiniJson.parseObject(body) ?: return null
        if (root.bool("success") == false) return null
        val record = root.child("object") ?: return null
        return europeanaArtwork(record)
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

    companion object {
        private const val BASE = "https://api.europeana.eu"

        private val HEADERS = mapOf(
            "User-Agent" to "WallpaperStudio/1.0 (personal Android wallpaper app; Europeana)",
            "Accept" to "application/json"
        )
    }
}
