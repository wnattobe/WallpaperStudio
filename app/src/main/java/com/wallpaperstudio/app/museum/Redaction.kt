package com.wallpaperstudio.app.museum

/**
 * Redacts credential-bearing query parameters before any string reaches a log.
 *
 * Museum APIs take their key in the URL (`api_key=`, `wskey=`, `apikey=`), so an
 * unredacted exception message or log line would print a live secret. Every log
 * in the museum layer and every exception message goes through this first.
 */
object Redaction {

    private val secretParameters = listOf("api_key", "apikey", "api-key", "wskey", "key", "token", "access_token")
    private val pattern = Regex(
        "(?i)(${secretParameters.joinToString("|"){ Regex.escape(it) }})=[^&\\s#]+"
    )

    fun of(text: String): String = pattern.replace(text) { match ->
        "${match.groupValues[1]}=***"
    }

    /** Drops the query string entirely; used for URLs where even names are noise. */
    fun url(url: String): String = of(url.substringBefore('?'))
}
