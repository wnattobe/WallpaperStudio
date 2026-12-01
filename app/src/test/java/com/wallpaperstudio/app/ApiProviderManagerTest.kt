package com.wallpaperstudio.app

import com.wallpaperstudio.app.credentials.ApiConnectionStatus
import com.wallpaperstudio.app.credentials.ApiErrorKind
import com.wallpaperstudio.app.credentials.ApiProviderConnectionTester
import com.wallpaperstudio.app.credentials.ApiProviderId
import com.wallpaperstudio.app.credentials.ApiProviderRegistry
import com.wallpaperstudio.app.credentials.ProviderHealth
import com.wallpaperstudio.app.credentials.buildProviderStates
import com.wallpaperstudio.app.credentials.maskApiKey
import com.wallpaperstudio.app.credentials.statusFor
import com.wallpaperstudio.app.domain.model.MuseumSourceId
import com.wallpaperstudio.app.museum.HttpFetcher
import com.wallpaperstudio.app.museum.MuseumHttpException
import com.wallpaperstudio.app.museum.Redaction
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-JVM tests for the Provider Manager: status derivation, key masking, the
 * provider registry that activates/deactivates sources, the real connection
 * probes (against trimmed copies of the documented responses) and credential
 * redaction.
 */
class ApiProviderManagerTest {

    // --- status model ------------------------------------------------------

    @Test
    fun `status never claims a connection without a key or a success`() {
        // Keyless provider, never tested: operational but not "connected".
        assertEquals(
            ApiConnectionStatus.READY,
            statusFor(requiresKey = false, hasKey = false, health = ProviderHealth())
        )
        // Key required, nothing stored, never configured.
        assertEquals(
            ApiConnectionStatus.KEY_REQUIRED,
            statusFor(requiresKey = true, hasKey = false, health = ProviderHealth())
        )
        // Key removed after being configured.
        assertEquals(
            ApiConnectionStatus.NOT_CONFIGURED,
            statusFor(
                requiresKey = true,
                hasKey = false,
                health = ProviderHealth(everConfigured = true)
            )
        )
        // Key stored but never verified: not a fake success.
        assertEquals(
            ApiConnectionStatus.UNVERIFIED,
            statusFor(requiresKey = true, hasKey = true, health = ProviderHealth())
        )
        // Only a real successful attempt reaches CONNECTED.
        assertEquals(
            ApiConnectionStatus.CONNECTED,
            statusFor(
                requiresKey = true,
                hasKey = true,
                health = ProviderHealth(lastAttemptAt = 10, lastSuccessAt = 10)
            )
        )
    }

    @Test
    fun `later failures override an older success and map to distinct statuses`() {
        val failed = ProviderHealth(
            lastAttemptAt = 20,
            lastSuccessAt = 10,
            lastError = "HTTP 401 · anahtar geçersiz veya yetkisiz",
            lastErrorKind = ApiErrorKind.INVALID_KEY
        )
        assertEquals(
            ApiConnectionStatus.FAILED,
            statusFor(requiresKey = true, hasKey = true, health = failed)
        )
        assertEquals(
            ApiConnectionStatus.RATE_LIMITED,
            statusFor(
                requiresKey = true,
                hasKey = true,
                health = failed.copy(lastErrorKind = ApiErrorKind.RATE_LIMITED)
            )
        )
        assertEquals(
            ApiConnectionStatus.UNAVAILABLE,
            statusFor(
                requiresKey = true,
                hasKey = true,
                health = failed.copy(lastErrorKind = ApiErrorKind.SERVER_ERROR)
            )
        )
        // A newer success clears the failure state.
        assertEquals(
            ApiConnectionStatus.CONNECTED,
            statusFor(
                requiresKey = true,
                hasKey = true,
                // A successful attempt also clears the stored error, as the
                // health store does on success.
                health = failed.copy(
                    lastAttemptAt = 30,
                    lastSuccessAt = 30,
                    lastError = null,
                    lastErrorKind = null
                )
            )
        )
    }

    @Test
    fun `stored keys are only ever exposed masked`() {
        val key = "abc123SECRET9876XYZ8F2A"
        val masked = maskApiKey(key)
        assertEquals("••••••••••••8F2A", masked)
        assertFalse(masked.contains("SECRET"))
        assertFalse(masked.contains("abc123"))
        // Short keys do not leak more than their tail either.
        assertEquals("••••••••••••ab", maskApiKey("ab"))
    }

