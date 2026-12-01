package com.wallpaperstudio.app

import androidx.compose.ui.graphics.Color
import com.wallpaperstudio.app.domain.model.ThemeGroup
import com.wallpaperstudio.app.domain.model.ThemeMode
import com.wallpaperstudio.app.ui.theme.colorSchemeFor
import com.wallpaperstudio.app.ui.theme.paletteFor
import com.wallpaperstudio.app.ui.theme.shapesFor
import com.wallpaperstudio.app.ui.theme.typographyFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeRegistryTest {

    @Test
    fun `exactly seven complete themes are registered`() {
        assertEquals(7, ThemeMode.entries.size)
        assertEquals(
            listOf(
                "MIDNIGHT_VIOLET", "AMOLED_PURE_BLACK", "OCEAN_BLUE", "EMERALD_FOREST",
                "SUNSET_AMBER", "LIGHT_GALLERY", "NEON_CYBER"
            ),
            ThemeMode.entries.map { it.name }
        )
        ThemeMode.entries.forEach { mode ->
            val p = paletteFor(mode)
            assertEquals(mode, p.mode)
            assertTrue(mode.label.isNotBlank())
            assertTrue(mode.description.isNotBlank())
            assertTrue(mode.group in ThemeGroup.entries)
            assertEquals(mode != ThemeMode.LIGHT_GALLERY, p.isDark)
            assertNotEquals(p.primary, p.background)
            assertNotEquals(p.onBackground, p.surface)
            assertEquals(p.background, p.statusBar)
            assertEquals(p.background, p.navigationBar)
        }
        assertEquals(7, ThemeMode.entries.map { paletteFor(it).background }.toSet().size)
        assertEquals(7, ThemeMode.entries.map { paletteFor(it).primary }.toSet().size)
    }

    @Test
    fun `theme display names match the requested collection`() {
        assertEquals(
            listOf(
                "Midnight Violet", "Pure AMOLED Black", "Ocean Blue", "Emerald Forest",
                "Sunset Amber", "Light Gallery", "Neon Cyber"
            ),
            ThemeMode.entries.map { it.label }
        )
    }

    @Test
    fun `legacy theme ids and preferences stay valid`() {
        assertEquals(ThemeMode.MIDNIGHT_VIOLET, ThemeMode.fromPersisted("DARK"))
        assertEquals(ThemeMode.MIDNIGHT_VIOLET, ThemeMode.fromPersisted("SYSTEM"))
        assertEquals(ThemeMode.LIGHT_GALLERY, ThemeMode.fromPersisted("LIGHT"))
        assertEquals(ThemeMode.AMOLED_PURE_BLACK, ThemeMode.fromPersisted("AMOLED_PURE_BLACK"))
        assertEquals(ThemeMode.NEON_CYBER, ThemeMode.fromPersisted("NEON_CYBER"))
        // Retired themes must not break a saved preference.
        assertEquals(ThemeMode.MIDNIGHT_VIOLET, ThemeMode.fromPersisted("RETRO_TERMINAL"))
        assertEquals(ThemeMode.MIDNIGHT_VIOLET, ThemeMode.fromPersisted("VIOLET_HACKER"))
        assertEquals(ThemeMode.MIDNIGHT_VIOLET, ThemeMode.fromPersisted("CYBER_INDUSTRIAL"))
        assertEquals(ThemeMode.MIDNIGHT_VIOLET, ThemeMode.fromPersisted("NONSENSE"))
        assertEquals("Neon Cyber", ThemeMode.fromPersisted("NEON_CYBER").label)
        assertEquals("Pure AMOLED Black", ThemeMode.fromPersisted("AMOLED_PURE_BLACK").label)
    }

    @Test
    fun `pure amoled uses exact true black tokens`() {
        val p = paletteFor(ThemeMode.AMOLED_PURE_BLACK)
        assertEquals(Color(0xFF000000), p.background)
        assertEquals(Color(0xFF080808), p.surface)
        assertEquals(Color(0xFF121212), p.surfaceVariant)
        assertEquals(Color(0xFF121212), p.elevatedSurface)
        assertEquals(Color(0xFF222222), p.outline)
        assertEquals(Color(0xFF8B5CFF), p.primary)
        assertEquals(Color(0xFF00D4FF), p.secondary)
        assertEquals(Color(0xFFFFFFFF), p.onBackground)
        assertEquals(Color(0xFFA8A8B5), p.onSurfaceVariant)
        assertEquals(p.background, colorSchemeFor(p).background)
        assertTrue(p.isDark)
    }

    @Test
    fun `neon cyber is distinct from midnight violet with cyan magenta purple`() {
        val neon = paletteFor(ThemeMode.NEON_CYBER)
        val violet = paletteFor(ThemeMode.MIDNIGHT_VIOLET)
        assertEquals("Neon Cyber", ThemeMode.NEON_CYBER.label)
        assertEquals(Color(0xFF050508), neon.background)
        assertEquals(Color(0xFF0C0C12), neon.surface)
        assertEquals(Color(0xFF141420), neon.surfaceVariant)
        assertEquals(Color(0xFF00E5FF), neon.primary)
        assertEquals(Color(0xFFFF35B8), neon.secondary)
        assertEquals(Color(0xFF9B5CFF), neon.tertiary)
        assertEquals(Color(0xFFF5F1FF), neon.onBackground)
        assertEquals(Color(0xFFB9AFCF), neon.onSurfaceVariant)
        assertNotEquals(violet.background, neon.background)
        assertNotEquals(violet.surface, neon.surface)
        assertNotEquals(violet.primary, neon.primary)
        assertTrue(neon.isDark)
    }

    @Test
    fun `typography and shapes follow the theme personality`() {
        val neon = ThemeMode.NEON_CYBER
        val standard = ThemeMode.MIDNIGHT_VIOLET
        assertEquals(
            typographyFor(neon).titleMedium.fontFamily,
            typographyFor(neon).bodySmall.fontFamily
        )
        // Neon uses the technical typography: same system font, wider tracking.
        assertNotEquals(
            typographyFor(neon).titleMedium.letterSpacing,
            typographyFor(standard).titleMedium.letterSpacing
        )
        assertNotEquals(
            shapesFor(paletteFor(neon)).medium,
            shapesFor(paletteFor(standard)).medium
        )
    }
}
