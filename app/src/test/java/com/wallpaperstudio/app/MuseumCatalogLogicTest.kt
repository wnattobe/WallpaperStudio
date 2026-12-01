package com.wallpaperstudio.app

import com.wallpaperstudio.app.domain.model.ArtCategory
import com.wallpaperstudio.app.domain.model.ArtClassifier
import com.wallpaperstudio.app.domain.model.ArtPeriod
import com.wallpaperstudio.app.domain.model.MuseumArtwork
import com.wallpaperstudio.app.domain.model.MuseumSourceId
import com.wallpaperstudio.app.domain.model.RightsStatus
import com.wallpaperstudio.app.museum.MiniJson
import com.wallpaperstudio.app.museum.CachingFetcher
import com.wallpaperstudio.app.museum.HttpFetcher
import com.wallpaperstudio.app.museum.MuseumCatalogRepository
import com.wallpaperstudio.app.museum.MuseumQuery
import com.wallpaperstudio.app.museum.sources.MetMuseumSource
import com.wallpaperstudio.app.museum.articArtwork
import com.wallpaperstudio.app.museum.clevelandArtwork
import com.wallpaperstudio.app.museum.metArtwork
import com.wallpaperstudio.app.museum.sources.ArtworkSource
import com.wallpaperstudio.app.museum.sources.MuseumPage
import com.wallpaperstudio.app.museum.sources.NationalGallerySource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/**
 * Pure-JVM tests for the museum layer: JSON reading, provider mapping, rights
 * handling, the art-period classifier, merge/de-duplication and failure
 * tolerance. The payload strings are trimmed copies of real API responses, so
 * parsing is exercised against the fields the museums actually return.
 */
class MuseumCatalogLogicTest {

    private val metJson = """
        {"objectID":436535,"isPublicDomain":true,
         "primaryImage":"https://images.metmuseum.org/CRDImages/ep/original/DP-42549-001.jpg",
         "primaryImageSmall":"https://images.metmuseum.org/CRDImages/ep/web-large/DP-42549-001.jpg",
         "title":"Wheat Field with Cypresses","artistDisplayName":"Vincent van Gogh",
         "objectDate":"1889","medium":"Oil on canvas","dimensions":"73.7 × 93.7 cm",
         "department":"European Paintings",
         "objectURL":"https://www.metmuseum.org/art/collection/search/436535",
         "creditLine":"Purchase, The Annenberg Foundation Gift, 1993",
         "objectBeginDate":1889,"classification":"Paintings","culture":null}
    """.trimIndent()

    private val metRestrictedJson = """
        {"objectID":9,"isPublicDomain":false,
         "primaryImage":"https://images.metmuseum.org/x.jpg",
         "primaryImageSmall":"https://images.metmuseum.org/x-small.jpg",
         "title":"Modern Work","artistDisplayName":"Living Artist","objectDate":"1999",
         "medium":"Acrylic","dimensions":"","department":"Modern",
         "objectURL":"https://www.metmuseum.org/art/collection/search/9",
         "creditLine":"","objectBeginDate":1999}
    """.trimIndent()

    private val clevelandJson = """
        {"id":1960.81,"title":"Water Lilies (Agapanthus)",
         "creation_date":"c. 1915-26","creation_date_earliest":1915,
         "technique":"oil on canvas","measurements":"130 x 200 cm",
         "department":"American Painting","share_license_status":"CC0",
         "accession_number":"1960.81","url":"https://clevelandart.org/art/1960.81",
         "creators":[{"description":"Claude Monet (French, 1840-1926)"}],
         "images":{"web":{"url":"https://openaccess-cdn.clevelandart.org/1960.81/1960.81_web.jpg"},
                   "print":{"url":"https://openaccess-cdn.clevelandart.org/1960.81/1960.81_print.jpg"}},
         "culture":["France"],"type":"Painting"}
    """.trimIndent()

    private val articJson = """
        {"id":16568,"title":"Water Lilies","artist_title":"Claude Monet",
         "date_display":"1906","date_start":1906,"medium_display":"Oil on canvas",
         "dimensions":"89.9 × 94.1 cm",
         "department_title":"Painting and Sculpture of Europe",
         "image_id":"3c27b499-af56-f0d5-93b5-a7f2f1ad5813",
         "is_public_domain":true,"classification_title":"oil on canvas"}
    """.trimIndent()

