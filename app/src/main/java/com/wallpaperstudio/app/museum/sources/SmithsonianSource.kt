package com.wallpaperstudio.app.museum.sources

import com.wallpaperstudio.app.domain.model.MuseumArtwork
import com.wallpaperstudio.app.domain.model.MuseumSourceId
import com.wallpaperstudio.app.museum.HttpFetcher
import com.wallpaperstudio.app.museum.MiniJson
import com.wallpaperstudio.app.museum.asObject
import com.wallpaperstudio.app.museum.child
import com.wallpaperstudio.app.museum.children
import com.wallpaperstudio.app.museum.int
import com.wallpaperstudio.app.museum.smithsonianArtwork
import com.wallpaperstudio.app.museum.text
import java.io.IOException
import java.net.URLEncoder

/**
 * Smithsonian Open Access (`api.si.edu/openaccess/api/v1.0`).
 *
 * Requires a free api.data.gov key. Search is restricted to records with online
 * images (`online_media_type:Images`), and the mapper only labels media CC0 when
 * the record's own `usage.access` says so.
 */
class SmithsonianSource(
    private val http: HttpFetcher,
    private val apiKey: String
) : ArtworkSource {

    override val id: MuseumSourceId = MuseumSourceId.SMITHSONIAN
    override val remote: Boolean = true

    override suspend fun search(query: String, page: Int, pageSize: Int): MuseumPage {
        val rows = pageSize.coerceIn(1, 100)
        val start = page * rows
        val q = query.trim()
        // The API silently ignores a query that is *only* a field filter (a bare
        // `online_media_type:Images` returns every record, none of them with
        // media attached), so the filter must be combined with a real term.
        val term = if (q.isBlank()) {
            "$BROWSE_TERM AND online_media_type:Images"
        } else {
            "$q AND online_media_type:Images"
        }
        val url = "$BASE/search?api_key=${encode(apiKey)}&q=${encode(term)}" +
            "&start=$start&rows=$rows&sort=relevancy"
        val root = MiniJson.parseObject(http.getText(url, HEADERS))
            ?: throw IOException("Smithsonian yanıtı JSON değil")
        val response = root.child("response")
            ?: throw IOException("Smithsonian: ${root.text("message") ?: "yanıt beklenen biçimde değil"}")
        val artworks = response.children("rows")
            .mapNotNull { it.asObject()?.let(::smithsonianArtwork) }
        val total = response.int("rowCount") ?: 0
        return MuseumPage(artworks, hasMore = start + rows < total)
    }

    override suspend fun featured(limit: Int): List<MuseumArtwork> =
        runCatching { search("", 0, limit).artworks }.getOrDefault(emptyList())

    override suspend fun artworkById(sourceId: String): MuseumArtwork? {
        if (sourceId.isBlank()) return null
        val url = "$BASE/content/${encode(sourceId)}?api_key=${encode(apiKey)}"
        val body = runCatching { http.getText(url, HEADERS) }.getOrNull() ?: return null
        val root = MiniJson.parseObject(body) ?: return null
        val response = root.child("response") ?: return null
        val row = when {
            response.child("content") != null -> response
            response.child("row") != null -> response.child("row")!!
            else -> return null
        }
        return smithsonianArtwork(row)
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

    companion object {
        private const val BASE = "https://api.si.edu/openaccess/api/v1.0"

        /** Broad browse term used when the user has not typed a query. */
        private const val BROWSE_TERM = "art"

        private val HEADERS = mapOf(
            "User-Agent" to "WallpaperStudio/1.0 (personal Android wallpaper app; Smithsonian Open Access)",
            "Accept" to "application/json"
        )
    }
}
