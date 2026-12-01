package com.wallpaperstudio.app

import com.wallpaperstudio.app.museum.MiniJson
import com.wallpaperstudio.app.museum.asObject
import com.wallpaperstudio.app.museum.articArtwork
import com.wallpaperstudio.app.museum.children
import org.junit.Assert.assertTrue
import org.junit.Test

class AICProbeTest {
    @Test
    fun `real artic payload maps records`() {
        val text = javaClass.classLoader!!.getResourceAsStream("artic_search_monet.json")!!
            .bufferedReader().readText()
        val root = MiniJson.parseObject(text)!!
        val items = root.children("data")
        val mapped = items.mapNotNull { it.asObject()?.let(::articArtwork) }
        println("items=${items.size} mapped=${mapped.size} first=${mapped.firstOrNull()?.title}")
        assertTrue(mapped.isNotEmpty())
    }
}