    @Test
    fun `provider states list every provider and reflect stored keys`() {
        val states = buildProviderStates(
            configured = setOf(ApiProviderId.SMITHSONIAN),
            masked = mapOf(ApiProviderId.SMITHSONIAN to "••••••••••••8F2A"),
            health = mapOf(
                ApiProviderId.SMITHSONIAN.key to ProviderHealth(
                    lastAttemptAt = 5,
                    lastSuccessAt = 5
                )
            )
        )
        assertEquals(ApiProviderId.entries.size, states.size)
        val smithsonian = states.first { it.id == ApiProviderId.SMITHSONIAN }
        assertEquals(ApiConnectionStatus.CONNECTED, smithsonian.status)
        assertEquals("••••••••••••8F2A", smithsonian.maskedKey)
        assertTrue(smithsonian.hasKey)
        // A keyless provider is never reported as needing configuration.
        val rijks = states.first { it.id == ApiProviderId.RIJKS }
        assertEquals(ApiConnectionStatus.READY, rijks.status)
        assertNull(rijks.maskedKey)
        assertFalse(rijks.hasKey)
    }

    // --- registry ----------------------------------------------------------

    @Test
    fun `keyed providers are registered only while a key is stored`() {
        val http = FakeHttp { "" }
        val keyless = ApiProviderRegistry { emptyMap() }.sources(http).map { it.id }
        assertTrue(keyless.containsAll(listOf(
            MuseumSourceId.RIJKS,
            MuseumSourceId.NGA,
            MuseumSourceId.CLEVELAND,
            MuseumSourceId.LOC,
            MuseumSourceId.ARTIC,
            MuseumSourceId.WIKIMEDIA,
            MuseumSourceId.OPENVERSE
        )))
        assertFalse(MuseumSourceId.SMITHSONIAN in keyless)
        assertFalse(MuseumSourceId.EUROPEANA in keyless)
        assertFalse(MuseumSourceId.HARVARD in keyless)

        val withKeys = ApiProviderRegistry {
            mapOf(
                ApiProviderId.SMITHSONIAN to "k1",
                ApiProviderId.EUROPEANA to "k2",
                ApiProviderId.HARVARD to "k3"
            )
        }.sources(http).map { it.id }
        assertTrue(MuseumSourceId.SMITHSONIAN in withKeys)
        assertTrue(MuseumSourceId.EUROPEANA in withKeys)
        assertTrue(MuseumSourceId.HARVARD in withKeys)
        assertEquals(withKeys.size, withKeys.distinct().size)
    }

    // --- provider catalog --------------------------------------------------

    @Test
    fun `provider catalog covers the requested providers with their real key parameters`() {
        assertEquals(15, ApiProviderId.entries.size)
        assertEquals(
            listOf(
                ApiProviderId.SMITHSONIAN, ApiProviderId.EUROPEANA, ApiProviderId.HARVARD,
                ApiProviderId.NPS, ApiProviderId.FLICKR
            ),
            ApiProviderId.keyed
        )
        // These are the parameters the existing working sources send.
        assertEquals("api_key", ApiProviderId.SMITHSONIAN.keyParameter)
        assertEquals("wskey", ApiProviderId.EUROPEANA.keyParameter)
        assertEquals("apikey", ApiProviderId.HARVARD.keyParameter)

        ApiProviderId.entries.forEach { provider ->
            assertTrue(provider.label.isNotBlank())
            assertTrue(provider.description.isNotBlank())
            assertEquals(provider, ApiProviderId.fromKey(provider.key))
            if (provider.requiresKey) {
                assertNotNull("${provider.key} needs a registration link", provider.registrationUrl)
                assertTrue(provider.registrationUrl!!.startsWith("https://"))
            } else {
                assertNull(provider.registrationUrl)
                assertNull(provider.keyParameter)
            }
        }
        // Every provider maps onto a real catalog source, without duplicates.
        val sources = ApiProviderId.entries.map { it.museumSource }
        assertEquals(sources.size, sources.distinct().size)
        assertTrue(MuseumSourceId.entries.containsAll(sources))
    }

    // --- real probes -------------------------------------------------------

