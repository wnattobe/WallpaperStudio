package com.wallpaperstudio.app.museum

import com.wallpaperstudio.app.domain.model.ArtClassifier
import com.wallpaperstudio.app.domain.model.MuseumArtwork
import com.wallpaperstudio.app.domain.model.MuseumSourceId
import com.wallpaperstudio.app.domain.model.RightsStatus
import com.wallpaperstudio.app.museum.sources.NationalGalleryIndex

/**
 * Provider → [MuseumArtwork] mappers.
 *
 * Each mapper only copies metadata that the provider actually returned; absent
 * fields stay empty instead of being guessed. Rights come from the provider's
 * own flag (`isPublicDomain`, `share_license_status`, `is_public_domain`,
 * `published_images.openaccess`) and are never derived from the artist or date.
 */

const val UNKNOWN_ARTIST = "Bilinmeyen sanatçı"

/** The Metropolitan Museum of Art — `/public/collection/v1/objects/{id}`. */
fun metArtwork(json: Map<String, Any?>): MuseumArtwork? {
    val objectId = json.idString("objectID") ?: return null
    val title = json.text("title") ?: return null
    val primary = json.text("primaryImage")
    val small = json.text("primaryImageSmall") ?: primary
    if (primary == null && small == null) return null

    val isPublicDomain = json.bool("isPublicDomain") == true
    return MuseumArtwork(
        key = "${MuseumSourceId.MET.key}:$objectId",
        sourceId = objectId,
        source = MuseumSourceId.MET,
        title = title,
        artist = json.text("artistDisplayName") ?: UNKNOWN_ARTIST,
        date = json.text("objectDate").orEmpty(),
        medium = json.text("medium").orEmpty(),
        dimensions = json.text("dimensions").orEmpty(),
        department = json.text("department").orEmpty(),
        thumbUrl = small,
        imageUrl = primary ?: small,
        sourceUrl = json.text("objectURL")
            ?: "https://www.metmuseum.org/art/collection/search/$objectId",
        rights = if (isPublicDomain) RightsStatus.OPEN_ACCESS else RightsStatus.RESTRICTED,
        license = if (isPublicDomain) {
            "The Met Open Access — kamu malı (CC0)"
        } else {
            "Telif korumalı — The Met API kamu malı olarak işaretlemedi"
        },
        attribution = json.text("creditLine") ?: "The Metropolitan Museum of Art, New York",
        year = json.int("objectBeginDate"),
        culture = json.text("culture"),
        classification = json.text("classification")
    ).sanitized()
}

/** Cleveland Museum of Art — `/api/artworks/{id}` and `/api/artworks/?q=`. */
fun clevelandArtwork(json: Map<String, Any?>): MuseumArtwork? {
    val id = json.idString("id") ?: return null
    val title = json.text("title") ?: return null

    val images = json.child("images")
    val web = images?.child("web")?.text("url")
    val print = images?.child("print")?.text("url")
    if (web == null && print == null) return null

    val creators = json.children("creators")
        .mapNotNull { it.asObject()?.text("description") }
    val artist = creators.firstOrNull() ?: UNKNOWN_ARTIST
    val cc0 = json.text("share_license_status")?.equals("CC0", ignoreCase = true) == true
    val accession = json.text("accession_number")
    val culture = json.textList("culture").joinToString(", ").ifBlank { null }

    return MuseumArtwork(
        key = "${MuseumSourceId.CLEVELAND.key}:$id",
        sourceId = id,
        source = MuseumSourceId.CLEVELAND,
        title = title,
        artist = artist,
        date = json.text("creation_date").orEmpty(),
        medium = json.text("technique").orEmpty(),
        dimensions = json.text("measurements").orEmpty(),
        department = json.text("department").orEmpty(),
        thumbUrl = web ?: print,
        imageUrl = print ?: web,
        sourceUrl = json.text("url")
            ?: "https://www.clevelandart.org/art/${accession ?: id}",
        rights = if (cc0) RightsStatus.CC0 else RightsStatus.RESTRICTED,
        license = if (cc0) {
            "Cleveland Open Access — CC0"
        } else {
            "Telif korumalı — Cleveland API CC0 olarak işaretlemedi"
        },
        attribution = "Cleveland Museum of Art" + accession?.let { ", $it" }.orEmpty(),
        year = json.int("creation_date_earliest") ?: ArtClassifier.firstYear(json.text("creation_date")),
        culture = culture,
        classification = json.text("type")
    ).sanitized()
}