    @Test
    fun `mini json reads nested documents and escapes`() {
        val root = MiniJson.parseObject("""{"a":{"b":[1,2,"x\n\u00e9"]},"c":null,"d":true}""")
        assertNotNull(root)
        val b = root!!.get("a") as Map<*, *>
        val list = b["b"] as List<*>
        assertEquals(3, list.size)
        assertEquals(1.0, list[0])
        assertEquals("x\né", list[2])
        assertNull(root["c"])
        assertEquals(true, root["d"])
    }

    @Test
    fun `met mapper keeps museum metadata and public domain rights`() {
        val art = metArtwork(MiniJson.parseObject(metJson)!!)
        assertNotNull(art)
        art!!
        assertEquals("met:436535", art.key)
        assertEquals("436535", art.sourceId)
        assertEquals(MuseumSourceId.MET, art.source)
        assertEquals("Wheat Field with Cypresses", art.title)
        assertEquals("Vincent van Gogh", art.artist)
        assertEquals("1889", art.date)
        assertEquals("Oil on canvas", art.medium)
        assertEquals("European Paintings", art.department)
        assertEquals("https://www.metmuseum.org/art/collection/search/436535", art.sourceUrl)
        assertTrue(art.imageUrl!!.endsWith(".jpg"))
        assertEquals(RightsStatus.OPEN_ACCESS, art.rights)
        assertTrue(art.isApplyable)
        assertEquals(ArtPeriod.POST_IMPRESSIONISM, art.period)
    }

    @Test
    fun `restricted records stay usable for personal wallpaper use`() {
        val art = metArtwork(MiniJson.parseObject(metRestrictedJson)!!)!!
        assertEquals(RightsStatus.RESTRICTED, art.rights)
        // Rights are informational: the personal wallpaper action is driven by
        // whether an image exists, not by the licence label.
        assertTrue(art.isApplyable)
        assertFalse(art.rights.isFreeToReuse)
    }

    @Test
    fun `cleveland mapper reads cc0 flag and print image`() {
        val art = clevelandArtwork(MiniJson.parseObject(clevelandJson)!!)!!
        assertEquals("cleveland:1960.81", art.key)
        assertEquals("Claude Monet", art.artist)
        assertEquals(RightsStatus.CC0, art.rights)
        assertTrue(art.imageUrl!!.endsWith("1960.81_print.jpg"))
        assertTrue(art.thumbUrl!!.endsWith("1960.81_web.jpg"))
        assertEquals(1915, art.year)
        assertTrue(art.isApplyable)
    }

    @Test
    fun `art institute mapper builds iiif urls`() {
        val art = articArtwork(MiniJson.parseObject(articJson)!!)!!
        assertEquals("artic:16568", art.key)
        assertEquals(MuseumSourceId.ARTIC, art.source)
        assertEquals("Claude Monet", art.artist)
        assertTrue(art.imageUrl!!.startsWith("https://www.artic.edu/iiif/2/"))
        assertTrue(art.thumbUrl!!.contains("/full/400,"))
        assertTrue(art.isApplyable)

        val restricted = articArtwork(
            MiniJson.parseObject(articJson.replace("\"is_public_domain\":true", "\"is_public_domain\":false"))!!
        )!!
        assertEquals(RightsStatus.RESTRICTED, restricted.rights)
        // Still downloadable/appliable for personal use: only the image matters.
        assertTrue(restricted.isApplyable)
    }

    @Test
    fun `missing required fields are rejected instead of invented`() {
        assertNull(metArtwork(MiniJson.parseObject("""{"objectID":1}""")!!))
        assertNull(articArtwork(MiniJson.parseObject("""{"id":1,"title":"x"}""")!!))
        // No image at all => cannot be applied or downloaded.
        assertNull(metArtwork(MiniJson.parseObject("""{"objectID":2,"title":"x","primaryImage":""}""")!!))
    }

    @Test
    fun `period classifier follows catalogue dates`() {
        assertEquals(ArtPeriod.CLASSICAL, ArtClassifier.period(-450, null))
        assertEquals(ArtPeriod.RENAISSANCE, ArtClassifier.period(1510, "c. 1510"))
        assertEquals(ArtPeriod.BAROQUE, ArtClassifier.period(1645, "1645"))
        assertEquals(ArtPeriod.ROMANTICISM, ArtClassifier.period(1812, "1812"))
        assertEquals(ArtPeriod.IMPRESSIONISM, ArtClassifier.period(1872, "c. 1872"))
        assertEquals(ArtPeriod.POST_IMPRESSIONISM, ArtClassifier.period(1889, "1889"))
        assertEquals(ArtPeriod.MODERN, ArtClassifier.period(1917, "1917"))
        assertEquals(ArtPeriod.UNKNOWN, ArtClassifier.period(null, null))
        assertEquals(1872, ArtClassifier.firstYear("c. 1872–73"))
    }