    @Test
    fun `keyed probes send the documented parameter and count verified records`() = runBlocking {
        val smithsonian = FakeHttp { smithsonianBody() }
        val siTester = ApiProviderConnectionTester(smithsonian) { null }
        val siResult = siTester.test(ApiProviderId.SMITHSONIAN, "SI-KEY-123")
        assertTrue(siResult.message, siResult.ok)
        assertEquals(2, siResult.sampleRecords)
        assertTrue(smithsonian.urls.single().contains("api_key=SI-KEY-123"))
        assertTrue(smithsonian.urls.single().contains("online_media_type%3AImages"))

        val europeana = FakeHttp { europeanaBody() }
        val euResult = ApiProviderConnectionTester(europeana) { null }
            .test(ApiProviderId.EUROPEANA, "EU-KEY-456")
        assertTrue(euResult.message, euResult.ok)
        assertEquals(1, euResult.sampleRecords)
        assertTrue(europeana.urls.single().contains("wskey=EU-KEY-456"))

        val harvard = FakeHttp { harvardBody() }
        val huResult = ApiProviderConnectionTester(harvard) { null }
            .test(ApiProviderId.HARVARD, "HU-KEY-789")
        assertTrue(huResult.message, huResult.ok)
        assertEquals(1, huResult.sampleRecords)
        assertTrue(harvard.urls.single().contains("apikey=HU-KEY-789"))
    }

    @Test
    fun `http auth failures are classified instead of counted as success`() = runBlocking {
        val unauthorized = ApiProviderConnectionTester(
            FakeHttp { throw MuseumHttpException("https://api.si.edu/x?api_key=LEAK", 401) }
        ) { null }.test(ApiProviderId.SMITHSONIAN, "bad")

        assertFalse(unauthorized.ok)
        assertEquals(ApiErrorKind.INVALID_KEY, unauthorized.kind)
        assertFalse(unauthorized.message.contains("LEAK"))
        assertTrue(unauthorized.message.contains("401"))

        val throttled = ApiProviderConnectionTester(
            FakeHttp { throw MuseumHttpException("https://api.harvardartmuseums.org/?apikey=X", 429) }
        ) { null }.test(ApiProviderId.HARVARD, "k")
        assertEquals(ApiErrorKind.RATE_LIMITED, throttled.kind)

        val serverError = ApiProviderConnectionTester(
            FakeHttp { throw MuseumHttpException("https://api.europeana.eu/?wskey=X", 503) }
        ) { null }.test(ApiProviderId.EUROPEANA, "k")
        assertEquals(ApiErrorKind.SERVER_ERROR, serverError.kind)

        val offline = ApiProviderConnectionTester(
            FakeHttp { throw java.net.UnknownHostException("offline") }
        ) { null }.test(ApiProviderId.HARVARD, "k")
        assertEquals(ApiErrorKind.NETWORK, offline.kind)
    }

    @Test
    fun `a 200 response carrying an api error is not a success`() = runBlocking {
        val rejected = ApiProviderConnectionTester(
            FakeHttp { """{"message":"API_KEY_INVALID","status":403}""" }
        ) { null }.test(ApiProviderId.SMITHSONIAN, "wrong")
        assertFalse(rejected.ok)
        assertEquals(ApiErrorKind.INVALID_KEY, rejected.kind)

        val europeanaRejected = ApiProviderConnectionTester(
            FakeHttp { """{"success":false,"error":"Invalid API key"}""" }
        ) { null }.test(ApiProviderId.EUROPEANA, "wrong")
        assertFalse(europeanaRejected.ok)
        assertEquals(ApiErrorKind.INVALID_KEY, europeanaRejected.kind)

        val harvardRejected = ApiProviderConnectionTester(
            FakeHttp { """{"error":"Invalid API key"}""" }
        ) { null }.test(ApiProviderId.HARVARD, "wrong")
        assertFalse(harvardRejected.ok)
        assertEquals(ApiErrorKind.INVALID_KEY, harvardRejected.kind)

        // Valid-looking structure but no usable images is not "connected".
        val empty = ApiProviderConnectionTester(FakeHttp { """{"response":{"rows":[]}}""" }) { null }
            .test(ApiProviderId.SMITHSONIAN, "k")
        assertFalse(empty.ok)
        assertEquals(ApiErrorKind.INVALID_RESPONSE, empty.kind)
    }

    @Test
    fun `a keyed provider without a stored key is never tested blindly`() = runBlocking {
        val http = FakeHttp { throw AssertionError("must not make a request") }
        val result = ApiProviderConnectionTester(http) { null }
            .test(ApiProviderId.SMITHSONIAN, null)
        assertFalse(result.ok)
        assertEquals(ApiErrorKind.INVALID_KEY, result.kind)
        assertTrue(http.urls.isEmpty())
    }