/** Art Institute of Chicago — `/api/v1/artworks/{id}` and `/artworks/search`. */
fun articArtwork(json: Map<String, Any?>): MuseumArtwork? {
    val id = json.idString("id") ?: return null
    val title = json.text("title") ?: return null
    val imageId = json.text("image_id")
    val thumb = imageId?.let { "https://www.artic.edu/iiif/2/$it/full/400,/0/default.jpg" }
    val full = imageId?.let { "https://www.artic.edu/iiif/2/$it/full/full/0/default.jpg" }
    if (thumb == null && full == null) return null

    val publicDomain = json.bool("is_public_domain") == true
    val artist = json.text("artist_title")
        ?: json.text("artist_display")?.substringBefore("(")?.trim()

    return MuseumArtwork(
        key = "${MuseumSourceId.ARTIC.key}:$id",
        sourceId = id,
        source = MuseumSourceId.ARTIC,
        title = title,
        artist = artist?.takeIf { it.isNotBlank() } ?: UNKNOWN_ARTIST,
        date = json.text("date_display").orEmpty(),
        medium = json.text("medium_display").orEmpty(),
        dimensions = json.text("dimensions").orEmpty(),
        department = json.text("department_title").orEmpty(),
        thumbUrl = thumb,
        imageUrl = full,
        sourceUrl = "https://www.artic.edu/artworks/$id",
        rights = if (publicDomain) RightsStatus.OPEN_ACCESS else RightsStatus.RESTRICTED,
        license = if (publicDomain) {
            "Art Institute of Chicago — kamu malı (CC0)"
        } else {
            "Telif korumalı — Art Institute kamu malı olarak işaretlemedi"
        },
        attribution = "Art Institute of Chicago",
        year = json.int("date_start") ?: ArtClassifier.firstYear(json.text("date_display")),
        classification = json.text("classification_title")
    ).sanitized()
}

/**
 * Victoria and Albert Museum record.
 *
 * Search records expose flattened `_primaryTitle` / `_primaryMaker` fields while
 * the object endpoint returns `titles` / `artistMakerPerson`; both shapes are
 * handled here so the gallery and the detail screen agree.
 */
fun vamArtwork(record: Map<String, Any?>): MuseumArtwork? {
    val id = record.text("systemNumber") ?: return null
    val title = record.text("_primaryTitle")
        ?: record.children("titles").firstOrNull()?.asObject()?.text("title")
        ?: record.text("objectType")
        ?: return null

    val imageId = record.text("_primaryImageId")
        ?: record.textList("images").firstOrNull()
        ?: imageIdFromThumbnail(record)
        ?: return null

    val artist = record.child("_primaryMaker")?.text("name")
        ?: record.children("artistMakerPerson").firstOrNull()?.asObject()?.let { person ->
            person.child("name")?.text("text") ?: person.text("name")
        }
        ?: UNKNOWN_ARTIST

    val date = record.text("_primaryDate")
        ?: record.children("productionDates").firstOrNull()?.asObject()
            ?.child("date")?.text("text")
        ?: ""

    val dimensions = record.children("dimensions")
        .mapNotNull { it.asObject() }
        .mapNotNull { d ->
            val value = d.text("value") ?: return@mapNotNull null
            val unit = d.text("unit") ?: ""
            "${d.text("dimension") ?: ""} $value $unit".trim()
        }
        .joinToString(", ")

    val base = "https://framemark.vam.ac.uk/collections/$imageId"
    return MuseumArtwork(
        key = "${MuseumSourceId.VAM.key}:$id",
        sourceId = id,
        source = MuseumSourceId.VAM,
        title = title,
        artist = artist,
        date = date,
        medium = record.text("materialsAndTechniques").orEmpty(),
        dimensions = dimensions,
        department = record.text("objectType").orEmpty(),
        thumbUrl = "$base/full/!600,600/0/default.jpg",
        imageUrl = "$base/full/full/0/default.jpg",
        sourceUrl = "https://collections.vam.ac.uk/item/$id/",
        rights = RightsStatus.UNKNOWN,
        license = "Victoria and Albert Museum, London",
        attribution = record.text("accessionNumber")?.let { "V&A, $it" }
            ?: "Victoria and Albert Museum, London",
        year = ArtClassifier.firstYear(date),
        classification = record.text("objectType")
    ).sanitized()
}

