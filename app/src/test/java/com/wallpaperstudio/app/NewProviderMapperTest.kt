package com.wallpaperstudio.app

import com.wallpaperstudio.app.domain.model.MuseumSourceId
import com.wallpaperstudio.app.domain.model.RightsStatus
import com.wallpaperstudio.app.museum.MiniJson
import com.wallpaperstudio.app.museum.europeanaArtwork
import com.wallpaperstudio.app.museum.harvardArtwork
import com.wallpaperstudio.app.museum.locArtwork
import com.wallpaperstudio.app.museum.rijksArtwork
import com.wallpaperstudio.app.museum.smithsonianArtwork
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Mapper tests for the providers added after the original six.
 *
 * The payloads are trimmed copies of live responses (Rijksmuseum Linked Art was
 * fetched from the real endpoint; the key-gated ones follow the documented
 * response shape). Every mapper is exercised for the two things that
 * matter: the image URL it chooses must be a real absolute image URL, and the
 * rights status must come from the provider's own flag — never inferred.
 */
class NewProviderMapperTest {

    private val rijksJson = """
        {
          "id": "https://id.rijksmuseum.nl/200108369",
          "identified_by": [
            {"type": "Identifier",
             "classified_as": [{"id": "http://vocab.getty.edu/aat/300312355"}],
             "content": "SK-A-2344"},
            {"type": "Name", "content": "Het melkmeisje",
             "language": [{"id": "http://vocab.getty.edu/aat/300388256"}]},
            {"type": "Name", "content": "The Milkmaid",
             "language": [{"id": "http://vocab.getty.edu/aat/300388277"}]},
            {"type": "Name", "content": "The Milkmaid, a much longer descriptive title",
             "language": [{"id": "http://vocab.getty.edu/aat/300388277"}]}
          ],
          "produced_by": {
            "type": "Production",
            "part": [{"type": "Production",
              "carried_out_by": [{"id": "https://id.rijksmuseum.nl/2101778", "type": "Person",
                "notation": [{"@language": "en", "@value": "Johannes Vermeer"}]}]}],
            "timespan": [{"type": "TimeSpan",
              "identified_by": [{"type": "Name", "content": "c. 1660"}],
              "begin_of_the_begin": "1660-01-01T00:00:00",
              "end_of_the_end": "1660-12-31T00:00:00"}]
          },
          "referred_to_by": [
            {"type": "LinguisticObject",
             "classified_as": [{"id": "http://vocab.getty.edu/aat/300435429"}],
             "content": "oil on canvas",
             "language": [{"id": "http://vocab.getty.edu/aat/300388277"}]},
            {"type": "LinguisticObject",
             "classified_as": [{"id": "http://vocab.getty.edu/aat/300435430"}],
             "content": "height 45.5 cm x width 41 cm",
             "language": [{"id": "http://vocab.getty.edu/aat/300388277"}]}
          ],
          "classified_as": [{"id": "https://id.rijksmuseum.nl/2208",
            "notation": [{"@language": "en", "@value": "painting"}]}],
          "subject_of": [
            {"type": "LinguisticObject", "digitally_carried_by": [{
              "type": "DigitalObject",
              "access_point": [{"id": "https://iiif.micr.io/QkOGy/full/max/0/default.jpg"}],
              "referred_to_by": [{"type": "LinguisticObject", "_label": "Public Domain",
                "content": "https://creativecommons.org/publicdomain/mark/1.0/"}]}]},
            {"type": "LinguisticObject", "digitally_carried_by": [{
              "type": "DigitalObject",
              "access_point": [{"id": "https://www.rijksmuseum.nl/nl/collectie/object/SK-A-2344--x"}],
              "format": "text/html"}]}
          ]
        }
    """.trimIndent()

    private val locJson = """
        {"id": "loc.gov/item/2017872005/",
         "title": "Iceland, 1943",
         "date": "1943-01-01",
         "contributor": ["vachon, john"],
         "partof": ["farm security administration - office of war information collection"],
         "original_format": ["photo, print, drawing"],
         "rights": ["No known restrictions on publication."],
         "image_url": [
           "//cdn.loc.gov/service/pnp/fsa/8e00977_150px.jpg#h=150&w=100",
           "tile.loc.gov/storage-services/service/pnp/fsa/8e00977r.jpg#h=640&w=425",
           "tile.loc.gov/storage-services/service/pnp/fsa/8e00977v.jpg#h=1024&w=680"
         ]}
    """.trimIndent()

