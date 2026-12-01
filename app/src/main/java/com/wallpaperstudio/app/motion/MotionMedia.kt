package com.wallpaperstudio.app.motion

import com.wallpaperstudio.app.museum.HttpFetcher
import com.wallpaperstudio.app.museum.MiniJson
import com.wallpaperstudio.app.museum.asObject
import com.wallpaperstudio.app.museum.child
import com.wallpaperstudio.app.museum.children
import com.wallpaperstudio.app.museum.idString
import com.wallpaperstudio.app.museum.int
import com.wallpaperstudio.app.museum.text
import java.io.IOException
import java.net.URLEncoder

/** A provider of real, playable motion media. No second wallpaper engine is created. */
enum class MotionSourceId(
    val key: String,
    val label: String,
    val description: String,
    val homeUrl: String
) {
    WIKIMEDIA("wikimedia", "Wikimedia Motion", "MP4/WebM videolar ve animasyonlar", "https://commons.wikimedia.org"),
    USER("user", "Kullanıcı Videosu", "Photo Picker ile seçilen kendi videoların", "")
}

/** One playable motion item with the rights metadata needed for attribution. */
data class MotionMedia(
    val key: String,
    val source: MotionSourceId,
    val sourceId: String,
    val title: String,
    val creator: String,
    val posterUrl: String?,
    val mediaUrl: String,
    val mimeType: String,
    val durationLabel: String,
    val width: Int,
    val height: Int,
    val license: String,
    val attribution: String,
    val sourceUrl: String,
    val isDownloadable: Boolean = true
)

data class MotionPage(val items: List<MotionMedia>, val hasMore: Boolean)

interface MotionSource {
    val id: MotionSourceId
    suspend fun search(query: String, page: Int, pageSize: Int): MotionPage
    suspend fun featured(limit: Int): List<MotionMedia>
}

object MotionRegistry {
    fun sources(http: HttpFetcher): List<MotionSource> = listOf(
        WikimediaVideoSource(http)
    )
}

private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

private fun isVideoUrl(url: String?): Boolean {
    if (url.isNullOrBlank()) return false
    val path = url.substringBefore('?').lowercase()
    return path.endsWith(".mp4") || path.endsWith(".webm") || path.endsWith(".m4v")
}

/** Wikimedia Commons motion files; static images are rejected, not listed as videos. */
class WikimediaVideoSource(private val http: HttpFetcher) : MotionSource {
    override val id = MotionSourceId.WIKIMEDIA

    override suspend fun search(query: String, page: Int, pageSize: Int): MotionPage {
        val term = query.trim().ifBlank { "ocean" }
        val url = "https://commons.wikimedia.org/w/api.php?action=query&generator=search" +
            "&gsrsearch=${encode("filetype:video $term")}&gsrnamespace=6" +
            "&gsrlimit=$pageSize&gsroffset=${page * pageSize}&prop=imageinfo" +
            "&iiprop=url%7Csize%7Cmime%7Cextmetadata&iiurlwidth=640&format=json"
        val root = MiniJson.parseObject(http.getText(url, headers()))
            ?: throw IOException("Wikimedia video yanıtı JSON değil")
        val queryNode = root.child("query")
        val pages = queryNode?.child("pages")?.values?.mapNotNull { it.asObject() }.orEmpty()
        val items = pages.mapNotNull { pageNode ->
            val info = pageNode.children("imageinfo").firstOrNull()?.asObject() ?: return@mapNotNull null
            val mime = info.text("mime")?.lowercase().orEmpty()
            if (mime != "video/mp4" && mime != "video/webm") return@mapNotNull null
            val mediaUrl = info.text("url") ?: return@mapNotNull null
            if (!isVideoUrl(mediaUrl)) return@mapNotNull null
            val meta = info.child("extmetadata")
            val licence = meta?.child("LicenseShortName")?.text("value") ?: "Wikimedia Commons"
            val artist = meta?.child("Artist")?.text("value")
                ?.replace(Regex("<[^>]+>"), " ")?.replace(Regex("\\s+"), " ")?.trim()
                ?.takeIf { it.isNotBlank() } ?: "Wikimedia Commons kullanıcısı"
            val title = pageNode.text("title")?.removePrefix("File:")?.substringBeforeLast('.')
                ?: return@mapNotNull null
            val pageId = pageNode.idString("pageid") ?: title
            MotionMedia(
                key = "wikimedia:$pageId",
                source = MotionSourceId.WIKIMEDIA,
                sourceId = pageId,
                title = title,
                creator = artist,
                posterUrl = info.text("thumburl"),
                mediaUrl = mediaUrl,
                mimeType = mime,
                durationLabel = "",
                width = info.int("width") ?: 0,
                height = info.int("height") ?: 0,
                license = "Wikimedia Commons — $licence",
                attribution = "$artist · Wikimedia Commons · $licence",
                sourceUrl = info.text("descriptionurl")
                    ?: "https://commons.wikimedia.org/?curid=$pageId"
            )
        }
        val hasMore = queryNode?.child("continue") != null
        return MotionPage(items, hasMore)
    }

    override suspend fun featured(limit: Int): List<MotionMedia> =
        search("nature", 0, limit).items

    private fun headers() = mapOf(
        "User-Agent" to "WallpaperStudio/1.0 (personal Android wallpaper app; Wikimedia motion)",
        "Accept" to "application/json"
    )
}