/** The search endpoint also returns a thumbnail URL we can read the image id from. */
private fun imageIdFromThumbnail(record: Map<String, Any?>): String? {
    val thumb = record.child("_images")?.text("_primary_thumbnail") ?: return null
    return Regex("/collections/([^/]+)/").find(thumb)?.groupValues?.getOrNull(1)
}

/**
 * Wikimedia Commons file — `action=query&generator=search&prop=imageinfo`.
 *
 * Metadata comes from `extmetadata`; nothing is assumed. Commons files may be
 * freely licensed or fair-use, so the recorded `LicenseShortName` decides the
 * rights status.
 */
fun wikimediaArtwork(page: Map<String, Any?>): MuseumArtwork? {
    val pageId = page.idString("pageid") ?: return null
    val info = page.children("imageinfo").firstOrNull()?.asObject() ?: return null
    val full = info.text("url") ?: return null
    val meta = info.child("extmetadata")
    val licence = meta?.child("LicenseShortName")?.text("value")
    val objectName = meta?.child("ObjectName")?.text("value")
    val pageTitle = page.text("title")?.removePrefix("File:")?.substringBeforeLast('.') ?: ""
    val title = objectName?.takeIf { it.isNotBlank() } ?: pageTitle
    if (title.isBlank()) return null
    val artist = meta?.child("Artist")?.text("value")
        ?.replace(Regex("<[^>]+>"), " ")?.replace(Regex("\\s+"), " ")?.trim()
        ?.takeIf { it.isNotBlank() }
        ?: UNKNOWN_ARTIST
    val description = meta?.child("ImageDescription")?.text("value")
        ?.replace(Regex("<[^>]+>"), " ")?.replace(Regex("\\s+"), " ")?.trim()

    return MuseumArtwork(
        key = "${MuseumSourceId.WIKIMEDIA.key}:$pageId",
        sourceId = pageId,
        source = MuseumSourceId.WIKIMEDIA,
        title = title,
        artist = artist,
        date = "",
        medium = "",
        dimensions = "",
        department = "Wikimedia Commons",
        thumbUrl = info.text("thumburl") ?: full,
        imageUrl = full,
        sourceUrl = info.text("descriptionurl") ?: "https://commons.wikimedia.org/?curid=$pageId",
        rights = rightsForLicence(licence),
        license = licence?.let { "Wikimedia Commons — $it" }
            ?: "Wikimedia Commons — lisans bilgisi kayıtta yok",
        attribution = description ?: "Wikimedia Commons contributors",
        classification = null
    ).sanitized()
}

/** Openverse image (`/v1/images/`) — supplementary CC-licensed visual search. */
fun openverseArtwork(json: Map<String, Any?>): MuseumArtwork? {
    val id = json.text("id") ?: return null
    val title = json.text("title")?.takeIf { it.isNotBlank() }
        ?: json.text("foreign_landing_url")?.substringAfterLast('/')
        ?: return null
    val full = json.text("url") ?: json.text("thumbnail") ?: return null
    val licence = json.text("license")
    val creator = json.text("creator")?.takeIf { it.isNotBlank() } ?: UNKNOWN_ARTIST

    return MuseumArtwork(
        key = "${MuseumSourceId.OPENVERSE.key}:$id",
        sourceId = id,
        source = MuseumSourceId.OPENVERSE,
        title = title,
        artist = creator,
        date = "",
        medium = "",
        dimensions = "",
        department = json.text("source")?.let { "Openverse · $it" } ?: "Openverse",
        thumbUrl = json.text("thumbnail") ?: full,
        imageUrl = full,
        sourceUrl = json.text("foreign_landing_url") ?: "https://openverse.org/image/$id",
        rights = rightsForLicence(licence),
        license = licence?.let { "Openverse — $it" } ?: "Openverse — lisans bilgisi kayıtta yok",
        attribution = creator,
        classification = json.text("category")
    ).sanitized()
}