    private val smithsonianJson = """
        {"id": "ld1-1643381040022-1643381045901-0",
         "title": "Milkweed and Skyscrapers",
         "unitCode": "SAAM",
         "content": {
           "freetext": {
             "date": [{"label": "Date", "content": "1937"}],
             "name": [{"label": "Artist", "content": "Todros Geller"}],
             "physicalDescription": [
               {"label": "Medium", "content": "woodcut"},
               {"label": "Dimensions", "content": "10 x 8 in."}],
             "creditLine": [{"label": "Credit Line", "content": "Smithsonian American Art Museum"}]
           },
           "indexedStructured": {
             "object_type": ["Graphic Arts-Print"],
             "culture": ["American"]
           },
           "descriptiveNonRepeating": {
             "record_link": "americanart.si.edu/collections/search/artwork/?id=8974",
             "data_source": "Smithsonian American Art Museum",
             "online_media": {"media": [{
               "type": "Images",
               "idsId": "SAAM-1967.72.94_1",
               "usage": {"access": "CC0"},
               "content": "ids.si.edu/ids/deliveryService?id=SAAM-1967.72.94_1",
               "thumbnail": "ids.si.edu/ids/deliveryService?id=SAAM-1967.72.94_1"
             }]}
           }
         }}
    """.trimIndent()

    private val europeanaJson = """
        {"id": "/90402/SK_A_2344",
         "title": ["The Milkmaid"],
         "dcCreator": ["Johannes Vermeer"],
         "year": ["1660"],
         "type": "IMAGE",
         "dataProvider": ["Rijksmuseum"],
         "rights": ["http://creativecommons.org/publicdomain/mark/1.0/"],
         "edmIsShownBy": ["https://iiif.micr.io/QkOGy/full/max/0/default.jpg"],
         "edmPreview": ["https://api.europeana.eu/thumbnail/v3/400/abc.jpg"]}
    """.trimIndent()

    private val harvardJson = """
        {"id": 12345, "objectid": 299853,
         "title": "Self-Portrait",
         "people": [{"name": "Rembrandt van Rijn", "role": "Artist"}],
         "dated": "c. 1630", "yearbegin": 1630,
         "medium": "Oil on panel", "dimensions": "37.9 x 28.9 cm",
         "division": "European and American Art",
         "creditline": "Harvard Art Museums/Fogg Museum",
         "imagepermissionlevel": 0,
         "primaryimageurl": "https://nrs.harvard.edu/urn-3:HUAM:12345",
         "url": "https://www.harvardartmuseums.org/collections/object/299853",
         "classification": "Paintings", "culture": "Dutch"}
    """.trimIndent()

    @Test
    fun `rijksmuseum reads linked art title artist date and public domain image`() {
        val art = rijksArtwork(MiniJson.parseObject(rijksJson)!!)!!
        assertEquals("rijks:200108369", art.key)
        assertEquals(MuseumSourceId.RIJKS, art.source)
        assertEquals("The Milkmaid", art.title)
        assertEquals("Johannes Vermeer", art.artist)
        assertEquals("c. 1660", art.date)
        assertEquals(1660, art.year)
        assertEquals("oil on canvas", art.medium)
        assertEquals("height 45.5 cm x width 41 cm", art.dimensions)
        assertEquals("painting", art.classification)
        assertEquals(RightsStatus.OPEN_ACCESS, art.rights)
        assertEquals("https://iiif.micr.io/QkOGy/full/max/0/default.jpg", art.imageUrl)
        assertTrue(art.thumbUrl!!.contains("/full/600,/"))
        assertEquals("https://www.rijksmuseum.nl/nl/collectie/object/SK-A-2344--x", art.sourceUrl)
        assertTrue(art.attribution.contains("SK-A-2344"))
        // On-screen render is capped; the master is only used for a download.
        assertEquals(
            "https://iiif.micr.io/QkOGy/full/1600,/0/default.jpg",
            art.displayUrl
        )
    }

    @Test
    fun `rijksmuseum keeps cc by records attributed but restricted`() {
        val ccBy = rijksJson.replace(
            "\"https://creativecommons.org/publicdomain/mark/1.0/\"",
            "\"https://creativecommons.org/licenses/by/4.0/\""
        ).replace("\"Public Domain\"", "\"CC BY 4.0\"")
        val art = rijksArtwork(MiniJson.parseObject(ccBy)!!)!!
        assertEquals(RightsStatus.RESTRICTED, art.rights)
        assertFalse(art.rights.isFreeToReuse)
        assertTrue(art.isApplyable)
    }

    @Test
    fun `rijksmuseum rejects records without an image`() {
        val noImage = rijksJson.replace(
            "\"https://iiif.micr.io/QkOGy/full/max/0/default.jpg\"",
            "\"https://www.rijksmuseum.nl/nl/collectie/object/SK-A-2344--y\""
        )
        assertNull(rijksArtwork(MiniJson.parseObject(noImage)!!))
    }

