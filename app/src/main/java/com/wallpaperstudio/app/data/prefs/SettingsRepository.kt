package com.wallpaperstudio.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.wallpaperstudio.app.domain.model.AutoChangeSource
import com.wallpaperstudio.app.domain.model.DailyLiveConfig
import com.wallpaperstudio.app.domain.model.DailyWallpaperConfig
import com.wallpaperstudio.app.domain.model.DownloadQuality
import com.wallpaperstudio.app.domain.model.LegacyAutoSnapshot
import com.wallpaperstudio.app.domain.model.LiveWallpaperSettings
import com.wallpaperstudio.app.domain.model.NewConfigSnapshot
import com.wallpaperstudio.app.domain.model.RotationFrequency
import com.wallpaperstudio.app.domain.model.RotationMigrationResult
import com.wallpaperstudio.app.domain.model.RotationSettingsMigrator
import com.wallpaperstudio.app.domain.model.RotationStrategy
import com.wallpaperstudio.app.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/**
 * Preferences repo: persisted user settings that must survive app restarts.
 * Auto-change and live settings live here (not Room), as required.
 */
class SettingsRepository(private val context: Context) {

    private object Keys {
        val AUTO_ENABLED = booleanPreferencesKey("auto_enabled")
        val AUTO_SOURCE = stringPreferencesKey("auto_source")
        val AUTO_SOURCE_ID = longPreferencesKey("auto_source_id")
        val AUTO_INTERVAL_HOURS = intPreferencesKey("auto_interval_hours")
        val AUTO_PREFERRED_HOUR = intPreferencesKey("auto_preferred_hour")
        val AUTO_TARGET_HOME = booleanPreferencesKey("auto_target_home")
        val AUTO_TARGET_LOCK = booleanPreferencesKey("auto_target_lock")
        val AUTO_WIFI_ONLY = booleanPreferencesKey("auto_wifi_only")
        val AUTO_PAUSE_BATTERY = booleanPreferencesKey("auto_pause_battery")

        val LIVE_LOOP = booleanPreferencesKey("live_loop")
        val LIVE_MUTE = booleanPreferencesKey("live_mute")
        val LIVE_MOTION_INTENSITY = intPreferencesKey("live_motion_intensity")
        val LIVE_PAUSE_BATTERY = booleanPreferencesKey("live_pause_battery")

        val DOWNLOAD_QUALITY = stringPreferencesKey("download_quality")
        val THEME = stringPreferencesKey("theme")
        val DEFAULT_TARGET_HOME = booleanPreferencesKey("default_target_home")
        val DEFAULT_TARGET_LOCK = booleanPreferencesKey("default_target_lock")
        val CACHE_BYTES = longPreferencesKey("cache_bytes")

        val ROTATION_MIGRATED = booleanPreferencesKey(RotationSettingsMigrator.MIGRATION_KEY)
        val MIGRATION_NOTES = stringPreferencesKey("rotation_migration_notes")

        val DAILY_ENABLED = booleanPreferencesKey("daily_enabled")
        val DAILY_SOURCES = stringPreferencesKey("daily_sources")
        val DAILY_LOCAL_SOURCES = stringPreferencesKey("daily_local_sources")
        val DAILY_CATEGORIES = stringPreferencesKey("daily_categories")
        val DAILY_FREQUENCY_HOURS = intPreferencesKey("daily_frequency_hours")
        val DAILY_STRATEGY = stringPreferencesKey("daily_strategy")
        val DAILY_WIFI_ONLY = booleanPreferencesKey("daily_wifi_only")
        val DAILY_MOBILE_DATA = booleanPreferencesKey("daily_mobile_data")
        val DAILY_MAX_BYTES = longPreferencesKey("daily_max_bytes")
        val DAILY_MAX_RES = intPreferencesKey("daily_max_res")
        val DAILY_PAUSE_BATTERY = booleanPreferencesKey("daily_pause_battery")
        val DAILY_TARGET_HOME = booleanPreferencesKey("daily_target_home")
        val DAILY_TARGET_LOCK = booleanPreferencesKey("daily_target_lock")

