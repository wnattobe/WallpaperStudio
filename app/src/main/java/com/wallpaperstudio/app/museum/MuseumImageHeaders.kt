package com.wallpaperstudio.app.museum

/**
 * Image request headers per museum/image host.
 *
 * All four museum image services sit behind bot protection:
 *  - the Art Institute's IIIF service (`www.artic.edu/iiif/2/...`) is behind
 *    Cloudflare, which answers a bare `User-Agent: Coil/...` or `curl` request
 *    with HTTP 403 and an HTML "Just a moment..." challenge page;
 *  - the Met's image CDN answers non-browser agents with an Incapsula challenge.
 *
 * A full browser header set (browser UA, image Accept, Accept-Language,
 * Sec-Fetch-* and the owning site's Referer) is what makes those hosts serve the
 * image: verified `200 image/jpeg` on the IIIF endpoint that previously returned
 * `403 text/html`. Coil, the in-app preview and the downloader all use
 * [browserHeaders] so a request can never differ from a working one.
 */
object MuseumImageHeaders {

    /** A real Chrome-on-Android UA; image CDNs treat anything else as a bot. */
    const val BROWSER_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; SM-S901E) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/131.0.0.0 Mobile Safari/537.36"

    fun refererFor(url: String?): String = when {
        url == null -> "https://www.metmuseum.org/"
        url.contains("artic.edu") -> "https://www.artic.edu/"
        url.contains("clevelandart.org") -> "https://www.clevelandart.org/"
        url.contains("nga.gov") -> "https://www.nga.gov/"
        url.contains("metmuseum.org") -> "https://www.metmuseum.org/"
        url.contains("wikimedia.org") || url.contains("wikipedia.org") ->
            "https://commons.wikimedia.org/"
        url.contains("openverse.org") -> "https://openverse.org/"
        url.contains("micr.io") || url.contains("rijksmuseum.nl") ->
            "https://www.rijksmuseum.nl/"
        url.contains("si.edu") -> "https://www.si.edu/"
        url.contains("loc.gov") -> "https://www.loc.gov/"
        url.contains("nasa.gov") -> "https://images.nasa.gov/"
        url.contains("europeana.eu") -> "https://www.europeana.eu/"
        url.contains("harvard.edu") || url.contains("harvardartmuseums.org") ->
            "https://www.harvardartmuseums.org/"
        else -> "https://www.metmuseum.org/"
    }

    /**
     * Headers for an image request. `Sec-Fetch-*` cannot be derived by the
     * client, but the browser sends them on every subresource request, and their
     * absence is one of the signals Cloudflare scores.
     */
    fun browserHeaders(url: String?): Map<String, String> = mapOf(
        "User-Agent" to BROWSER_USER_AGENT,
        "Accept" to "image/avif,image/webp,image/apng,image/svg+xml,image/*,*/*;q=0.8",
        "Accept-Language" to "en-US,en;q=0.9",
        "Referer" to refererFor(url),
        "Sec-Fetch-Dest" to "image",
        "Sec-Fetch-Mode" to "no-cors",
        "Sec-Fetch-Site" to "same-site"
    )
}