/** CC0 / public-domain licences are recognised; anything else stays restricted. */
private fun rightsForLicence(licence: String?): RightsStatus {
    val l = licence?.lowercase().orEmpty()
    return when {
        l.contains("cc0") || l.contains("public domain") || l.contains("pdm") -> RightsStatus.CC0
        l == "pd" || l.contains("pd-") -> RightsStatus.OPEN_ACCESS
        l.contains("cc by") -> RightsStatus.RESTRICTED
        else -> RightsStatus.UNKNOWN
    }
}

/** National Gallery of Art — record from the verified open-data index. */
fun ngaArtwork(entry: NationalGalleryIndex.Entry): MuseumArtwork {
    val base = "https://api.nga.gov/iiif/${entry.uuid}"
    return MuseumArtwork(
        key = "${MuseumSourceId.NGA.key}:${entry.objectId}",
        sourceId = entry.objectId,
        source = MuseumSourceId.NGA,
        title = entry.title,
        artist = entry.artist.ifBlank { UNKNOWN_ARTIST },
        date = entry.date,
        medium = entry.medium,
        dimensions = entry.dimensions,
        department = "National Gallery of Art",
        thumbUrl = "$base/full/!400,400/0/default.jpg",
        imageUrl = "$base/full/full/0/default.jpg",
        sourceUrl = "https://www.nga.gov/artworks/${entry.objectId}",
        rights = RightsStatus.OPEN_ACCESS,
        license = "NGA Open Access — kamu malı (CC0)",
        attribution = "National Gallery of Art, Washington",
        year = ArtClassifier.firstYear(entry.date)
    ).sanitized()
}

// --- Rijksmuseum (Linked Art / JSON-LD, data.rijksmuseum.nl) ----------------

/** Language ids used by the Rijksmuseum's Linked Art vocabulary. */
private const val LA_EN = "300388277"
private const val LA_NL = "300388256"

/**
 * Rijksmuseum object from `id.rijksmuseum.nl/{id}?_profile=la-framed`.
 *
 * Linked Art nests almost everything: titles are `identified_by`/`Name`
 * entries (one per language), the image is an `access_point` on a
 * `DigitalObject`, and the rights statement is attached to that digital object.
 * Only what the record actually carries is copied; the object's own rights
 * label/URL decides [RightsStatus].
 */