        val LIVE_DAILY_ENABLED = booleanPreferencesKey("live_daily_enabled")
        val LIVE_DAILY_SOURCES = stringPreferencesKey("live_daily_sources")
        val LIVE_DAILY_FREQUENCY = intPreferencesKey("live_daily_frequency")
        val LIVE_DAILY_EFFECTS = booleanPreferencesKey("live_daily_effects")
        val LIVE_DAILY_USER = booleanPreferencesKey("live_daily_user")
        val LIVE_DAILY_PAUSE = booleanPreferencesKey("live_daily_pause")
    }

    /** Migration notes from the one-time upgrade, shown in the unified screen. */
    val migrationNotes: Flow<String> = context.dataStore.data.map { p ->
        p[Keys.MIGRATION_NOTES].orEmpty()
    }

    /**
     * One-time, idempotent upgrade of legacy settings into the canonical model.
     * Writes happen in a single DataStore transaction, so a crash cannot leave
     * half-migrated preferences. Room history and credentials are never touched.
     */
    suspend fun migrateRotation(): RotationMigrationResult {
        val prefs = context.dataStore.data.first()
        if (prefs[Keys.ROTATION_MIGRATED] == true) {
            return RotationMigrationResult(dailyFrom(prefs), emptyList(), false, false)
        }
        val result = RotationSettingsMigrator.migrate(legacyFrom(prefs), newFrom(prefs))
        context.dataStore.edit { p ->
            writeDaily(p, result.config)
            p[Keys.ROTATION_MIGRATED] = true
            p[Keys.MIGRATION_NOTES] = result.notes.joinToString("\n")
        }
        return result
    }

    private fun legacyFrom(p: Preferences): LegacyAutoSnapshot? {
        val hasLegacy = listOf(
            Keys.AUTO_ENABLED, Keys.AUTO_SOURCE, Keys.AUTO_SOURCE_ID,
            Keys.AUTO_INTERVAL_HOURS, Keys.AUTO_TARGET_HOME, Keys.AUTO_TARGET_LOCK,
            Keys.AUTO_WIFI_ONLY, Keys.AUTO_PAUSE_BATTERY
        ).any { it in p }
        if (!hasLegacy) return null
        return LegacyAutoSnapshot(
            enabled = p[Keys.AUTO_ENABLED] ?: false,
            source = runCatching { AutoChangeSource.valueOf(p[Keys.AUTO_SOURCE] ?: "") }
                .getOrDefault(AutoChangeSource.MUSEUM),
            sourceId = p[Keys.AUTO_SOURCE_ID],
            intervalHours = p[Keys.AUTO_INTERVAL_HOURS] ?: 24,
            targetHome = p[Keys.AUTO_TARGET_HOME] ?: true,
            targetLock = p[Keys.AUTO_TARGET_LOCK] ?: false,
            wifiOnly = p[Keys.AUTO_WIFI_ONLY] ?: false,
            pauseOnBatterySaver = p[Keys.AUTO_PAUSE_BATTERY] ?: true
        )
    }

    private fun newFrom(p: Preferences): NewConfigSnapshot {
        val explicit = mutableSetOf<String>()
        fun mark(key: androidx.datastore.preferences.core.Preferences.Key<*>, name: String) {
            if (key in p) explicit += name
        }
        mark(Keys.DAILY_ENABLED, RotationSettingsMigrator.KEY_ENABLED)
        mark(Keys.DAILY_SOURCES, RotationSettingsMigrator.KEY_SOURCES)
        mark(Keys.DAILY_LOCAL_SOURCES, RotationSettingsMigrator.KEY_LOCAL_SOURCES)
        mark(Keys.DAILY_CATEGORIES, RotationSettingsMigrator.KEY_CATEGORIES)
        mark(Keys.DAILY_FREQUENCY_HOURS, RotationSettingsMigrator.KEY_FREQUENCY)
        mark(Keys.DAILY_WIFI_ONLY, RotationSettingsMigrator.KEY_WIFI)
        mark(Keys.DAILY_MOBILE_DATA, RotationSettingsMigrator.KEY_MOBILE)
        mark(Keys.DAILY_PAUSE_BATTERY, RotationSettingsMigrator.KEY_PAUSE)
        mark(Keys.DAILY_TARGET_HOME, RotationSettingsMigrator.KEY_TARGET_HOME)
        mark(Keys.DAILY_TARGET_LOCK, RotationSettingsMigrator.KEY_TARGET_LOCK)
        return NewConfigSnapshot(dailyFrom(p), explicit)
    }

