package com.wallpaperstudio.app.museum

import com.wallpaperstudio.app.domain.model.MuseumArtwork
import com.wallpaperstudio.app.domain.model.MuseumSourceId
import com.wallpaperstudio.app.domain.model.RightsStatus

/**
 * Pure mappers for the content providers added in the provider-expansion phase.
 *
 * Every mapper rejects a record when the image reference is missing, so a failed
 * upstream record can never become an empty card. Rights are copied from the
 * provider's own metadata — community uploads are never declared CC0.
 */

private fun isImageUrl(url: String?): Boolean {
    if (url.isNullOrBlank()) return false
    val path = url.substringBefore('?').lowercase()
    return path.endsWith(".jpg") || path.endsWith(".jpeg") ||
        path.endsWith(".png") || path.endsWith(".webp")
}

/** National Park Service park record (`developer.nps.gov/api/v1/parks`). */
fun npsArtwork(json: Map<String, Any?>): MuseumArtwork? {
    val id = json.text("id") ?: return null
    val image = json.children("images")
        .mapNotNull { it.asObject() }
        .firstOrNull { isImageUrl(it.text("url")) } ?: return null
    val url = image.text("url") ?: return null
    val title = image.text("title")?.takeIf { it.isNotBlank() }
        ?: json.text("fullName") ?: return null
    val credit = image.text("credit")?.takeIf { it.isNotBlank() }
        ?: json.text("credit") ?: "National Park Service"
    return MuseumArtwork(
        key = "${MuseumSourceId.NPS.key}:$id",
        sourceId = id,
        source = MuseumSourceId.NPS,
        title = title.sanitizeText(),
        artist = credit,
        date = "",
        medium = json.text("designation").orEmpty(),
        dimensions = "",
        department = "National Park Service",
        thumbUrl = url,
        imageUrl = url,
        sourceUrl = json.text("url") ?: "https://www.nps.gov/places/$id.htm",
        rights = RightsStatus.OPEN_ACCESS,
        license = "National Park Service — kamu malı (NPS görsel kullanım koşulları)",
        attribution = credit,
        classification = "park"
    ).sanitized()
}

/** Flickr photo from `flickr.photos.search` with `extras` includinglicence + URLs. */
fun flickrArtwork(json: Map<String, Any?>): MuseumArtwork? {
    val id = json.text("id") ?: return null
    val licence = json.text("license").orEmpty()
    val licenceLabel = FLICKR_LICENSES[licence] ?: return null
    val url = listOf("url_o", "url_k", "url_h", "url_l", "url_c", "url_z", "url_m")
        .mapNotNull { json.text(it) }
        .firstOrNull(::isImageUrl) ?: return null
    val thumb = listOf("url_z", "url_c", "url_m", "url_l")
        .mapNotNull { json.text(it) }
        .firstOrNull(::isImageUrl) ?: url
    val owner = json.text("ownername")?.takeIf { it.isNotBlank() }
        ?: json.text("owner") ?: "Flickr kullanıcısı"
    return MuseumArtwork(
        key = "${MuseumSourceId.FLICKR.key}:$id",
        sourceId = id,
        source = MuseumSourceId.FLICKR,
        title = (json.text("title")?.takeIf { it.isNotBlank() } ?: "Flickr fotoğrafı").sanitizeText(),
        artist = owner,
        date = json.text("datetaken")?.take(10).orEmpty(),
        medium = licenceLabel,
        dimensions = "",
        department = "Flickr Creative Commons",
        thumbUrl = thumb,
        imageUrl = url,
        sourceUrl = json.text("link")
            ?: "https://www.flickr.com/photos/${json.text("owner") ?: ""}/$id",
        rights = if (licence == "9" || licence == "10" || licence == "8") {
            RightsStatus.CC0
        } else {
            RightsStatus.RESTRICTED
        },
        license = "Flickr — $licenceLabel (atıf zorunlu)",
        attribution = "$owner · Flickr · $licenceLabel",
        classification = "photography"
    ).sanitized()
}

/** Wallhaven wallpaper. Community uploads are explicitly NOT treated as CC0. */
fun wallhavenArtwork(json: Map<String, Any?>): MuseumArtwork? {
    val id = json.text("id") ?: return null
    if (json.text("purity")?.lowercase() != "sfw") return null
    val full = json.text("path") ?: return null
    if (!isImageUrl(full)) return null
    val thumbs = json.child("thumbs")
    val thumb = thumbs?.text("large")?.takeIf(::isImageUrl) ?: full
    val uploader = json.child("uploader")?.text("username") ?: "Wallhaven kullanıcısı"
    val width = json.int("dimension_x") ?: 0
    val height = json.int("dimension_y") ?: 0
    if (width < 1080 || height < 720) return null
    return MuseumArtwork(
        key = "${MuseumSourceId.WALLHAVEN.key}:$id",
        sourceId = id,
        source = MuseumSourceId.WALLHAVEN,
        title = "Wallhaven $id · ${width}x${height}".sanitizeText(),
        artist = uploader,
        date = json.text("created_at")?.take(10).orEmpty(),
        medium = json.text("file_type").orEmpty(),
        dimensions = "${width}x${height}",
        department = "Wallhaven · ${json.text("category").orEmpty()}",
        thumbUrl = thumb,
        imageUrl = full,
        sourceUrl = json.text("url") ?: "https://wallhaven.cc/w/$id",
        rights = RightsStatus.UNKNOWN,
        license = "Wallhaven — topluluk yüklemesi, telif hakkı sahibindedir",
        attribution = "Wallhaven · $uploader",
        classification = json.text("category") ?: "wallpaper"
    ).sanitized()
}

private fun String.sanitizeText(): String =
    replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim()

/** Flickr licence ids that permit personal reuse with attribution (no ND/All Rights Reserved). */
private val FLICKR_LICENSES = mapOf(
    "1" to "CC BY-NC-SA",
    "2" to "CC BY-NC",
    "4" to "CC BY",
    "5" to "CC BY-SA",
    "7" to "Telif bilinmiyor",
    "8" to "ABD hükümeti kamu malı",
    "9" to "CC0",
    "10" to "Kamu malı işareti"
)
