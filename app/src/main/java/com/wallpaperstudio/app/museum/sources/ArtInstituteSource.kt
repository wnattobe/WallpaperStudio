package com.wallpaperstudio.app.museum.sources

import com.wallpaperstudio.app.domain.model.MuseumArtwork
import com.wallpaperstudio.app.domain.model.MuseumSourceId
import com.wallpaperstudio.app.museum.HttpFetcher
import com.wallpaperstudio.app.museum.MiniJson
import com.wallpaperstudio.app.museum.asObject
import com.wallpaperstudio.app.museum.articArtwork
import com.wallpaperstudio.app.museum.child
import com.wallpaperstudio.app.museum.children
import com.wallpaperstudio.app.museum.int
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.net.URLEncoder

/**
 * Art Institute of Chicago API (Elasticsearch-backed `/artworks/search`).
 *
 * Images are served through the museum's public IIIF service
 * (`https://www.artic.edu/iiif/2/<image_id>`), as their documentation asks.
 */
class ArtInstituteSource(private val http: HttpFetcher) : ArtworkSource {

    override val id: MuseumSourceId = MuseumSourceId.ARTIC
    override val remote: Boolean = true

    override suspend fun search(query: String, page: Int, pageSize: Int): MuseumPage {
        val q = query.trim()
        val url = "$BASE/artworks/search?limit=$pageSize&page=${page + 1}&fields=$FIELDS" +
            if (q.isBlank()) "" else "&q=${URLEncoder.encode(q, "UTF-8")}"
        val body = http.getText(url, AIC_HEADERS)
        // An HTML challenge page or any non-JSON answer is a failure, not an
        // empty result page; otherwise the gallery would silently look empty.
        val root = MiniJson.parseObject(body)
            ?: throw java.io.IOException("Art Institute yanıtı JSON değil")
        val currentPage = root.child("pagination")?.int("current_page") ?: (page + 1)
        val totalPages = root.child("pagination")?.int("total_pages") ?: 0
        val artworks = root.children("data").mapNotNull { it.asObject()?.let(::articArtwork) }
        return MuseumPage(artworks, hasMore = currentPage < totalPages)
    }

    override suspend fun featured(limit: Int): List<MuseumArtwork> = coroutineScope {
        val gate = Semaphore(3)
        FEATURED_IDS.take(limit).map { objectId ->
            async { gate.withPermit { artworkById(objectId) } }
        }.awaitAll().filterNotNull()
    }

    override suspend fun artworkById(sourceId: String): MuseumArtwork? {
        val body = runCatching { http.getText("$BASE/artworks/$sourceId?fields=$FIELDS", AIC_HEADERS) }
            .getOrNull() ?: return null
        val data = MiniJson.parseObject(body)?.child("data") ?: return null
        return articArtwork(data)
    }

    companion object {
        private const val BASE = "https://api.artic.edu/api/v1"
        private const val FIELDS =
            "id,title,artist_title,artist_display,date_display,date_start,medium_display," +
                "dimensions,department_title,image_id,is_public_domain,classification_title"

        /**
         * The Art Institute asks every client to identify itself through this
         * header; without it the API answers requests from mobile clients with
         * HTTP 403.
         */
        private val AIC_HEADERS = mapOf(
            "AIC-User-Agent" to "WallpaperStudio/1.0 (personal Android wallpaper app)"
        )

        /** Verified public-domain highlights. */
        private val FEATURED_IDS = listOf("16568", "14598", "81545")
    }
}
