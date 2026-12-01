package com.wallpaperstudio.app.museum

import com.wallpaperstudio.app.domain.model.MuseumArtwork

/**
 * Museum APIs frequently return formatted HTML in metadata fields (the V&A
 * `titles[].title` and `_primaryMaker.name` fields are common offenders). Compose
 * renders those strings literally, so a card could show
 * `<div class="fn"><div style="font-...` instead of the artist name.
 *
 * This helper strips markup, decodes entities and collapses whitespace. It is
 * applied to every user-visible metadata field at mapping time, so the gallery,
 * detail, favorites, search and auto-change all see clean text.
 */
fun String.cleanMuseumText(): String {
    if (isBlank()) return ""
    var value = this
    repeat(2) {
        value = value.replace(Regex("(?is)<(script|style)\\b[^>]*>.*?</\\1>"), " ")
        value = value.replace(Regex("(?s)<[^>]*>"), " ")
        value = decodeEntities(value)
    }
    return value
        .replace('\u00A0', ' ')
        .replace('\u200B', ' ')
        .replace(Regex("\\s+"), " ")
        .trim()
}

private fun decodeEntities(value: String): String =
    Regex("&(#x[0-9a-fA-F]+|#\\d+|[A-Za-z][A-Za-z0-9]*);").replace(value) { match ->
        val token = match.groupValues[1]
        when {
            token.startsWith("#x") || token.startsWith("#X") ->
                token.substring(2).toIntOrNull(16)?.toChar()?.toString() ?: match.value
            token.startsWith("#") ->
                token.substring(1).toIntOrNull()?.toChar()?.toString() ?: match.value
            else -> NAMED_ENTITIES[token.lowercase()] ?: match.value
        }
    }

private val NAMED_ENTITIES = mapOf(
    "amp" to "&",
    "lt" to "<",
    "gt" to ">",
    "quot" to "\"",
    "apos" to "'",
    "nbsp" to " ",
    "ndash" to "–",
    "mdash" to "—",
    "hellip" to "…",
    "lsquo" to "‘",
    "rsquo" to "’",
    "ldquo" to "“",
    "rdquo" to "”"
)

/**
 * Some APIs return "Name (Nationality, 1824–1879)" in the artist field. The
 * parenthetical is catalog metadata, not part of the name, and used to push real
 * names out of the narrow gallery cards.
 */
fun String.cleanArtistName(): String {
    val clean = cleanMuseumText()
    val withoutLifespan = clean.replace(
        Regex("\\s*\\([^)]*\\b(1[0-9]{3}|20[0-9]{2})\\b[^)]*\\)\\s*$"),
        " "
    ).cleanMuseumText()
    return withoutLifespan.ifBlank { clean }
}

/** Apply [cleanMuseumText] to every visible text field of a mapped artwork. */
fun MuseumArtwork.sanitized(): MuseumArtwork = copy(
    title = title.cleanMuseumText(),
    artist = artist.cleanArtistName(),
    date = date.cleanMuseumText(),
    medium = medium.cleanMuseumText(),
    dimensions = dimensions.cleanMuseumText(),
    department = department.cleanMuseumText(),
    license = license.cleanMuseumText(),
    attribution = attribution.cleanMuseumText(),
    culture = culture?.cleanMuseumText(),
    classification = classification?.cleanMuseumText()
)
