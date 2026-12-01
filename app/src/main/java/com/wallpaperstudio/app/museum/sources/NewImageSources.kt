package com.wallpaperstudio.app.museum.sources

import com.wallpaperstudio.app.domain.model.MuseumArtwork
import com.wallpaperstudio.app.domain.model.MuseumSourceId
import com.wallpaperstudio.app.museum.HttpFetcher
import com.wallpaperstudio.app.museum.MiniJson
import com.wallpaperstudio.app.museum.asObject
import com.wallpaperstudio.app.museum.child
import com.wallpaperstudio.app.museum.children
import com.wallpaperstudio.app.museum.flickrArtwork
import com.wallpaperstudio.app.museum.idString
import com.wallpaperstudio.app.museum.int
import com.wallpaperstudio.app.museum.npsArtwork
import com.wallpaperstudio.app.museum.text
import com.wallpaperstudio.app.museum.wallhavenArtwork
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.io.IOException
import java.net.URLEncoder

private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

/** NPS parks API. Requires a key configured in Profile → Hizmetler → API Sağlayıcıları. */
class NpsSource(
    private val http: HttpFetcher,
    private val apiKey: String
) : ArtworkSource {
    override val id = MuseumSourceId.NPS
    override val remote = true

    override suspend fun search(query: String, page: Int, pageSize: Int): MuseumPage {
        val q = query.trim()
        val term = if (q.isEmpty()) "" else "&q=${encode(q)}"
        val url = "$BASE/parks?api_key=${encode(apiKey)}&limit=$pageSize&start=${page * pageSize}" +
            "$term&fields=id,fullName,description,images,url,designation,credit"
        val root = MiniJson.parseObject(http.getText(url, headers()))
            ?: throw IOException("NPS yanıtı JSON değil")
        root.text("error")?.let { throw IOException("NPS: $it") }
        val artworks = root.children("data").mapNotNull { it.asObject()?.let(::npsArtwork) }
        val total = root.child("total")?.let { (it as? Number)?.toInt() } ?: artworks.size
        return MuseumPage(artworks, hasMore = (page + 1) * pageSize < total)
    }

    override suspend fun featured(limit: Int): List<MuseumArtwork> =
        search("", 0, limit).artworks

    override suspend fun artworkById(sourceId: String): MuseumArtwork? =
        runCatching {
            val url = "$BASE/parks?api_key=${encode(apiKey)}&parkCode=$sourceId&limit=1" +
                "&fields=id,fullName,description,images,url,designation,credit"
            MiniJson.parseObject(http.getText(url, headers()))
                ?.children("data")?.firstOrNull()?.asObject()?.let(::npsArtwork)
        }.getOrNull()

    private fun headers() = mapOf(
        "User-Agent" to "WallpaperStudio/1.0 (personal Android wallpaper app; NPS)",
        "Accept" to "application/json"
    )

    private companion object {
        const val BASE = "https://developer.nps.gov/api/v1"
    }
}

/** Flickr CC search. Requires a key; only CC-licensed photographs are mapped. */
class FlickrSource(
    private val http: HttpFetcher,
    private val apiKey: String
) : ArtworkSource {
    override val id = MuseumSourceId.FLICKR
    override val remote = true

    override suspend fun search(query: String, page: Int, pageSize: Int): MuseumPage {
        val url = "$BASE/rest/?method=flickr.photos.search&api_key=${encode(apiKey)}" +
            "&text=${encode(query.ifBlank { "nature landscape" })}&license=$LICENSES" +
            "&extras=$EXTRAS&format=json&nojsoncallback=1&safe_search=1" +
            "&page=${page + 1}&per_page=$pageSize&sort=relevance"
        val root = MiniJson.parseObject(http.getText(url, headers()))
            ?: throw IOException("Flickr yanıtı JSON değil")
        if (root.text("stat") != "ok") {
            throw IOException("Flickr: " + (root.child("message")?.text("content") ?: "hata"))
        }
        val photos = root.child("photos") ?: throw IOException("Flickr yanıtı beklenen biçimde değil")
        val artworks = photos.children("photo").mapNotNull { it.asObject()?.let(::flickrArtwork) }
        val total = photos.int("total") ?: artworks.size
        return MuseumPage(artworks, hasMore = (page + 1) * pageSize < total)
    }

    override suspend fun featured(limit: Int): List<MuseumArtwork> = coroutineScope {
        QUERIES.take(limit.coerceAtMost(QUERIES.size)).map { query ->
            async { runCatching { search(query, 0, 3).artworks.firstOrNull() }.getOrNull() }
        }.awaitAll().filterNotNull()
    }

    override suspend fun artworkById(sourceId: String): MuseumArtwork? = runCatching {
        search(sourceId, 0, 10).artworks.firstOrNull { it.sourceId == sourceId }
    }.getOrNull()

    private fun headers() = mapOf(
        "User-Agent" to "WallpaperStudio/1.0 (personal Android wallpaper app; Flickr)",
        "Accept" to "application/json"
    )

    private companion object {
        const val BASE = "https://www.flickr.com/services"
        const val LICENSES = "1,2,4,5,7,8,9,10"
        const val EXTRAS = "url_o,url_k,url_h,url_l,url_c,url_z,url_m,owner_name,license,date_taken,link"
        val QUERIES = listOf("nature landscape", "architecture", "wildlife", "macro flower", "city night")
    }
}

/**
 * Wallhaven search. SFW-only (`purity=100`), general + anime categories and a
 * 1920x1080 minimum are enforced on every request; 24 results per page.
 */
class WallhavenSource(
    private val http: HttpFetcher,
    private val apiKey: String? = null
) : ArtworkSource {
    override val id = MuseumSourceId.WALLHAVEN
    override val remote = true

    override suspend fun search(query: String, page: Int, pageSize: Int): MuseumPage {
        val key = apiKey?.takeIf { it.isNotBlank() }?.let { "&apikey=${encode(it)}" }.orEmpty()
        val url = "$BASE/search?q=${encode(query.ifBlank { "nature" })}" +
            "&categories=110&purity=100&atleast=1920x1080&sorting=toplist" +
            "&page=${page + 1}$key"
        val root = MiniJson.parseObject(http.getText(url, headers()))
            ?: throw IOException("Wallhaven yanıtı JSON değil")
        val data = root.children("data").mapNotNull { it.asObject()?.let(::wallhavenArtwork) }
        val meta = root.child("meta")
        val last = meta?.int("last_page") ?: 1
        return MuseumPage(data, hasMore = (page + 1) < last)
    }

    override suspend fun featured(limit: Int): List<MuseumArtwork> =
        search("", 0, limit.coerceAtMost(24)).artworks.take(limit)

    override suspend fun artworkById(sourceId: String): MuseumArtwork? = runCatching {
        val url = "$BASE/w/$sourceId"
        val root = MiniJson.parseObject(http.getText(url, headers()))
        root?.child("data")?.let(::wallhavenArtwork)
    }.getOrNull()

    private fun headers() = mapOf(
        "User-Agent" to "WallpaperStudio/1.0 (personal Android wallpaper app; Wallhaven SFW)",
        "Accept" to "application/json"
    )

    private companion object {
        const val BASE = "https://wallhaven.cc/api/v1"
    }
}