    @Test
    fun `library of congress normalises scheme-less renditions`() {
        val art = locArtwork(MiniJson.parseObject(locJson)!!)!!
        assertEquals("loc:2017872005", art.key)
        assertEquals(MuseumSourceId.LOC, art.source)
        assertEquals("Iceland, 1943", art.title)
        assertEquals("vachon, john", art.artist)
        assertEquals(1943, art.year)
        assertTrue(art.imageUrl!!.startsWith("https://tile.loc.gov/"))
        assertFalse(art.imageUrl!!.contains("#h="))
        assertTrue(art.imageUrl!!.endsWith("8e00977v.jpg"))
        assertTrue(art.thumbUrl!!.contains("_150px"))
        assertEquals(RightsStatus.OPEN_ACCESS, art.rights)
        assertEquals("https://www.loc.gov/item/2017872005/", art.sourceUrl)
    }

    @Test
    fun `library of congress keeps unknown rights unknown`() {
        val unknown = locJson.replace(
            "\"rights\": [\"No known restrictions on publication.\"]",
            "\"rights\": [\"Publication may be restricted.\"]"
        )
        val art = locArtwork(MiniJson.parseObject(unknown)!!)!!
        assertEquals(RightsStatus.UNKNOWN, art.rights)
        assertFalse(art.rights.isFreeToReuse)
    }

    @Test
    fun `smithsonian reads cc0 media and freetext metadata`() {
        val art = smithsonianArtwork(MiniJson.parseObject(smithsonianJson)!!)!!
        assertEquals(MuseumSourceId.SMITHSONIAN, art.source)
        assertEquals("Milkweed and Skyscrapers", art.title)
        assertEquals("Todros Geller", art.artist)
        assertEquals("1937", art.date)
        assertEquals("woodcut", art.medium)
        assertEquals("10 x 8 in.", art.dimensions)
        assertEquals("Graphic Arts-Print", art.classification)
        assertEquals("American", art.culture)
        assertEquals("Smithsonian American Art Museum", art.department)
        assertEquals(RightsStatus.CC0, art.rights)
        assertTrue(art.imageUrl!!.startsWith("https://ids.si.edu/"))
        assertEquals(
            "https://americanart.si.edu/collections/search/artwork/?id=8974",
            art.sourceUrl
        )
    }

    @Test
    fun `smithsonian media that is not cc0 stays restricted`() {
        val restricted = smithsonianJson.replace("\"access\": \"CC0\"", "\"access\": \"Restricted\"")
        val art = smithsonianArtwork(MiniJson.parseObject(restricted)!!)!!
        assertEquals(RightsStatus.RESTRICTED, art.rights)
        assertFalse(art.rights.isFreeToReuse)
        assertTrue(art.isApplyable)
    }

    @Test
    fun `europeana maps item rights and record url`() {
        val art = europeanaArtwork(MiniJson.parseObject(europeanaJson)!!)!!
        assertEquals("/90402/SK_A_2344", art.sourceId)
        assertEquals(MuseumSourceId.EUROPEANA, art.source)
        assertEquals("The Milkmaid", art.title)
        assertEquals("Johannes Vermeer", art.artist)
        assertEquals("1660", art.date)
        assertEquals(RightsStatus.OPEN_ACCESS, art.rights)
        assertEquals("https://www.europeana.eu/item/90402/SK_A_2344", art.sourceUrl)
        assertTrue(art.imageUrl!!.contains("iiif.micr.io"))
        assertTrue(art.thumbUrl!!.contains("thumbnail"))
    }

    @Test
    fun `harvard open access flag drives rights and width variants`() {
        val art = harvardArtwork(MiniJson.parseObject(harvardJson)!!)!!
        assertEquals("harvard:299853", art.key)
        assertEquals(MuseumSourceId.HARVARD, art.source)
        assertEquals("Rembrandt van Rijn", art.artist)
        assertEquals(1630, art.year)
        assertEquals("Paintings", art.classification)
        assertEquals(RightsStatus.OPEN_ACCESS, art.rights)
        assertEquals("https://nrs.harvard.edu/urn-3:HUAM:12345?width=2400", art.imageUrl)
        assertEquals("https://nrs.harvard.edu/urn-3:HUAM:12345?width=400", art.thumbUrl)

        val restricted = harvardArtwork(
            MiniJson.parseObject(harvardJson.replace("\"imagepermissionlevel\": 0", "\"imagepermissionlevel\": 1"))!!
        )!!
        assertEquals(RightsStatus.RESTRICTED, restricted.rights)
        assertTrue(restricted.isApplyable)
    }

    @Test
    fun `new sources expose their own id namespace`() {
        assertEquals(MuseumSourceId.RIJKS, MuseumSourceId.fromKey("rijks"))
        assertEquals(MuseumSourceId.SMITHSONIAN, MuseumSourceId.fromKey("smithsonian"))
        assertEquals(MuseumSourceId.LOC, MuseumSourceId.fromKey("loc"))
        assertEquals(MuseumSourceId.EUROPEANA, MuseumSourceId.fromKey("europeana"))
        assertEquals(MuseumSourceId.HARVARD, MuseumSourceId.fromKey("harvard"))
        assertNotNull(MuseumSourceId.LOC.homeUrl)
    }
}
