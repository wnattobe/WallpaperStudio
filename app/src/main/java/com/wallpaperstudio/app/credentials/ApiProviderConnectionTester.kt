package com.wallpaperstudio.app.credentials

import com.wallpaperstudio.app.domain.model.MuseumSourceId
import com.wallpaperstudio.app.museum.HttpFetcher
import com.wallpaperstudio.app.museum.MiniJson
import com.wallpaperstudio.app.museum.MuseumHttpException
import com.wallpaperstudio.app.museum.asObject
import com.wallpaperstudio.app.museum.child
import com.wallpaperstudio.app.museum.children
import com.wallpaperstudio.app.museum.europeanaArtwork
import com.wallpaperstudio.app.museum.flickrArtwork
import com.wallpaperstudio.app.museum.harvardArtwork
import com.wallpaperstudio.app.museum.npsArtwork
import com.wallpaperstudio.app.museum.smithsonianArtwork
import com.wallpaperstudio.app.museum.sources.ArtworkSource
import com.wallpaperstudio.app.museum.raw
import com.wallpaperstudio.app.museum.text
import kotlinx.coroutines.CancellationException
import java.io.IOException
import java.net.URLEncoder

/**
 * Performs a small, real request against the provider's official API and
 * classifies the outcome.
 *
 * A HTTP 200 is not enough: each keyed probe parses the documented response and
 * requires records whose images resolve, and a body-level authentication error
 * (some APIs answer 200 with an error document) is reported as an invalid key.
 * The key is only ever placed in the request; it is never put in a result
 * message, so it cannot reach logs or the UI.
 */
