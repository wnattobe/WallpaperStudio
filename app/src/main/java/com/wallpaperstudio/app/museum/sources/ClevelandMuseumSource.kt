package com.wallpaperstudio.app.museum.sources

import com.wallpaperstudio.app.domain.model.MuseumArtwork
import com.wallpaperstudio.app.domain.model.MuseumSourceId
import com.wallpaperstudio.app.museum.HttpFetcher
import com.wallpaperstudio.app.museum.MiniJson
import com.wallpaperstudio.app.museum.asObject
import com.wallpaperstudio.app.museum.child
import com.wallpaperstudio.app.museum.children
import com.wallpaperstudio.app.museum.clevelandArtwork
import com.wallpaperstudio.app.museum.int
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.net.URLEncoder

/**
 * Cleveland Museum of Art Open Access API.
 *
 * Queries are restricted with `cc0=1&has_image=1`, which is exactly the flag the
 * museum uses for images it publishes under CC0; the same flag is read back per
 * record so rights are never assumed.
 */
class ClevelandMuseumSource(private val http: HttpFetcher) : ArtworkSource {

    override val id: MuseumSourceId = MuseumSourceId.CLEVELAND
    override val remote: Boolean = true

    override suspend fun search(query: String, page: Int, pageSize: Int): MuseumPage {
        val q = query.trim()
        val url = "$BASE/artworks/?cc0=1&has_image=1&limit=$pageSize&skip=${page * pageSize}" +
            if (q.isBlank()) "" else "&q=${URLEncoder.encode(q, "UTF-8")}"
        val body = http.getText(url)
        val root = MiniJson.parseObject(body)
            ?: throw java.io.IOException("Cleveland yanıtı JSON değil")
        val total = root.child("info")?.int("total") ?: 0
        val artworks = root.children("data").mapNotNull { it.asObject()?.let(::clevelandArtwork) }
        return MuseumPage(artworks, hasMore = (page + 1) * pageSize < total)
    }

    override suspend fun featured(limit: Int): List<MuseumArtwork> = coroutineScope {
        val gate = Semaphore(3)
        FEATURED_IDS.take(limit).map { objectId ->
            async { gate.withPermit { artworkById(objectId) } }
        }.awaitAll().filterNotNull()
    }

    override suspend fun artworkById(sourceId: String): MuseumArtwork? {
        val body = runCatching { http.getText("$BASE/artworks/$sourceId") }.getOrNull() ?: return null
        val data = MiniJson.parseObject(body)?.child("data") ?: return null
        return clevelandArtwork(data)
    }

    companion object {
        private const val BASE = "https://openaccess-api.clevelandart.org/api"

        /** Verified CC0 highlights. */
        private val FEATURED_IDS = listOf("1960.81", "1958.39")
    }
}