fun rijksArtwork(json: Map<String, Any?>): MuseumArtwork? {
    val id = json.text("id")?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: return null
    val identity = json.children("identified_by").mapNotNull { it.asObject() }
    val names = identity.filter { it.text("type") == "Name" }
    val englishNames = names.filter { LA_EN in it.languageIds() }.mapNotNull { it.text("content") }
    val allNames = names.mapNotNull { it.text("content") }
    // A record lists a short title plus longer descriptive variants; the
    // shortest English name is the one the museum's own site shows.
    val title = englishNames.minByOrNull { it.length }
        ?: allNames.minByOrNull { it.length }
        ?: return null

    val objectNumber = identity.firstOrNull {
        it.text("type") == "Identifier" && "300312355" in it.classifiedIds()
    }?.text("content")

    val digital = json.children("subject_of").mapNotNull { it.asObject() }
        .flatMap { link -> link.children("digitally_carried_by").mapNotNull { it.asObject() } }
    val imageObject = digital.firstOrNull { candidate ->
        candidate.children("access_point").any { point ->
            point.asObject()?.text("id")?.let(::isImageUrl) == true
        }
    } ?: return null
    val accessPoints = digital.flatMap { candidate ->
        candidate.children("access_point").mapNotNull { it.asObject()?.text("id") }
    }
    val image = imageObject.children("access_point")
        .mapNotNull { it.asObject()?.text("id") }
        .firstOrNull(::isImageUrl) ?: return null
    val pageUrl = accessPoints.firstOrNull { it.contains("rijksmuseum.nl") }

    val rightsObject = imageObject.children("referred_to_by")
        .mapNotNull { it.asObject() }
        .firstOrNull { it.text("content") != null || it.text("_label") != null }
    val rights = rijksRights(rightsObject?.text("_label"), rightsObject?.text("content"))

    val production = json.child("produced_by")
    val artist = production?.children("part").orEmpty()
        .mapNotNull { it.asObject() }
        .flatMap { part -> part.children("carried_out_by").mapNotNull { it.asObject() } }
        .mapNotNull { it.linkedArtName() }
        .firstOrNull { it.isNotBlank() }
        ?: UNKNOWN_ARTIST

    val timespan = production?.children("timespan")?.firstOrNull()?.asObject()
        ?: production?.children("part").orEmpty()
            .mapNotNull { it.asObject() }
            .flatMap { part -> part.children("timespan").mapNotNull { t -> t.asObject() } }
            .firstOrNull()
    val date = timespan?.children("identified_by")
        ?.mapNotNull { it.asObject() }
        ?.firstOrNull()
        ?.text("content")
        .orEmpty()
    val year = timespan?.text("begin_of_the_begin")?.take(4)?.toIntOrNull()

    val referred = json.children("referred_to_by").mapNotNull { it.asObject() }
    val medium = referred.firstOrNull {
        "300435429" in it.classifiedIds() && LA_EN in it.languageIds()
    }?.text("content")
        ?: json.children("made_of").mapNotNull { it.asObject() }
            .mapNotNull { it.linkedArtName() }
            .joinToString(", ")
    val dimensions = referred.firstOrNull {
        "300435430" in it.classifiedIds() && LA_EN in it.languageIds()
    }?.text("content")
    val classification = json.children("classified_as").mapNotNull { it.asObject() }
        .mapNotNull { it.linkedArtName() }
        .firstOrNull()

    return MuseumArtwork(
        key = "${MuseumSourceId.RIJKS.key}:$id",
        sourceId = id,
        source = MuseumSourceId.RIJKS,
        title = title,
        artist = artist,
        date = date,
        medium = medium.orEmpty(),
        dimensions = dimensions.orEmpty(),
        department = "Rijksmuseum",
        thumbUrl = image.replace("/full/max/", "/full/600,/"),
        imageUrl = image,
        sourceUrl = pageUrl ?: "https://www.rijksmuseum.nl/nl/collectie",
        rights = rights.first,
        license = rights.second,
        attribution = "Rijksmuseum" + objectNumber?.let { ", $it" }.orEmpty(),
        year = year,
        classification = classification
    ).sanitized()
}

/** English/Dutch `language` ids of a Linked Art node. */
private fun Map<String, Any?>.languageIds(): List<String> =
    children("language").mapNotNull { it.asObject()?.text("id")?.substringAfterLast('/') }

/** `classified_as` term ids (the last path segment). */
private fun Map<String, Any?>.classifiedIds(): List<String> =
    children("classified_as").mapNotNull { it.asObject()?.text("id")?.substringAfterLast('/') }

/** First English `notation`, else the first notation, of a vocab term. */
private fun Map<String, Any?>.linkedArtName(): String? {
    val notation = children("notation").mapNotNull { it.asObject() }
    val preferred = notation.firstOrNull { it.text("@language") == "en" } ?: notation.firstOrNull()
    return preferred?.text("@value")
}

private fun isImageUrl(url: String): Boolean {
    val path = url.substringBefore('?').lowercase()
    return path.endsWith(".jpg") || path.endsWith(".jpeg") || path.endsWith(".png") ||
        path.endsWith(".tif") || path.endsWith(".tiff")
}