    // --- redaction ---------------------------------------------------------

    @Test
    fun `credentials are redacted from urls and exception messages`() {
        val key = "SECRET-VALUE-123"
        val url = "https://api.si.edu/openaccess/api/v1.0/search?api_key=$key&q=art"
        val redacted = Redaction.of(url)
        assertFalse(redacted.contains(key))
        assertTrue(redacted.contains("api_key=***"))
        assertTrue(redacted.contains("q=art"))

        val message = MuseumHttpException(url, 403).message.orEmpty()
        assertFalse(message.contains(key))
        assertTrue(message.contains("HTTP 403"))

        listOf(
            "https://api.europeana.eu/record/v2/search.json?wskey=$key&query=x",
            "https://api.harvardartmuseums.org/object?apikey=$key&size=1"
        ).forEach { assertFalse(Redaction.of(it).contains(key)) }
    }

    // --- fixtures ----------------------------------------------------------

    private class FakeHttp(private val respond: (String) -> String) : HttpFetcher {
        val urls = mutableListOf<String>()

        override suspend fun getText(url: String, headers: Map<String, String>): String {
            urls += url
            return respond(url)
        }

        override suspend fun getBytes(url: String, headers: Map<String, String>): ByteArray =
            respond(url).toByteArray()

        override suspend fun downloadToFile(
            url: String,
            target: java.io.File,
            headers: Map<String, String>,
            onProgress: (Float) -> Unit
        ) = Unit
    }

    private fun smithsonianBody(): String = """
        {"response":{"rowCount":120,"rows":[
          {"id":"edanmdm-saam_1","title":"Morning Landscape","unitCode":"SAAM",
           "content":{
             "descriptiveNonRepeating":{
               "data_source":"Smithsonian American Art Museum",
               "record_link":"https://americanart.si.edu/artwork/morning",
               "online_media":{"media":[{"type":"Images",
                 "content":"https://ids.si.edu/ids/deliveryService?id=SAAM-1",
                 "thumbnail":"https://ids.si.edu/ids/deliveryService?id=SAAM-1&max=400",
                 "usage":{"access":"CC0"}}]}},
             "freetext":{
               "name":[{"label":"Artist","content":"Jane Doe"}],
               "date":[{"label":"Date","content":"1880"}],
               "physicalDescription":[{"label":"Medium","content":"oil on canvas"}],
               "creditLine":[{"label":"Credit Line","content":"Gift of Someone"}]},
             "indexedStructured":{"object_type":["Painting"]}}},
          {"id":"edanmdm-saam_2","title":"Harbor at Dusk","unitCode":"SAAM",
           "content":{
             "descriptiveNonRepeating":{
               "data_source":"Smithsonian American Art Museum",
               "record_link":"https://americanart.si.edu/artwork/harbor",
               "online_media":{"media":[{"type":"Images",
                 "content":"https://ids.si.edu/ids/deliveryService?id=SAAM-2",
                 "usage":{"access":"Usage conditions apply"}}]}},
             "freetext":{"name":[{"label":"Artist","content":"John Roe"}]},
             "indexedStructured":{"object_type":["Painting"]}}}
        ]}}
    """.trimIndent()

    private fun europeanaBody(): String = """
        {"success":true,"totalResults":40,"items":[
          {"id":"/90402/SK_A_2344","title":["River Landscape"],
           "edmIsShownBy":["https://iiif.micr.io/abc/full/max/0/default.jpg"],
           "edmPreview":["https://api.europeana.eu/thumbnail/v2/url.json?uri=x"],
           "rights":["http://creativecommons.org/publicdomain/mark/1.0/"],
           "dataProvider":["Rijksmuseum"],"dcCreator":["Jacob van Ruisdael"],
           "year":["1650"],"type":"IMAGE"}
        ]}
    """.trimIndent()

    private fun harvardBody(): String = """
        {"records":[
          {"objectid":299853,"id":1,"title":"Portrait of a Woman",
           "imagepermissionlevel":0,
           "primaryimageurl":"https://nrs.harvard.edu/iiif/3/299853/full/full/0/default.jpg",
           "people":[{"name":"Painter, Dutch"}],"dated":"1650","medium":"Oil on panel",
           "division":"European and American Art","creditline":"Gift"}
        ],"info":{"pages":40,"page":1}}
    """.trimIndent()
}
