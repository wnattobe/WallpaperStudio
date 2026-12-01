package com.wallpaperstudio.app.museum

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URLEncoder

/**
 * Last-resort image resolution when a museum's own image URL cannot be served.
 *
 * The Art Institute's IIIF service is behind Cloudflare: for a subset of its
 * records (and for every client Cloudflare decides to challenge) it answers
 * `403 text/html` instead of an image, which is exactly why a few AIC cards were
 * empty while others loaded. The request headers in [MuseumImageHeaders] fix the
 * common case; when the primary URL still fails this resolver looks the work up
 * again on Wikimedia Commons and then Openverse.
 *
 * Matching is strict on purpose — a similar title is not enough. A candidate is
 * only accepted when (a) its title contains (almost) every word of the requested
 * artwork title and (b) the artist's name appears in the candidate's title or
 * metadata. That prevents showing an unrelated painting of the same subject.
 */
object ArtworkImageResolver {

    private val cache = object : LinkedHashMap<String, String>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean =
            size > 200
    }

    private val http: HttpFetcher by lazy {
        CachingFetcher(UrlFetcher(userAgent = MuseumImageHeaders.BROWSER_USER_AGENT), maxEntries = 120)
    }

    private val apiHeaders = mapOf(
        "User-Agent" to "WallpaperStudio/1.0 (personal Android wallpaper app; artwork image fallback)",
        "Accept" to "application/json"
    )

    /** Cached result for a previously resolved artwork, if any. */
    fun cached(title: String, artist: String?): String? {
        val key = cacheKey(title, artist)
        return synchronized(cache) { cache[key] }
    }

    /**
     * Finds a usable image URL for [title] by [artist].
     *
     * @param wantLarge true when a full-size download is requested, false for
     *   thumbnails. Only affects the width hint, never correctness.
     */
    suspend fun resolve(
        title: String,
        artist: String?,
        wantLarge: Boolean = false
    ): String? {
        if (title.isBlank()) return null
        val key = cacheKey(title, artist)
        synchronized(cache) { cache[key] }?.let { return it }
        val found = withContext(Dispatchers.IO) {
            fromCommons(title, artist, wantLarge) ?: fromOpenverse(title, artist, wantLarge)
        }
        if (found != null) synchronized(cache) { cache[key] = found }
        return found
    }

    private fun cacheKey(title: String, artist: String?): String =
        (title + "|" + artist.orEmpty() + "|" + normalise(title).joinToString(" ")).lowercase()

    // --- Wikimedia Commons ---------------------------------------------------

    private suspend fun fromCommons(title: String, artist: String?, large: Boolean): String? =
        runCatching {
            val term = listOfNotNull(title, artist?.takeIf { it.isNotBlank() }).joinToString(" ")
            val width = if (large) 1600 else 800
            val url = "https://commons.wikimedia.org/w/api.php?action=query&format=json" +
                "&generator=search&gsrsearch=${encode(term)}&gsrnamespace=6&gsrlimit=12" +
                "&prop=imageinfo&iiprop=url%7Cextmetadata&iiurlwidth=$width"
            val root = MiniJson.parseObject(http.getText(url, apiHeaders))
                ?: return@runCatching null
            val pages = root.child("query")?.child("pages") ?: return@runCatching null

            val candidates = pages.values.mapNotNull { it.asObject() }.mapNotNull { page ->
                val info = page.children("imageinfo").firstOrNull()?.asObject()
                    ?: return@mapNotNull null
                val pageTitle = page.text("title")?.removePrefix("File:") ?: return@mapNotNull null
                val meta = info.child("extmetadata")
                val artistText = meta?.child("Artist")?.text("value")?.stripHtml()
                val licence = meta?.child("LicenseShortName")?.text("value")
                val thumb = info.text("thumburl")
                val full = info.text("url")
                val chosen = if (large) full ?: thumb else thumb ?: full
                if (chosen.isNullOrBlank()) return@mapNotNull null
                Candidate(pageTitle, artistText, licence, chosen)
            }

            val best = candidates.firstOrNull { candidate ->
                titleMatches(title, candidate.title) &&
                    artistMatches(artist, candidate.title + " " + candidate.artist.orEmpty())
            } ?: return@runCatching null
            best.url
        }.getOrNull()

    // --- Openverse -----------------------------------------------------------

    private suspend fun fromOpenverse(title: String, artist: String?, large: Boolean): String? =
        runCatching {
            val term = listOfNotNull(title, artist?.takeIf { it.isNotBlank() }).joinToString(" ")
            val url = "https://api.openverse.org/v1/images/?q=${encode(term)}&page_size=12"
            val root = MiniJson.parseObject(http.getText(url, apiHeaders))
                ?: return@runCatching null
            val candidates = root.children("results").mapNotNull { it.asObject() }.mapNotNull { item ->
                val itemTitle = item.text("title") ?: return@mapNotNull null
                val creator = item.text("creator")
                val licence = item.text("license")
                val full = item.text("url")
                val thumb = item.text("thumbnail")
                val chosen = if (large) full ?: thumb else thumb ?: full
                if (chosen.isNullOrBlank()) return@mapNotNull null
                Candidate(itemTitle, creator, licence, chosen)
            }
            candidates.firstOrNull { candidate ->
                titleMatches(title, candidate.title) &&
                    artistMatches(artist, candidate.title + " " + candidate.artist.orEmpty())
            }?.url
        }.getOrNull()

    // --- Matching ------------------------------------------------------------

    private data class Candidate(
        val title: String,
        val artist: String?,
        val licence: String?,
        val url: String
    )

    private val stopWords = setOf("the", "and", "with", "from", "of", "a", "an", "in", "on")

    private fun normalise(value: String): List<String> =
        value.lowercase()
            .replace(Regex("[^a-z0-9ğüşıöç ]+"), " ")
            .split(Regex("\\s+"))
            .map { it.trim() }
            .filter { it.length > 2 && it !in stopWords }

    /**
     * At least 80% of the requested title's significant words must appear in the
     * candidate's title. `The Bedroom` therefore matches
     * `Vincent van Gogh - The Bedroom` but not `A Bedroom in Arles` alone.
     */
    internal fun titleMatches(title: String, candidateTitle: String): Boolean {
        val wanted = normalise(title)
        if (wanted.isEmpty()) return false
        val have = normalise(candidateTitle)
        if (have.isEmpty()) return false

        // Short titles carry too little signal for a bag-of-words test: "The
        // Bedroom" would match "Bedroom in Arles". Those must appear as a
        // contiguous phrase instead.
        if (wanted.size <= 2) {
            val phrase = phraseOf(title)
            return phrase.isNotEmpty() && phraseOf(candidateTitle).contains(phrase)
        }

        val hits = wanted.count { word -> have.any { it == word } }
        return hits.toFloat() / wanted.size >= 0.8f
    }

    /** Lowercased, punctuation-free, whitespace-collapsed form (stopwords kept). */
    private fun phraseOf(value: String): String = value.lowercase()
        .replace(Regex("[^a-z0-9ğüşıöç ]+"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    /** When the artist is known, their name must appear in the candidate text. */
    internal fun artistMatches(artist: String?, candidateText: String): Boolean {
        val name = artist?.takeIf {
            it.isNotBlank() && it != UNKNOWN_ARTIST &&
                !it.equals("unknown", ignoreCase = true) && !it.equals("anonymous", ignoreCase = true)
        } ?: return true
        val tokens = normalise(name)
        if (tokens.isEmpty()) return true
        val haystack = normalise(candidateText)
        return tokens.any { token -> haystack.contains(token) }
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun String.stripHtml(): String = replace(Regex("<[^>]+>"), " ")
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&nbsp;", " ")
        .replace(Regex("\\s+"), " ")
        .trim()
}