/** Rijksmuseum rights: Public Domain Mark / CC0 are open, CC BY is not. */
private fun rijksRights(label: String?, url: String?): Pair<RightsStatus, String> {
    val text = listOfNotNull(url, label).joinToString(" ").lowercase()
    return when {
        text.contains("publicdomain/zero") || label?.contains("cc0", true) == true ->
            RightsStatus.CC0 to "Rijksmuseum — CC0"
        text.contains("publicdomain/mark") || label?.contains("public domain", true) == true ->
            RightsStatus.OPEN_ACCESS to "Rijksmuseum — Public Domain Mark"
        text.contains("/by/") || label?.contains("cc by", true) == true ->
            RightsStatus.RESTRICTED to "Rijksmuseum — CC BY (atıf gerekir)"
        else -> RightsStatus.UNKNOWN to "Rijksmuseum — lisans bilgisi kayıtta yok"
    }
}

// --- Smithsonian Open Access (api.si.edu) ----------------------------------

/**
 * Smithsonian row from `/openaccess/api/v1.0/search` (and `/content/{id}`).
 *
 * The museum publishes only some media as CC0; the per-media `usage.access`
 * value decides the rights label, never the row title or unit. A row without an
 * image is rejected so the catalog never shows an empty card.
 */
fun smithsonianArtwork(row: Map<String, Any?>): MuseumArtwork? {
    val rowId = row.text("id") ?: return null
    val title = row.text("title") ?: return null
    val content = row.child("content")
    val repeating = content?.child("descriptiveNonRepeating")
    val media = repeating?.child("online_media")
        ?.children("media")
        ?.mapNotNull { it.asObject() }
        ?.firstOrNull { it.text("type") == "Images" && it.text("content") != null }
        ?: return null

    val image = absoluteUrl(media.text("content")) ?: return null
    val thumb = absoluteUrl(media.text("thumbnail")) ?: image
    val access = media.child("usage")?.text("access")

    val freetext = content?.child("freetext")
    val indexed = content?.child("indexedStructured")
    val objectRights = freetext.freeText("objectRights")
    val cc0 = access?.equals("CC0", ignoreCase = true) == true ||
        objectRights?.contains("CC0", ignoreCase = true) == true

    return MuseumArtwork(
        key = "${MuseumSourceId.SMITHSONIAN.key}:$rowId",
        sourceId = rowId,
        source = MuseumSourceId.SMITHSONIAN,
        title = title,
        artist = freetext.freeText("name", "Artist")
            ?: freetext.freeText("name", "Created by")
            ?: freetext.freeText("name", "Maker")
            ?: UNKNOWN_ARTIST,
        date = freetext.freeText("date").orEmpty(),
        medium = freetext.freeText("physicalDescription", "Medium").orEmpty(),
        dimensions = freetext.freeText("physicalDescription", "Dimensions").orEmpty(),
        department = repeating?.text("data_source") ?: row.text("unitCode") ?: "Smithsonian",
        thumbUrl = thumb,
        imageUrl = image,
        sourceUrl = absoluteUrl(repeating?.text("record_link"))
            ?: absoluteUrl(repeating?.text("guid"))
            ?: "https://collections.si.edu/search/",
        rights = if (cc0) RightsStatus.CC0 else RightsStatus.RESTRICTED,
        license = if (cc0) {
            "Smithsonian Open Access — CC0"
        } else {
            "Smithsonian — CC0 olarak işaretlenmedi"
        },
        attribution = freetext.freeText("creditLine")
            ?: "Smithsonian Institution",
        year = ArtClassifier.firstYear(freetext.freeText("date")),
        culture = indexed?.textList("culture")?.firstOrNull(),
        classification = indexed?.textList("object_type")?.firstOrNull()
    ).sanitized()
}

/** First `content` under `key`, preferring the entry whose label matches. */
private fun Map<String, Any?>?.freeText(key: String, label: String? = null): String? {
    val entries = this?.children(key)?.mapNotNull { it.asObject() } ?: return null
    val preferred = label?.let { wanted ->
        entries.firstOrNull { it.text("label")?.contains(wanted, ignoreCase = true) == true }
    }
    return (preferred ?: entries.firstOrNull())?.text("content")
}