class ApiProviderConnectionTester(
    private val http: HttpFetcher,
    private val sourceFor: (MuseumSourceId) -> ArtworkSource?
) {

    suspend fun test(provider: ApiProviderId, apiKey: String?): ApiTestResult {
        if (provider.requiresKey && apiKey.isNullOrBlank()) {
            return ApiTestResult(
                ok = false,
                kind = ApiErrorKind.INVALID_KEY,
                message = "Kayıtlı API anahtarı yok. Önce bir anahtar kaydet."
            )
        }
        return try {
            when (provider) {
                ApiProviderId.SMITHSONIAN -> probeSmithsonian(apiKey!!)
                ApiProviderId.EUROPEANA -> probeEuropeana(apiKey!!)
                ApiProviderId.HARVARD -> probeHarvard(apiKey!!)
                ApiProviderId.NPS -> probeNps(apiKey!!)
                ApiProviderId.FLICKR -> probeFlickr(apiKey!!)
                else -> probeKeyless(provider)
            }
        } catch (e: MuseumHttpException) {
            httpFailure(e.status)
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            ApiTestResult(
                ok = false,
                kind = ApiErrorKind.NETWORK,
                message = "Ağa ulaşılamadı. Bağlantını ve sağlayıcının erişilebilirliğini kontrol et."
            )
        } catch (e: RuntimeException) {
            invalidResponse("${provider.label} yanıtı okunamadı.")
        }
    }

    // --- keyed probes ------------------------------------------------------

    private suspend fun probeSmithsonian(apiKey: String): ApiTestResult {
        // A lone field filter (`online_media_type:Images`) is ignored by the API;
        // it must be combined with a term, exactly like SmithsonianSource does.
        val url = "$SI_BASE/search?api_key=${encode(apiKey)}" +
            "&q=${encode("art AND online_media_type:Images")}&rows=$PROBE_ROWS"
        val root = MiniJson.parseObject(http.getText(url, jsonHeaders(SI_AGENT)))
            ?: return invalidResponse("Smithsonian yanıtı JSON değil.")
        val response = root.child("response")
            ?: return ApiTestResult(
                ok = false,
                kind = ApiErrorKind.INVALID_KEY,
                message = "Smithsonian anahtarı reddedildi: " +
                    (root.text("message") ?: "yanıt beklenen biçimde değil.")
            )
        val usable = response.children("rows")
            .mapNotNull { it.asObject()?.let(::smithsonianArtwork) }
            .count { it.hasImage }
        return success("Smithsonian", usable)
    }

    private suspend fun probeEuropeana(apiKey: String): ApiTestResult {
        val url = "$EU_BASE/record/v2/search.json?wskey=${encode(apiKey)}" +
            "&query=painting&rows=$PROBE_ROWS&profile=rich&reusability=open&media=true&qf=TYPE%3AIMAGE"
        val root = MiniJson.parseObject(http.getText(url, jsonHeaders(EU_AGENT)))
            ?: return invalidResponse("Europeana yanıtı JSON değil.")
        // `items` is an array, so it must be read raw: child() only returns objects.
        if (root.raw("items") == null) {
            return ApiTestResult(
                ok = false,
                kind = ApiErrorKind.INVALID_KEY,
                message = "Europeana anahtarı reddedildi: " +
                    (root.text("error") ?: "yanıt beklenen biçimde değil.")
            )
        }
        val usable = root.children("items")
            .mapNotNull { it.asObject()?.let(::europeanaArtwork) }
            .count { it.hasImage }
        return success("Europeana", usable)
    }

    private suspend fun probeHarvard(apiKey: String): ApiTestResult {
        val url = "$HU_BASE/object?apikey=${encode(apiKey)}&size=$PROBE_ROWS&hasimage=1" +
            "&fields=id,objectid,title,imagepermissionlevel,primaryimageurl,people"
        val root = MiniJson.parseObject(http.getText(url, jsonHeaders(HU_AGENT)))
            ?: return invalidResponse("Harvard yanıtı JSON değil.")
        root.text("error")?.let { error ->
            return ApiTestResult(
                ok = false,
                kind = ApiErrorKind.INVALID_KEY,
                message = "Harvard anahtarı reddedildi: $error"
            )
        }
        val usable = root.children("records")
            .mapNotNull { it.asObject()?.let(::harvardArtwork) }
            .count { it.hasImage }
        return success("Harvard Art Museums", usable)
    }

    private suspend fun probeNps(apiKey: String): ApiTestResult {
        val url = "$NPS_BASE/parks?api_key=${encode(apiKey)}&limit=$PROBE_ROWS" +
            "&fields=id,fullName,images,url,designation,credit"
        val root = MiniJson.parseObject(http.getText(url, jsonHeaders(NPS_AGENT)))
            ?: return invalidResponse("NPS yanıtı JSON değil.")
        root.text("error")?.let { return ApiTestResult(false, ApiErrorKind.INVALID_KEY, "NPS: $it") }
        val usable = root.children("data")
            .mapNotNull { it.asObject()?.let(::npsArtwork) }
            .count { it.hasImage }
        return success("National Park Service", usable)
    }

    private suspend fun probeFlickr(apiKey: String): ApiTestResult {
        val url = "$FLICKR_BASE/rest/?method=flickr.photos.search&api_key=${encode(apiKey)}" +
            "&text=nature&license=1,2,4,5,7,8,9,10&safe_search=1" +
            "&extras=url_l,url_c,url_z,url_m,owner_name,license&format=json&nojsoncallback=1" +
            "&per_page=$PROBE_ROWS"
        val root = MiniJson.parseObject(http.getText(url, jsonHeaders(FLICKR_AGENT)))
            ?: return invalidResponse("Flickr yanıtı JSON değil.")
        if (root.text("stat") != "ok") {
            return ApiTestResult(
                false,
                ApiErrorKind.INVALID_KEY,
                "Flickr anahtarı reddedildi: " +
                    (root.child("message")?.text("content") ?: "yanıt beklenen biçimde değil.")
            )
        }
        val usable = root.child("photos")?.children("photo")
            .orEmpty().mapNotNull { it.asObject()?.let(::flickrArtwork) }
            .count { it.hasImage }
        return success("Flickr Creative Commons", usable)
    }

    // --- keyless probe -----------------------------------------------------

    private suspend fun probeKeyless(provider: ApiProviderId): ApiTestResult {
        val source = sourceFor(provider.museumSource)
            ?: return ApiTestResult(
                ok = false,
                kind = ApiErrorKind.SERVER_ERROR,
                message = "${provider.label} şu anda etkin değil."
            )
        val page = source.search("", page = 0, pageSize = PROBE_ROWS)
        val usable = page.artworks.count { it.hasImage }
        val where = if (source.remote) "canlı API" else "doğrulanmış yerel katalog"
        return success("${provider.label} · $where", usable)
    }

    // --- helpers -----------------------------------------------------------

    private fun success(what: String, records: Int): ApiTestResult =
        if (records <= 0) {
            invalidResponse("$what yanıt verdi ancak görselli kayıt dönmedi.")
        } else {
            ApiTestResult(
                ok = true,
                message = "Bağlantı başarılı · $what · $records kayıt doğrulandı",
                sampleRecords = records
            )
        }

    private fun httpFailure(status: Int): ApiTestResult = when {
        status == 401 || status == 403 -> ApiTestResult(
            ok = false,
            kind = ApiErrorKind.INVALID_KEY,
            message = "HTTP $status · anahtar geçersiz veya yetkisiz"
        )
        status == 429 -> ApiTestResult(
            ok = false,
            kind = ApiErrorKind.RATE_LIMITED,
            message = "HTTP 429 · istek sınırı aşıldı, biraz sonra tekrar dene"
        )
        status in 500..599 -> ApiTestResult(
            ok = false,
            kind = ApiErrorKind.SERVER_ERROR,
            message = "HTTP $status · sağlayıcı sunucusu hata verdi"
        )
        else -> ApiTestResult(
            ok = false,
            kind = ApiErrorKind.INVALID_RESPONSE,
            message = "HTTP $status · beklenmeyen yanıt"
        )
    }

    private fun invalidResponse(message: String) = ApiTestResult(
        ok = false,
        kind = ApiErrorKind.INVALID_RESPONSE,
        message = message
    )

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun jsonHeaders(agent: String) = mapOf("User-Agent" to agent, "Accept" to "application/json")

    private companion object {
        /** Rows requested per probe; enough that a page always contains images. */
        const val PROBE_ROWS = 10
        const val SI_BASE = "https://api.si.edu/openaccess/api/v1.0"
        const val EU_BASE = "https://api.europeana.eu"
        const val HU_BASE = "https://api.harvardartmuseums.org"
        const val SI_AGENT = "WallpaperStudio/1.0 (personal Android wallpaper app; Smithsonian Open Access)"
        const val EU_AGENT = "WallpaperStudio/1.0 (personal Android wallpaper app; Europeana)"
        const val HU_AGENT = "WallpaperStudio/1.0 (personal Android wallpaper app; Harvard Art Museums)"
        const val NPS_BASE = "https://developer.nps.gov/api/v1"
        const val FLICKR_BASE = "https://www.flickr.com/services"
        const val NPS_AGENT = "WallpaperStudio/1.0 (personal Android wallpaper app; NPS)"
        const val FLICKR_AGENT = "WallpaperStudio/1.0 (personal Android wallpaper app; Flickr)"
    }
}