    val live: Flow<LiveWallpaperSettings> = context.dataStore.data.map { p ->
        LiveWallpaperSettings(
            loopEnabled = p[Keys.LIVE_LOOP] ?: true,
            mute = p[Keys.LIVE_MUTE] ?: true,
            motionIntensity = (p[Keys.LIVE_MOTION_INTENSITY] ?: 100) / 100f,
            pauseOnBatterySaver = p[Keys.LIVE_PAUSE_BATTERY] ?: true
        )
    }

    val downloadQuality: Flow<DownloadQuality> = context.dataStore.data.map { p ->
        runCatching { DownloadQuality.valueOf(p[Keys.DOWNLOAD_QUALITY] ?: "") }
            .getOrDefault(DownloadQuality.HIGH)
    }

    val theme: Flow<ThemeMode> = context.dataStore.data.map { p ->
        // Legacy DARK/LIGHT/SYSTEM values are mapped onto the seven-palette set;
        // the stored preference itself is never cleared.
        ThemeMode.fromPersisted(p[Keys.THEME])
    }

    val cacheBytes: Flow<Long> = context.dataStore.data.map { p -> p[Keys.CACHE_BYTES] ?: 0L }

    val dailyWallpaper: Flow<DailyWallpaperConfig> = context.dataStore.data.map { dailyFrom(it) }

    private fun dailyFrom(p: Preferences): DailyWallpaperConfig = DailyWallpaperConfig(
        enabled = p[Keys.DAILY_ENABLED] ?: false,
        sourceKeys = csvToSet(p[Keys.DAILY_SOURCES]),
        localSourceKeys = csvToSet(p[Keys.DAILY_LOCAL_SOURCES]),
        categoryNames = csvToSet(p[Keys.DAILY_CATEGORIES]),
        frequency = RotationFrequency.fromHours(p[Keys.DAILY_FREQUENCY_HOURS] ?: 24),
        strategy = runCatching {
            RotationStrategy.valueOf(p[Keys.DAILY_STRATEGY] ?: "")
        }.getOrDefault(RotationStrategy.BALANCED),
        wifiOnly = p[Keys.DAILY_WIFI_ONLY] ?: false,
        mobileDataAllowed = p[Keys.DAILY_MOBILE_DATA] ?: true,
        maxDownloadBytes = p[Keys.DAILY_MAX_BYTES] ?: 25L * 1024 * 1024,
        maxResolution = p[Keys.DAILY_MAX_RES] ?: 3840,
        pauseOnBatterySaver = p[Keys.DAILY_PAUSE_BATTERY] ?: true,
        targetHome = p[Keys.DAILY_TARGET_HOME] ?: true,
        targetLock = p[Keys.DAILY_TARGET_LOCK] ?: false
    )

    val dailyLive: Flow<DailyLiveConfig> = context.dataStore.data.map { liveFrom(it) }

    private fun liveFrom(p: Preferences): DailyLiveConfig =
        DailyLiveConfig(
            enabled = p[Keys.LIVE_DAILY_ENABLED] ?: false,
            sourceKeys = if (Keys.LIVE_DAILY_SOURCES in p) csvToSet(p[Keys.LIVE_DAILY_SOURCES]) else setOf("wikimedia"),
            frequency = RotationFrequency.fromHours(p[Keys.LIVE_DAILY_FREQUENCY] ?: 24),
            includeEffects = p[Keys.LIVE_DAILY_EFFECTS] ?: true,
            includeUserVideos = p[Keys.LIVE_DAILY_USER] ?: true,
            mute = p[Keys.LIVE_MUTE] ?: true,
            pauseOnBatterySaver = p[Keys.LIVE_DAILY_PAUSE] ?: true
        )

    suspend fun setDailyWallpaper(c: DailyWallpaperConfig) {
        context.dataStore.edit { writeDaily(it, c) }
    }

    /** Apply each UI edit to persisted state, never a lagging StateFlow snapshot. */
    suspend fun updateDailyWallpaper(block: (DailyWallpaperConfig) -> DailyWallpaperConfig) {
        context.dataStore.edit { p -> writeDaily(p, block(dailyFrom(p))) }
    }

    suspend fun rotationNextPage(source: String): Int =
        context.dataStore.data.first()[intPreferencesKey("rotation_next_page_v1_$source")] ?: 0

