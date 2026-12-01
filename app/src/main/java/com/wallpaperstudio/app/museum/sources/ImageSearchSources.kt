package com.wallpaperstudio.app.museum.sources

import com.wallpaperstudio.app.domain.model.MuseumArtwork
import com.wallpaperstudio.app.domain.model.MuseumSourceId
import com.wallpaperstudio.app.museum.HttpFetcher
import com.wallpaperstudio.app.museum.MiniJson
import com.wallpaperstudio.app.museum.asObject
import com.wallpaperstudio.app.museum.child
import com.wallpaperstudio.app.museum.children
import com.wallpaperstudio.app.museum.openverseArtwork
import com.wallpaperstudio.app.museum.text
import com.wallpaperstudio.app.museum.wikimediaArtwork
import java.net.URLEncoder

/**
 * Wikimedia Commons image search (official MediaWiki API).
 *
 * This is a *supplementary image source*: it is searched when a museum's own
 * image host refuses the request, and it is also browsable in the gallery.
 * Commons holds user-uploaded files, so the mapper copies the licence recorded
 * in `extmetadata` and never assumes a file is public domain.
 */
class WikimediaSource(private val http: HttpFetcher) : ArtworkSource {

    override val id: MuseumSourceId = MuseumSourceId.WIKIMEDIA
    override val remote: Boolean = true

    override suspend fun search(query: String, page: Int, pageSize: Int): MuseumPage {
        val q = query.trim().ifBlank { "painting" }
        val offset = page * pageSize
        val url = "$BASE?action=query&format=json&generator=search" +
            "&gsrsearch=${encode(q)}&gsrnamespace=6&gsrlimit=$pageSize&gsroffset=$offset" +
            "&prop=imageinfo&iiprop=url%7Cextmetadata&iiurlwidth=600"
        val root = MiniJson.parseObject(http.getText(url, HEADERS))
            ?: throw java.io.IOException("Wikimedia yanıtı JSON değil")
        val pages = root.child("query")?.child("pages")
        val artworks = pages?.values.orEmpty()
            .mapNotNull { it.asObject()?.let(::wikimediaArtwork) }
        return MuseumPage(artworks, hasMore = root.child("continue") != null)
    }

    /** Commons has no curated feed; the gallery row is built from the museums. */
    override suspend fun featured(limit: Int): List<MuseumArtwork> = emptyList()

    override suspend fun artworkById(sourceId: String): MuseumArtwork? {
        val url = "$BASE?action=query&format=json&pageids=$sourceId" +
            "&prop=imageinfo&iiprop=url%7Cextmetadata&iiurlwidth=1200"
        val body = runCatching { http.getText(url, HEADERS) }.getOrNull() ?: return null
        val page = MiniJson.parseObject(body)?.child("query")?.child("pages")
            ?.values?.firstOrNull()?.asObject() ?: return null
        return wikimediaArtwork(page)
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

    companion object {
        private const val BASE = "https://commons.wikimedia.org/w/api.php"

        /** Wikimedia's policy requires an identifiable User-Agent. */
        private val HEADERS = mapOf(
            "User-Agent" to "WallpaperStudio/1.0 (personal Android wallpaper app; artwork search)",
            "Accept" to "application/json"
        )
    }
}

/**
 * Openverse image search — a supplementary visual source covering Flickr,
 * museums and other CC-licensed collections. Results carry their own licence and
 * creator fields, which are copied verbatim.
 */
class OpenverseSource(private val http: HttpFetcher) : ArtworkSource {

    override val id: MuseumSourceId = MuseumSourceId.OPENVERSE
    override val remote: Boolean = true

    override suspend fun search(query: String, page: Int, pageSize: Int): MuseumPage {
        val q = query.trim().ifBlank { "painting" }
        val url = "$BASE/images/?q=${encode(q)}&page_size=${pageSize.coerceAtMost(20)}&page=${page + 1}"
        val root = MiniJson.parseObject(http.getText(url, HEADERS))
            ?: throw java.io.IOException("Openverse yanıtı JSON değil")
        val artworks = root.children("results")
            .mapNotNull { it.asObject()?.let(::openverseArtwork) }
        val pageCount = root.text("page_count")?.toIntOrNull()
            ?: (root["page_count"] as? Number)?.toInt()
            ?: 0
        return MuseumPage(artworks, hasMore = pageCount > page + 1)
    }

    override suspend fun featured(limit: Int): List<MuseumArtwork> = emptyList()

    override suspend fun artworkById(sourceId: String): MuseumArtwork? {
        val body = runCatching { http.getText("$BASE/images/$sourceId/", HEADERS) }.getOrNull()
            ?: return null
        return MiniJson.parseObject(body)?.let(::openverseArtwork)
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

    companion object {
        private const val BASE = "https://api.openverse.org/v1"

        private val HEADERS = mapOf(
            "User-Agent" to "WallpaperStudio/1.0 (personal Android wallpaper app; image search)",
            "Accept" to "application/json"
        )
    }
}
