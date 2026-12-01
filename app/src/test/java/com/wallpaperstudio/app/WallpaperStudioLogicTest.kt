package com.wallpaperstudio.app

import com.wallpaperstudio.app.domain.model.AutoChangeSettings
import com.wallpaperstudio.app.data.SampleArtwork
import com.wallpaperstudio.app.data.SampleWallpapers
import com.wallpaperstudio.app.domain.model.WallpaperItem
import com.wallpaperstudio.app.wallpaper.StaticWallpaperApplier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-JVM tests (no device needed) covering target-flag selection, the
 * auto-change model defaults, and sample catalog invariants.
 */
class WallpaperStudioLogicTest {

    @Test
    fun `both target selects home and lock`() {
        val outcome = StaticWallpaperApplier.Target.BOTH
        assertTrue(outcome.home)
        assertTrue(outcome.lock)
    }

    @Test
    fun `home target only selects home`() {
        val outcome = StaticWallpaperApplier.Target.HOME
        assertTrue(outcome.home)
        assertFalse(outcome.lock)
    }

    @Test
    fun `auto change settings have battery-friendly defaults`() {
        val s = AutoChangeSettings()
        assertFalse(s.enabled)
        assertTrue(s.pauseOnBatterySaver)
        assertFalse(s.wifiOnly)
        // default interval is daily
        assertEquals(24, s.intervalHours)
    }

    @Test
    fun `sample catalog has unique ids and is lazy-friendly`() {
        val ids = SampleWallpapers.catalog.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(SampleWallpapers.catalog.isNotEmpty())
    }

    @Test
    fun `live sample items are marked live`() {
        val live = SampleWallpapers.live()
        assertTrue(live.isNotEmpty())
        assertTrue(live.all { it.isLive })
    }

    @Test
    fun `every artwork carries a bundled image and honest source metadata`() {
        assertTrue(SampleArtwork.gallery.isNotEmpty())
        // Verified CC0 records with a museum source URL.
        assertTrue(SampleArtwork.gallery.all { it.isPublicDomainVerified })
        assertTrue(SampleArtwork.gallery.all { it.license.isNotBlank() && it.attribution.isNotBlank() })
        assertTrue(SampleArtwork.gallery.all { it.sourceUrl.startsWith("https://") })
        assertTrue(SampleArtwork.gallery.all { it.title.isNotBlank() && it.artist.isNotBlank() })
        // CC0 / public-domain artwork is apply-able to the home screen.
        assertTrue(SampleArtwork.gallery.all { it.availableForUse })
        // Stable ids and a distinct image per artwork.
        assertEquals(SampleArtwork.gallery.size, SampleArtwork.gallery.map { it.id }.toSet().size)
        assertEquals(SampleArtwork.gallery.size, SampleArtwork.gallery.map { it.imageUri }.toSet().size)
        assertTrue(SampleArtwork.gallery.all { SampleArtwork.byId(it.id) === it })
    }

    @Test
    fun `every artwork image reference resolves to a bundled file`() {
        val drawableDir = java.io.File("src/main/res/drawable-nodpi")
        assertTrue("drawable-nodpi missing at ${drawableDir.absolutePath}", drawableDir.isDirectory)
        SampleArtwork.gallery.forEach { art ->
            val ref = art.imageUri
            assertTrue("unexpected schema: $ref", ref.startsWith("res://drawable/"))
            val name = ref.removePrefix("res://drawable/")
            val candidates = listOf("jpg", "jpeg", "png", "webp")
                .map { java.io.File(drawableDir, "$name.$it") }
            assertTrue(
                "no bundled image for ${art.title} ($ref)",
                candidates.any { it.isFile && it.length() > 10_000 }
            )
        }
    }

    @Test
    fun `auto change defaults to museum photos`() {
        val s = AutoChangeSettings()
        assertEquals(com.wallpaperstudio.app.domain.model.AutoChangeSource.MUSEUM, s.source)
    }

    @Test
    fun `auto change source id is part of persisted settings`() {
        val s = AutoChangeSettings(sourceId = 42L)
        assertEquals(42L, s.sourceId)
        assertEquals(null, AutoChangeSettings().sourceId)
    }

    @Test
    fun `favorite toggle copies refresh the flag`() {
        // Verify the copy-with-favorite approach the catalog uses stays pure.
        val base = SampleWallpapers.catalog.first()
        val favorited = base.copy(isFavorite = true)
        assertTrue(favorited.isFavorite)
        assertFalse(base.isFavorite)
    }
}