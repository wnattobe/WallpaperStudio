package com.wallpaperstudio.app.museum.sources

import com.wallpaperstudio.app.domain.model.MuseumArtwork
import com.wallpaperstudio.app.domain.model.MuseumSourceId
import com.wallpaperstudio.app.museum.HttpFetcher
import com.wallpaperstudio.app.museum.MiniJson
import com.wallpaperstudio.app.museum.asObject
import com.wallpaperstudio.app.museum.child
import com.wallpaperstudio.app.museum.children
import com.wallpaperstudio.app.museum.int
import com.wallpaperstudio.app.museum.text
import com.wallpaperstudio.app.museum.vamArtwork
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.net.URLEncoder

/**
 * Victoria and Albert Museum (London) — Collection API v2.
 *
 * Keyless and high-resolution: `api.vam.ac.uk/v2/objects/search` returns
 * metadata and `_primaryImageId`, while the images are served by the museum's
 * IIIF host (`framemark.vam.ac.uk`). Only records that actually have an image are
 * requested (`images_exist=1`), so a card is never empty by design.
 */
class VictoriaAlbertSource(private val http: HttpFetcher) : ArtworkSource {

    override val id: MuseumSourceId = MuseumSourceId.VAM
    override val remote: Boolean = true

    override suspend fun search(query: String, page: Int, pageSize: Int): MuseumPage {
        val q = query.trim().ifBlank { "william morris" }
        val url = "$BASE/objects/search?q=${encode(q)}&page=${page + 1}" +
            "&page_size=$pageSize&images_exist=1"
        val root = MiniJson.parseObject(http.getText(url))
            ?: throw java.io.IOException("V&A yanıtı JSON değil")
        val info = root.child("info")
        val pages = info?.int("pages") ?: 0
        val artworks = root.children("records").mapNotNull { it.asObject()?.let(::vamArtwork) }
        return MuseumPage(artworks, hasMore = page + 1 < pages)
    }

    override suspend fun featured(limit: Int): List<MuseumArtwork> = coroutineScope {
        FEATURED_IDS.take(limit).map { id ->
            async { runCatching { artworkById(id) }.getOrNull() }
        }.awaitAll().filterNotNull()
    }

    override suspend fun artworkById(sourceId: String): MuseumArtwork? {
        val body = runCatching { http.getText("$BASE/museumobject/$sourceId") }.getOrNull()
            ?: return null
        val record = MiniJson.parseObject(body)?.child("record") ?: return null
        return vamArtwork(record)
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

    companion object {
        private const val BASE = "https://api.vam.ac.uk/v2"

        /** Verified image-bearing highlights (Morris wallpaper, embroidery, ceramics). */
        private val FEATURED_IDS = listOf("O78906", "O78889", "O89661")
    }
}