    @Test
    fun `category classifier uses title and department keywords`() {
        assertEquals(ArtCategory.PORTRAIT, ArtClassifier.category("Self-Portrait", null, null, null, null))
        assertEquals(ArtCategory.LANDSCAPE, ArtClassifier.category("Landscape with Merchants", null, null, null, null))
        assertEquals(ArtCategory.JAPANESE, ArtClassifier.category("Wave", "woodblock", "Asian Art", "Japan", null))
        assertEquals(ArtCategory.RELIGIOUS, ArtClassifier.category("The Annunciation", null, null, null, null))
        assertEquals(ArtCategory.OTHER, ArtClassifier.category("Composition", null, null, null, null))
    }

    @Test
    fun `short-root keywords do not misclassify common museum materials`() {
        assertEquals(
            ArtCategory.OTHER,
            ArtClassifier.category("Study", "Oil on cardboard", null, null, null)
        )
        assertEquals(
            ArtCategory.OTHER,
            ArtClassifier.category("Carved wood figure", null, "Sculpture", null, null)
        )
        assertEquals(ArtCategory.OTHER, ArtClassifier.category("Seated Woman", null, null, null, null))
        assertEquals(ArtCategory.OTHER, ArtClassifier.category("Four Seasons", null, null, null, null))
        // Real whole-word matches must still work.
        assertEquals(
            ArtCategory.AUTOMOTIVE,
            ArtClassifier.category("Automobile", "Car body", "Transport", null, null)
        )
        assertEquals(ArtCategory.LANDSCAPE, ArtClassifier.category("View of the Sea", null, null, null, null))
    }

    @Test
    fun `met search uses the unversioned collection root plus v1 dot 1 search`() = runBlocking {
        val urls = mutableListOf<String>()
        val http = object : HttpFetcher {
            override suspend fun getText(url: String, headers: Map<String, String>): String {
                urls += url
                return """{"objectIDs":[]}"""
            }

            override suspend fun getBytes(url: String, headers: Map<String, String>): ByteArray = ByteArray(0)

            override suspend fun downloadToFile(
                url: String,
                target: java.io.File,
                headers: Map<String, String>,
                onProgress: (Float) -> Unit
            ) = Unit
        }
        MetMuseumSource(http).search("painting", 0, 12)
        assertEquals(1, urls.size)
        assertTrue(urls[0].contains("/public/collection/v1.1/search?"))
        assertFalse(urls[0].contains("/v1/v1.1"))
    }

    @Test
    fun `json cache evicts by entry count and byte budget`() = runBlocking {
        val requested = mutableListOf<String>()
        val delegate = object : HttpFetcher {
            override suspend fun getText(url: String, headers: Map<String, String>): String {
                requested += url
                return "x".repeat(100) // ~200 bytes in UTF-16 terms
            }

            override suspend fun getBytes(url: String, headers: Map<String, String>): ByteArray = ByteArray(0)

            override suspend fun downloadToFile(
                url: String,
                target: java.io.File,
                headers: Map<String, String>,
                onProgress: (Float) -> Unit
            ) = Unit
        }
        val cache = CachingFetcher(delegate, maxEntries = 10, maxBytes = 150)
        cache.getText("a")
        cache.getText("b")
        cache.getText("c")
        // The byte budget (not just the 2-entry cap) evicts the oldest entry.
        cache.getText("a")
        assertEquals(listOf("a", "b", "c", "a"), requested)
    }

    @Test
    fun `cancelled provider search propagates CancellationException`() = runBlocking {
        val cancelling = object : ArtworkSource {
            override val id: MuseumSourceId = MuseumSourceId.MET
            override val remote: Boolean = true
            override suspend fun search(query: String, page: Int, pageSize: Int): MuseumPage =
                throw CancellationException("job stopped")
            override suspend fun featured(limit: Int): List<MuseumArtwork> = emptyList()
            override suspend fun artworkById(sourceId: String): MuseumArtwork? = null
        }
        val error = runCatching { MuseumCatalogRepository(listOf(cancelling)).page(MuseumQuery()) }
            .exceptionOrNull()
        assertTrue("cancellation must not be reported as a provider failure", error is CancellationException)
    }