/** Smithsonian/Europeana often return scheme-less hosts (`ids.si.edu/...`). */
private fun absoluteUrl(value: String?): String? {
    val raw = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return when {
        raw.startsWith("https://") || raw.startsWith("http://") -> raw
        raw.startsWith("//") -> "https:$raw"
        else -> "https://$raw"
    }
}

// --- Library of Congress (loc.gov JSON API) --------------------------------

/**
 * Library of Congress photo/print result (`/photos/?fo=json`).
 *
 * `image_url` is an array of renditions ordered smallest to largest; the last
 * JPEG is the largest publicly available file. Entries are scheme-less and can
 * carry a `#h=&w=` fragment, both of which are normalised here. Rights vary per
 * record, so a record is only marked open when its own `rights` text says so.
 */
fun locArtwork(record: Map<String, Any?>): MuseumArtwork? {
    val id = record.text("id")?.trimEnd('/') ?: return null
    val title = record.text("title") ?: return null
    val images = record.textList("image_url").mapNotNull(::locImageUrl)
        .filter { isLoCImage(it) }
    if (images.isEmpty()) return null
    val image = images.last()
    val thumb = images.firstOrNull { it.contains("_150px") }
        ?: images.firstOrNull { it.contains("_320px") }
        ?: images.first()

    val rightsText = (record.textList("rights") + record.child("item")?.textList("rights").orEmpty())
        .joinToString(" ")
    val rights = when {
        rightsText.contains("no known restrictions", ignoreCase = true) ->
            RightsStatus.OPEN_ACCESS
        rightsText.contains("public domain", ignoreCase = true) -> RightsStatus.OPEN_ACCESS
        else -> RightsStatus.UNKNOWN
    }
    val sourceId = id.substringAfterLast('/').ifBlank { id }

    return MuseumArtwork(
        key = "${MuseumSourceId.LOC.key}:$sourceId",
        sourceId = sourceId,
        source = MuseumSourceId.LOC,
        title = title,
        artist = record.textList("contributor").firstOrNull() ?: UNKNOWN_ARTIST,
        date = record.text("date") ?: record.textList("dates").firstOrNull().orEmpty(),
        medium = record.textList("original_format").firstOrNull().orEmpty(),
        dimensions = "",
        department = "Library of Congress",
        thumbUrl = thumb,
        imageUrl = image,
        sourceUrl = "https://www.$id/",
        rights = rights,
        license = when (rights) {
            RightsStatus.OPEN_ACCESS -> "Library of Congress — hak kısıtlaması bildirilmemiş"
            else -> "Library of Congress — hak durumu kayıtta net değil"
        },
        attribution = "Library of Congress" +
            record.textList("partof").firstOrNull()?.let { ", $it" }.orEmpty(),
        year = ArtClassifier.firstYear(record.text("date")),
        classification = record.textList("original_format").firstOrNull()
    ).sanitized()
}

private fun locImageUrl(value: String): String? {
    val raw = value.substringBefore('#').trim().takeIf { it.isNotEmpty() } ?: return null
    return when {
        raw.startsWith("http://") || raw.startsWith("https://") -> raw
        raw.startsWith("//") -> "https:$raw"
        else -> "https://$raw"
    }
}

private fun isLoCImage(url: String): Boolean {
    val path = url.substringBefore('?').lowercase()
    return path.endsWith(".jpg") || path.endsWith(".jpeg") || path.endsWith(".png")
}

// --- Europeana (api.europeana.eu record v2) --------------------------------

/**
 * Europeana item from `/record/v2/search.json`.
 *
 * Every item carries its own rights statement (`rights[0]`), and only CC0 /
 * public-domain-mark records count as free to reuse; CC BY stays attributed and
 * restricted in this catalog even though Europeana returns it under
 * `reusability=open`.
 */
