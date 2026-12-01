package com.wallpaperstudio.app

import com.wallpaperstudio.app.domain.model.MuseumSourceId
import com.wallpaperstudio.app.museum.MiniJson
import com.wallpaperstudio.app.museum.vamArtwork
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * V&A records arrive in two shapes (flattened search records and full object
 * records). Both must resolve to the same artwork, and the IIIF image url must be
 * the museum's own host.
 */
class VamMapperTest {

    private val searchRecord = """
        {"systemNumber":"O78906","accessionNumber":"T.654-1919",
         "_primaryTitle":"Bird and Anemone","_primaryDate":"1882",
         "_primaryMaker":{"name":"William Morris","association":"designers"},
         "_primaryImageId":"2006AM5679","objectType":"Furnishing fabric",
         "_images":{"_primary_thumbnail":"https://framemark.vam.ac.uk/collections/2006AM5679/full/!100,100/0/default.jpg"}}
    """.trimIndent()

    private val objectRecord = """
        {"systemNumber":"O78906","accessionNumber":"T.654-1919",
         "titles":[{"title":"Bird and Anemone","type":"manufacturer's title"}],
         "artistMakerPerson":[{"name":{"text":"William Morris"},"association":{"text":"designer"}}],
         "productionDates":[{"date":{"text":"1882","earliest":"1882-01-01","latest":"1882-12-31"}}],
         "materialsAndTechniques":"Block-printed cotton","images":["2006AM5679"],
         "objectType":"Furnishing fabric"}
    """.trimIndent()

    @Test
    fun `search record maps title maker date and iiif image`() {
        val art = vamArtwork(MiniJson.parseObject(searchRecord)!!)!!
        assertEquals("vam:O78906", art.key)
        assertEquals(MuseumSourceId.VAM, art.source)
        assertEquals("Bird and Anemone", art.title)
        assertEquals("William Morris", art.artist)
        assertEquals("1882", art.date)
        assertEquals(1882, art.year)
        assertTrue(art.imageUrl!!.startsWith("https://framemark.vam.ac.uk/collections/2006AM5679/"))
        assertTrue(art.isApplyable)
    }

    @Test
    fun `object record maps the same artwork`() {
        val art = vamArtwork(MiniJson.parseObject(objectRecord)!!)
        assertNotNull(art)
        assertEquals("Bird and Anemone", art!!.title)
        assertEquals("William Morris", art.artist)
        assertEquals("1882", art.date)
        assertTrue(art.thumbUrl!!.contains("!600,600"))
        assertEquals("vam:O78906", art.key)
    }

    @Test
    fun `html markup in museum metadata never reaches the UI`() {
        val html = searchRecord
            .replace("\"_primaryTitle\":\"Bird and Anemone\"",
                "\"_primaryTitle\":\"<div class=\\\"fn\\\"><div style=\\\"font-italic\\\">Bird &amp; Anemone</div></div>\"")
            .replace("\"name\":\"William Morris\"",
                "\"name\":\"<span class=\\\"fn\\\">William&nbsp;Morris</span>\"")
        val art = vamArtwork(MiniJson.parseObject(html)!!)!!
        assertEquals("Bird & Anemone", art.title)
        assertEquals("William Morris", art.artist)
        org.junit.Assert.assertFalse(art.title.contains("<"))
        org.junit.Assert.assertFalse(art.artist.contains("div"))
    }

    @Test
    fun `artist lifespan metadata is removed from the displayed name`() {
        val raw = searchRecord.replace(
            "\"name\":\"William Morris\"",
            "\"name\":\"William Morris (British, 1834-1896)\""
        )
        val art = vamArtwork(MiniJson.parseObject(raw)!!)!!
        assertEquals("William Morris", art.artist)
    }

    @Test
    fun `record without an image is rejected instead of shown empty`() {
        val noImage = searchRecord.replace("\"_primaryImageId\":\"2006AM5679\",", "")
            .replace(Regex("\"_images\":\\{[^}]*\\}"), "\"_images\":{}")
        assertEquals(null, vamArtwork(MiniJson.parseObject(noImage)!!))
    }
}
