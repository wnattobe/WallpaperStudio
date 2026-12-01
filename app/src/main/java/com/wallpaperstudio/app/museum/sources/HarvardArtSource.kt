package com.wallpaperstudio.app.museum.sources

import com.wallpaperstudio.app.domain.model.MuseumArtwork
import com.wallpaperstudio.app.domain.model.MuseumSourceId
import com.wallpaperstudio.app.museum.HttpFetcher
import com.wallpaperstudio.app.museum.MiniJson
import com.wallpaperstudio.app.museum.asObject
import com.wallpaperstudio.app.museum.child
import com.wallpaperstudio.app.museum.children
import com.wallpaperstudio.app.museum.harvardArtwork
import com.wallpaperstudio.app.museum.int
import com.wallpaperstudio.app.museum.text
import java.io.IOException
import java.net.URLEncoder

/**
 * Harvard Art Museums API (`api.harvardartmuseums.org`).
 *
 * Requires a free key (about 2,500 calls/day). Only objects with images are
 * requested (`hasimage=1`); `imagepermissionlevel == 0` marks open access, and
 * the mapper never overrides that flag.
 */
class HarvardArtSource(
    private val http: HttpFetcher,
    private val apiKey: String
) : ArtworkSource {

    override val id: MuseumSourceId = MuseumSourceId.HARVARD
    override val remote: Boolean = true

    override suspend fun search(query: String, page: Int, pageSize: Int): MuseumPage {
        val size = pageSize.coerceIn(1, 100)
        val q = query.trim()
        val url = "$BASE/object?apikey=${encode(apiKey)}&size=$size&page=${page + 1}" +
            "&hasimage=1&fields=$FIELDS" + if (q.isBlank()) "" else "&q=${encode(q)}"
        val root = MiniJson.parseObject(http.getText(url, HEADERS))
            ?: throw IOException("Harvard yanıtı JSON değil")
        root.text("error")?.let { throw IOException("Harvard: $it") }
        val artworks = root.children("records")
            .mapNotNull { it.asObject()?.let(::harvardArtwork) }
        val pages = root.child("info")?.int("pages") ?: 0
        return MuseumPage(artworks, hasMore = page + 1 < pages)
    }

    override suspend fun featured(limit: Int): List<MuseumArtwork> =
        runCatching { search("", 0, limit).artworks }.getOrDefault(emptyList())

    override suspend fun artworkById(sourceId: String): MuseumArtwork? {
        if (sourceId.isBlank()) return null
        val url = "$BASE/object/$sourceId?apikey=${encode(apiKey)}&fields=$FIELDS"
        val body = runCatching { http.getText(url, HEADERS) }.getOrNull() ?: return null
        val record = MiniJson.parseObject(body) ?: return null
        return harvardArtwork(record)
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

    companion object {
        private const val BASE = "https://api.harvardartmuseums.org"
        private const val FIELDS =
            "id,objectid,title,people,dated,yearbegin,medium,dimensions,division," +
                "creditline,copyright,imagepermissionlevel,primaryimageurl,url,classification,culture"

        private val HEADERS = mapOf(
            "User-Agent" to "WallpaperStudio/1.0 (personal Android wallpaper app; Harvard Art Museums)",
            "Accept" to "application/json"
        )
    }
}