    @Test
    fun `national gallery source searches its verified index locally`() = runBlocking {
        val source = NationalGallerySource()
        val all = source.search("", page = 0, pageSize = 500)
        assertTrue("NGA index should not be empty", all.artworks.size >= 50)
        assertTrue(all.artworks.all { it.source == MuseumSourceId.NGA })
        assertTrue(all.artworks.all { it.rights == RightsStatus.OPEN_ACCESS })
        assertTrue(all.artworks.all { it.imageUrl!!.startsWith("https://api.nga.gov/iiif/") })

        val monet = source.search("Monet", page = 0, pageSize = 10)
        assertTrue(monet.artworks.isNotEmpty())
        assertTrue(monet.artworks.all { it.artist.contains("Monet") || it.title.contains("Monet") })

        val first = all.artworks.first()
        assertEquals(first, source.artworkById(first.sourceId))
    }

    @Test
    fun `catalogue merges providers, de-duplicates and survives a failing source`() = runBlocking {
        val shared = artwork("met:1", MuseumSourceId.MET, "1", ArtPeriod.IMPRESSIONISM)
        val other = artwork("nga:2", MuseumSourceId.NGA, "2", ArtPeriod.BAROQUE)
        val failing = FakeSource(MuseumSourceId.ARTIC, emptyList(), fail = true)
        val repo = MuseumCatalogRepository(
            listOf(
                FakeSource(MuseumSourceId.MET, listOf(shared)),
                FakeSource(MuseumSourceId.NGA, listOf(other, shared.copy(title = "duplicate key"))),
                failing
            )
        )

        val feed = repo.page(MuseumQuery(pageSize = 10))
        assertEquals(1, feed.artworks.count { it.key == "met:1" })
        assertEquals(2, feed.artworks.size)
        assertEquals(listOf(MuseumSourceId.ARTIC), feed.failedSources)
        assertFalse(feed.hasMore)

        val filtered = repo.page(MuseumQuery(period = ArtPeriod.BAROQUE))
        assertEquals(listOf("nga:2"), filtered.artworks.map { it.key })
    }

    @Test
    fun `apply eligibility is a usage decision separate from attribution`() {
        val cc0 = artwork("x:1", MuseumSourceId.CLEVELAND, "1", ArtPeriod.RENAISSANCE)
            .copy(rights = RightsStatus.CC0, license = "CC0", attribution = "Museum")
        assertTrue(cc0.isApplyable)
        assertEquals(RightsStatus.CC0, cc0.rights)

        // Same work, non-open licence: attribution changes, usability does not.
        val restricted = cc0.copy(rights = RightsStatus.RESTRICTED)
        assertTrue(restricted.isApplyable)
        assertEquals(RightsStatus.RESTRICTED, restricted.rights)

        // A record with no image at all is the only unusable case.
        val noImage = cc0.copy(imageUrl = null, thumbUrl = null)
        assertFalse(noImage.isApplyable)
    }

    private fun artwork(
        key: String,
        source: MuseumSourceId,
        sourceId: String,
        period: ArtPeriod
    ): MuseumArtwork {
        val year = when (period) {
            ArtPeriod.RENAISSANCE -> 1500
            ArtPeriod.BAROQUE -> 1650
            ArtPeriod.IMPRESSIONISM -> 1875
            else -> 1900
        }
        return MuseumArtwork(
            key = key,
            sourceId = sourceId,
            source = source,
            title = "Work $key",
            artist = "Artist",
            date = year.toString(),
            medium = "Oil on canvas",
            dimensions = "100 x 100 cm",
            department = "Paintings",
            thumbUrl = "https://example.org/$sourceId-thumb.jpg",
            imageUrl = "https://example.org/$sourceId.jpg",
            sourceUrl = "https://example.org/$sourceId",
            rights = RightsStatus.OPEN_ACCESS,
            license = "Open Access",
            attribution = "Museum",
            year = year
        )
    }

    private class FakeSource(
        override val id: MuseumSourceId,
        private val items: List<MuseumArtwork>,
        private val fail: Boolean = false
    ) : ArtworkSource {
        override val remote: Boolean = true

        override suspend fun search(query: String, page: Int, pageSize: Int): MuseumPage {
            if (fail) throw IOException("offline")
            return MuseumPage(items.drop(page * pageSize).take(pageSize), hasMore = false)
        }

        override suspend fun featured(limit: Int): List<MuseumArtwork> = items.take(limit)

        override suspend fun artworkById(sourceId: String): MuseumArtwork? =
            items.firstOrNull { it.sourceId == sourceId }
    }
}