fun europeanaArtwork(item: Map<String, Any?>): MuseumArtwork? {
    val id = item.text("id") ?: return null
    val title = item.textList("title").firstOrNull()?.takeIf { it.isNotBlank() }
        ?: item.text("id")?.substringAfterLast('/')
        ?: return null
    val image = absoluteUrl(item.textList("edmIsShownBy").firstOrNull())
        ?: absoluteUrl(item.textList("edmPreview").firstOrNull())
        ?: return null
    val rightsUrl = item.textList("rights").firstOrNull()
    val rightsText = rightsUrl?.lowercase().orEmpty()
    val rights = when {
        rightsText.contains("publicdomain/zero") || rightsText.contains("cc0") -> RightsStatus.CC0
        rightsText.contains("publicdomain/mark") ||
            rightsText.contains("public domain") -> RightsStatus.OPEN_ACCESS
        rightsText.isBlank() -> RightsStatus.UNKNOWN
        else -> RightsStatus.RESTRICTED
    }
    val provider = item.textList("dataProvider").firstOrNull()
        ?: item.textList("provider").firstOrNull()

    return MuseumArtwork(
        key = "${MuseumSourceId.EUROPEANA.key}:$id",
        sourceId = id,
        source = MuseumSourceId.EUROPEANA,
        title = title,
        artist = item.textList("dcCreator").firstOrNull() ?: UNKNOWN_ARTIST,
        date = item.textList("year").firstOrNull().orEmpty(),
        medium = item.textList("dcFormat").firstOrNull().orEmpty(),
        dimensions = "",
        department = listOfNotNull("Europeana", provider).joinToString(" · "),
        thumbUrl = absoluteUrl(item.textList("edmPreview").firstOrNull()) ?: image,
        imageUrl = image,
        sourceUrl = "https://www.europeana.eu/item$id",
        rights = rights,
        license = rightsUrl?.let { "Europeana — $it" }
            ?: "Europeana — lisans bilgisi kayıtta yok",
        attribution = provider ?: "Europeana",
        year = ArtClassifier.firstYear(item.textList("year").firstOrNull()),
        classification = item.textList("type").firstOrNull()
    ).sanitized()
}

// --- Harvard Art Museums (api.harvardartmuseums.org) -----------------------

/**
 * Harvard object record. `imagepermissionlevel == 0` is the museum's own
 * open-access flag; any other level is shown as restricted. The image service
 * takes a `width` query, so a card thumbnail is requested instead of the master.
 */
fun harvardArtwork(record: Map<String, Any?>): MuseumArtwork? {
    // objectid arrives as a JSON number; idString keeps it integral (299853,
    // not 299853.0) so the record key and detail lookup stay stable.
    val id = record.idString("objectid") ?: record.idString("id") ?: return null
    val title = record.text("title") ?: return null
    val base = record.text("primaryimageurl")?.substringBefore('?') ?: return null
    val open = record.int("imagepermissionlevel") == 0
    val artist = record.children("people")
        .mapNotNull { it.asObject()?.text("name") }
        .firstOrNull { it.isNotBlank() }
        ?: UNKNOWN_ARTIST

    return MuseumArtwork(
        key = "${MuseumSourceId.HARVARD.key}:$id",
        sourceId = id,
        source = MuseumSourceId.HARVARD,
        title = title,
        artist = artist,
        date = record.text("dated").orEmpty(),
        medium = record.text("medium").orEmpty(),
        dimensions = record.text("dimensions").orEmpty(),
        department = record.text("division").orEmpty(),
        thumbUrl = "$base?width=400",
        imageUrl = "$base?width=2400",
        sourceUrl = record.text("url")
            ?: "https://www.harvardartmuseums.org/collections/object/$id",
        rights = if (open) RightsStatus.OPEN_ACCESS else RightsStatus.RESTRICTED,
        license = if (open) {
            "Harvard Art Museums — açık erişim (kamu malı)"
        } else {
            "Telif korumalı — Harvard kaydı açık erişim olarak işaretlenmedi"
        },
        attribution = record.text("creditline") ?: "Harvard Art Museums",
        year = record.int("yearbegin") ?: ArtClassifier.firstYear(record.text("dated")),
        culture = record.text("culture"),
        classification = record.text("classification")
    ).sanitized()
}