    suspend fun setRotationNextPage(source: String, page: Int) {
        context.dataStore.edit { it[intPreferencesKey("rotation_next_page_v1_$source")] = page }
    }

    private fun writeDaily(p: androidx.datastore.preferences.core.MutablePreferences, c: DailyWallpaperConfig) {
        p[Keys.DAILY_ENABLED] = c.enabled
        p[Keys.DAILY_SOURCES] = setToCsv(c.sourceKeys)
        p[Keys.DAILY_LOCAL_SOURCES] = setToCsv(c.localSourceKeys)
        p[Keys.DAILY_CATEGORIES] = setToCsv(c.categoryNames)
        p[Keys.DAILY_FREQUENCY_HOURS] = c.frequency.hours
        p[Keys.DAILY_STRATEGY] = c.strategy.name
        p[Keys.DAILY_WIFI_ONLY] = c.wifiOnly
        p[Keys.DAILY_MOBILE_DATA] = c.mobileDataAllowed
        p[Keys.DAILY_MAX_BYTES] = c.maxDownloadBytes
        p[Keys.DAILY_MAX_RES] = c.maxResolution
        p[Keys.DAILY_PAUSE_BATTERY] = c.pauseOnBatterySaver
        p[Keys.DAILY_TARGET_HOME] = c.targetHome
        p[Keys.DAILY_TARGET_LOCK] = c.targetLock
    }

    suspend fun setDailyLive(c: DailyLiveConfig) {
        context.dataStore.edit { p ->
            p[Keys.LIVE_DAILY_ENABLED] = c.enabled
            p[Keys.LIVE_DAILY_SOURCES] = setToCsv(c.sourceKeys)
            p[Keys.LIVE_DAILY_FREQUENCY] = c.frequency.hours
            p[Keys.LIVE_DAILY_EFFECTS] = c.includeEffects
            p[Keys.LIVE_DAILY_USER] = c.includeUserVideos
            p[Keys.LIVE_DAILY_PAUSE] = c.pauseOnBatterySaver
            p[Keys.LIVE_MUTE] = c.mute
        }
    }

    suspend fun updateDailyLive(block: (DailyLiveConfig) -> DailyLiveConfig) {
        // DataStore serializes this read/modify/write with all other preferences edits.
        context.dataStore.edit { p ->
            val c = block(liveFrom(p))
            p[Keys.LIVE_DAILY_ENABLED] = c.enabled
            p[Keys.LIVE_DAILY_SOURCES] = setToCsv(c.sourceKeys)
            p[Keys.LIVE_DAILY_FREQUENCY] = c.frequency.hours
            p[Keys.LIVE_DAILY_EFFECTS] = c.includeEffects
            p[Keys.LIVE_DAILY_USER] = c.includeUserVideos
            p[Keys.LIVE_DAILY_PAUSE] = c.pauseOnBatterySaver
            p[Keys.LIVE_MUTE] = c.mute
        }
    }

    suspend fun setLive(s: LiveWallpaperSettings) {
        context.dataStore.edit { p ->
            p[Keys.LIVE_LOOP] = s.loopEnabled
            p[Keys.LIVE_MUTE] = s.mute
            p[Keys.LIVE_MOTION_INTENSITY] = (s.motionIntensity * 100).toInt()
            p[Keys.LIVE_PAUSE_BATTERY] = s.pauseOnBatterySaver
        }
    }

    suspend fun setDownloadQuality(q: DownloadQuality) {
        context.dataStore.edit { p -> p[Keys.DOWNLOAD_QUALITY] = q.name }
    }

    suspend fun setTheme(mode: ThemeMode) {
        context.dataStore.edit { p -> p[Keys.THEME] = mode.name }
    }

    suspend fun setDefaultTarget(home: Boolean, lock: Boolean) {
        context.dataStore.edit { p ->
            p[Keys.DEFAULT_TARGET_HOME] = home
            p[Keys.DEFAULT_TARGET_LOCK] = lock
        }
    }

    suspend fun updateCacheBytes(bytes: Long) {
        context.dataStore.edit { p -> p[Keys.CACHE_BYTES] = bytes }
    }

    private fun setToCsv(values: Set<String>): String = values.joinToString(",")

    private fun csvToSet(value: String?): Set<String> = value
        ?.split(',')
        ?.map { it.trim() }
        ?.filter { it.isNotEmpty() }
        ?.toSet()
        ?: emptySet()
}
