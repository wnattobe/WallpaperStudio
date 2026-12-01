package com.wallpaperstudio.app

import com.wallpaperstudio.app.domain.model.AutoChangeSource
import com.wallpaperstudio.app.domain.model.DailyWallpaperConfig
import com.wallpaperstudio.app.domain.model.LegacyAutoSnapshot
import com.wallpaperstudio.app.domain.model.LocalRotationSource
import com.wallpaperstudio.app.domain.model.NewConfigSnapshot
import com.wallpaperstudio.app.domain.model.RotationFrequency
import com.wallpaperstudio.app.domain.model.RotationSettingsMigrator
import com.wallpaperstudio.app.worker.AutoChangeScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RotationMigrationTest {

    private fun legacy(source: AutoChangeSource = AutoChangeSource.MUSEUM) = LegacyAutoSnapshot(
        enabled = true,
        source = source,
        sourceId = 42L,
        intervalHours = 12,
        targetHome = true,
        targetLock = true,
        wifiOnly = true,
        pauseOnBatterySaver = false
    )

    private fun emptyNew(explicit: Set<String> = emptySet()) = NewConfigSnapshot(
        DailyWallpaperConfig(), explicit
    )

    @Test
    fun `legacy museum selection migrates to museum providers and categories`() {
        val result = RotationSettingsMigrator.migrate(legacy(), emptyNew())
        assertTrue(result.usedLegacy)
        assertTrue(result.config.enabled)
        assertEquals(RotationFrequency.EVERY_12, result.config.frequency)
        assertEquals(RotationSettingsMigrator.MUSEUM_CATEGORIES, result.config.categoryNames)
        val museumKeys = setOf(
            "met", "cleveland", "nga", "artic", "vam", "rijks", "smithsonian", "harvard", "europeana"
        )
        assertTrue(result.config.sourceKeys.isNotEmpty())
        assertTrue(result.config.sourceKeys.all { it in museumKeys })
        assertTrue(result.config.targetHome && result.config.targetLock)
        assertTrue(result.config.wifiOnly)
        assertFalse(result.config.mobileDataAllowed)
        assertFalse(result.config.pauseOnBatterySaver)
    }

    @Test
    fun `legacy local sources map to favorites collections downloads and bundled art`() {
        val favorites = RotationSettingsMigrator.migrate(legacy(AutoChangeSource.FAVORITES), emptyNew())
        assertEquals(setOf(LocalRotationSource.FAVORITES), favorites.config.localSourceKeys)
        assertTrue(favorites.config.sourceKeys.isEmpty())

        val collection = RotationSettingsMigrator.migrate(legacy(AutoChangeSource.COLLECTION), emptyNew())
        assertEquals(setOf(LocalRotationSource.collection(42L)), collection.config.localSourceKeys)

        val downloads = RotationSettingsMigrator.migrate(legacy(AutoChangeSource.DOWNLOADS), emptyNew())
        assertEquals(setOf(LocalRotationSource.DOWNLOADS), downloads.config.localSourceKeys)

        val art = RotationSettingsMigrator.migrate(legacy(AutoChangeSource.DAILY_ART), emptyNew())
        assertEquals(setOf(LocalRotationSource.DAILY_ART), art.config.localSourceKeys)
    }

    @Test
    fun `legacy daily art does not silently become museum providers`() {
        val result = RotationSettingsMigrator.migrate(legacy(AutoChangeSource.DAILY_ART), emptyNew())
        assertTrue(result.config.sourceKeys.isEmpty())
        assertTrue(result.config.localSourceKeys.contains(LocalRotationSource.DAILY_ART))
    }

    @Test
    fun `new detailed configuration is primary and conflicting legacy values lose`() {
        val newer = NewConfigSnapshot(
            DailyWallpaperConfig(
                enabled = false,
                sourceKeys = setOf("nga", "cleveland"),
                frequency = RotationFrequency.DAILY,
                wifiOnly = false,
                mobileDataAllowed = true,
                targetHome = true,
                targetLock = false,
                maxDownloadBytes = 50L * 1024 * 1024,
                maxResolution = 3840
            ),
            explicitKeys = setOf(
                RotationSettingsMigrator.KEY_ENABLED,
                RotationSettingsMigrator.KEY_SOURCES,
                RotationSettingsMigrator.KEY_FREQUENCY,
                RotationSettingsMigrator.KEY_WIFI,
                RotationSettingsMigrator.KEY_TARGET_HOME,
                RotationSettingsMigrator.KEY_TARGET_LOCK
            )
        )
        val result = RotationSettingsMigrator.migrate(legacy(), newer)
        assertEquals(setOf("nga", "cleveland"), result.config.sourceKeys)
        assertEquals(RotationFrequency.DAILY, result.config.frequency)
        assertFalse(result.config.enabled)
        assertFalse(result.config.targetLock)
        assertEquals(50L * 1024 * 1024, result.config.maxDownloadBytes)
        assertTrue(result.notes.any { it.contains("üstün tutuldu", true) })
    }

    @Test
    fun `missing new fields are filled from legacy without overwriting explicit ones`() {
        val newer = NewConfigSnapshot(
            DailyWallpaperConfig(sourceKeys = setOf("met"), maxResolution = 1920),
            explicitKeys = setOf(RotationSettingsMigrator.KEY_SOURCES)
        )
        val result = RotationSettingsMigrator.migrate(legacy(), newer)
        assertEquals(setOf("met"), result.config.sourceKeys)
        assertEquals(RotationFrequency.EVERY_12, result.config.frequency)
        assertTrue(result.config.wifiOnly)
        assertTrue(result.config.targetLock)
        assertEquals(1920, result.config.maxResolution)
    }

    @Test
    fun `migration is deterministic and never invents sources for empty input`() {
        val first = RotationSettingsMigrator.migrate(null, emptyNew())
        val second = RotationSettingsMigrator.migrate(null, emptyNew())
        assertEquals(first.config, second.config)
        assertFalse(first.config.enabled)
        assertFalse(first.config.hasSources)
        assertFalse(first.usedLegacy)

        val fromLegacy = RotationSettingsMigrator.migrate(legacy(), emptyNew())
        assertEquals(fromLegacy.config, RotationSettingsMigrator.migrate(legacy(), emptyNew()).config)
    }

    @Test
    fun `legacy collection without id is reported and not invented`() {
        val result = RotationSettingsMigrator.migrate(
            legacy(AutoChangeSource.COLLECTION).copy(sourceId = null), emptyNew()
        )
        assertTrue(result.config.localSourceKeys.isEmpty())
        assertTrue(result.notes.any { it.contains("koleksiyon", true) })
    }

    @Test
    fun `local source keys encode and decode collection ids`() {
        val key = LocalRotationSource.collection(123L)
        assertEquals(123L, LocalRotationSource.collectionId(key))
        assertTrue(LocalRotationSource.isLocal(key))
        assertEquals(null, LocalRotationSource.collectionId(LocalRotationSource.FAVORITES))
    }

    @Test
    fun `scheduler signature is stable for identical config and changes on relevant edits`() {
        val base = DailyWallpaperConfig(
            enabled = true,
            sourceKeys = setOf("met", "nga"),
            frequency = RotationFrequency.DAILY,
            wifiOnly = false
        )
        val same = base.copy(enabled = true, targetLock = true) // target is not a scheduling input
        assertEquals(AutoChangeScheduler.signature(base), AutoChangeScheduler.signature(same))

        assertFalse(
            AutoChangeScheduler.signature(base) ==
                AutoChangeScheduler.signature(base.copy(frequency = RotationFrequency.EVERY_6))
        )
        assertFalse(
            AutoChangeScheduler.signature(base) ==
                AutoChangeScheduler.signature(base.copy(wifiOnly = true))
        )
        assertFalse(
            AutoChangeScheduler.signature(base) ==
                AutoChangeScheduler.signature(base.copy(localSourceKeys = setOf(LocalRotationSource.FAVORITES)))
        )
        assertTrue(AutoChangeScheduler.signature(base).startsWith(AutoChangeScheduler.CONFIG_TAG_PREFIX))
    }
}
