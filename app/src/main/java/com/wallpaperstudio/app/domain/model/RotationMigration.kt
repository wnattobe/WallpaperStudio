package com.wallpaperstudio.app.domain.model

/**
 * Pure, JVM-testable one-time migration from the legacy auto-change settings
 * into the single canonical [DailyWallpaperConfig].
 *
 * No Android or DataStore types live here: the repository supplies snapshots and
 * persists the result. `explicitKeys` tells the migrator which new fields were
 * actually written by the user, so legacy values can only fill genuine gaps.
 */
data class LegacyAutoSnapshot(
    val enabled: Boolean,
    val source: AutoChangeSource,
    val sourceId: Long?,
    val intervalHours: Int,
    val targetHome: Boolean,
    val targetLock: Boolean,
    val wifiOnly: Boolean,
    val pauseOnBatterySaver: Boolean
)

data class NewConfigSnapshot(
    val config: DailyWallpaperConfig,
    /** DataStore preference names explicitly present for the new configuration. */
    val explicitKeys: Set<String>
)

data class RotationMigrationResult(
    val config: DailyWallpaperConfig,
    val notes: List<String>,
    val usedLegacy: Boolean,
    val changed: Boolean
)

object RotationSettingsMigrator {

    const val MIGRATION_KEY = "rotation_migrated_v1"

    const val KEY_ENABLED = "daily_enabled"
    const val KEY_SOURCES = "daily_sources"
    const val KEY_LOCAL_SOURCES = "daily_local_sources"
    const val KEY_CATEGORIES = "daily_categories"
    const val KEY_FREQUENCY = "daily_frequency_hours"
    const val KEY_WIFI = "daily_wifi_only"
    const val KEY_MOBILE = "daily_mobile_data"
    const val KEY_PAUSE = "daily_pause_battery"
    const val KEY_TARGET_HOME = "daily_target_home"
    const val KEY_TARGET_LOCK = "daily_target_lock"

    /** Museum subjects used when a legacy "Müze fotoğrafları" selection is imported. */
    val MUSEUM_CATEGORIES: Set<String> = setOf(
        "LANDSCAPE", "PORTRAIT", "STILL_LIFE", "RELIGIOUS", "JAPANESE",
        "ABSTRACT", "OTHER", "MUSEUM_ART"
    )

    fun legacyOnlineKeys(legacy: LegacyAutoSnapshot): Set<String> =
        if (legacy.source == AutoChangeSource.MUSEUM) {
            // Real museum collections only — never silently substitute nature
            // or community providers for a museum selection.
            MUSEUM_KEYS
        } else emptySet()

    fun legacyLocalKeys(legacy: LegacyAutoSnapshot): Set<String> = when (legacy.source) {
        AutoChangeSource.FAVORITES -> setOf(LocalRotationSource.FAVORITES)
        AutoChangeSource.DOWNLOADS -> setOf(LocalRotationSource.DOWNLOADS)
        AutoChangeSource.COLLECTION -> legacy.sourceId?.let {
            setOf(LocalRotationSource.collection(it))
        } ?: emptySet()
        // Bundled Daily Art is its own local source in the unified model.
        AutoChangeSource.DAILY_ART -> setOf(LocalRotationSource.DAILY_ART)
        AutoChangeSource.MUSEUM -> emptySet()
    }

    /**
     * Produces one explicit final configuration. When both generations contain
     * user data, the newer detailed configuration wins; legacy values are only
     * imported into fields the user never explicitly set in the new model.
     */
    fun migrate(legacy: LegacyAutoSnapshot?, newer: NewConfigSnapshot): RotationMigrationResult {
        val notes = mutableListOf<String>()
        var result = newer.config

        val newHasSources = newer.config.hasSources
        val newHasAnyPreference = newer.explicitKeys.isNotEmpty()
        val newUsable = newHasSources || newHasAnyPreference

        if (newUsable) {
            notes += "Yeni Günlük Duvar Kâğıdı yapılandırması birincil olarak korundu."
            if (legacy != null) {
                val local = legacyLocalKeys(legacy)
                if (local.isNotEmpty() && KEY_LOCAL_SOURCES !in newer.explicitKeys &&
                    result.localSourceKeys.isEmpty()
                ) {
                    result = result.copy(localSourceKeys = result.localSourceKeys + local)
                    notes += "Eski yerel kaynak eklendi: ${local.joinToString(", ") { LocalRotationSource.label(it) }}."
                }
                val online = legacyOnlineKeys(legacy)
                if (online.isNotEmpty() && KEY_SOURCES !in newer.explicitKeys && result.sourceKeys.isEmpty()) {
                    result = result.copy(sourceKeys = result.sourceKeys + online)
                    notes += "Eski müze kaynak havuzu eklendi."
                }
                if (KEY_FREQUENCY !in newer.explicitKeys) {
                    result = result.copy(frequency = RotationFrequency.fromHours(legacy.intervalHours))
                }
                if (KEY_WIFI !in newer.explicitKeys) {
                    result = result.copy(wifiOnly = legacy.wifiOnly, mobileDataAllowed = !legacy.wifiOnly)
                }
                if (KEY_PAUSE !in newer.explicitKeys) {
                    result = result.copy(pauseOnBatterySaver = legacy.pauseOnBatterySaver)
                }
                if (KEY_TARGET_HOME !in newer.explicitKeys && KEY_TARGET_LOCK !in newer.explicitKeys) {
                    result = result.copy(targetHome = legacy.targetHome, targetLock = legacy.targetLock)
                }
                if (KEY_ENABLED !in newer.explicitKeys) {
                    result = result.copy(enabled = legacy.enabled)
                }
                notes += conflictNote(legacy, result)
            }
        } else if (legacy != null) {
            result = result.copy(
                enabled = legacy.enabled,
                sourceKeys = if (KEY_SOURCES in newer.explicitKeys) result.sourceKeys else legacyOnlineKeys(legacy),
                localSourceKeys = if (KEY_LOCAL_SOURCES in newer.explicitKeys) {
                    result.localSourceKeys
                } else {
                    legacyLocalKeys(legacy)
                },
                categoryNames = if (KEY_CATEGORIES in newer.explicitKeys) {
                    result.categoryNames
                } else if (legacy.source == AutoChangeSource.MUSEUM) {
                    MUSEUM_CATEGORIES
                } else emptySet(),
                frequency = if (KEY_FREQUENCY in newer.explicitKeys) {
                    result.frequency
                } else {
                    RotationFrequency.fromHours(legacy.intervalHours)
                },
                wifiOnly = if (KEY_WIFI in newer.explicitKeys) result.wifiOnly else legacy.wifiOnly,
                mobileDataAllowed = if (KEY_MOBILE in newer.explicitKeys) {
                    result.mobileDataAllowed
                } else {
                    !legacy.wifiOnly
                },
                pauseOnBatterySaver = if (KEY_PAUSE in newer.explicitKeys) {
                    result.pauseOnBatterySaver
                } else {
                    legacy.pauseOnBatterySaver
                },
                targetHome = if (KEY_TARGET_HOME in newer.explicitKeys) {
                    result.targetHome
                } else {
                    legacy.targetHome
                },
                targetLock = if (KEY_TARGET_LOCK in newer.explicitKeys) {
                    result.targetLock
                } else {
                    legacy.targetLock
                }
            )
            notes += "Eski Otomatik Değiştirme ayarları tek yeni modele taşındı."
            if (legacy.source == AutoChangeSource.COLLECTION && legacy.sourceId == null) {
                notes += "Eski koleksiyon kimliği bulunamadığı için koleksiyon kaynağı eklenmedi."
            }
        } else {
            notes += "Eski ayar bulunamadı; varsayılan yapılandırma kullanıldı."
        }

        notes += "Tercih edilen saat ayarı kaldırıldı; WorkManager kesin saat garantisi vermez."
        notes += "Geçmiş ve son başarı kaydı (Room / RotationStatusStore) değiştirilmedi."

        return RotationMigrationResult(
            config = result,
            notes = notes,
            usedLegacy = legacy != null,
            changed = result != newer.config
        )
    }

    private fun conflictNote(legacy: LegacyAutoSnapshot, result: DailyWallpaperConfig): String {
        val conflicts = mutableListOf<String>()
        if (legacy.enabled && !result.enabled) conflicts += "otomatik değişim (yeni: kapalı)"
        if (legacy.targetLock && !result.targetLock) conflicts += "kilit ekranı hedefi (yeni: kapalı)"
        if (legacy.wifiOnly && !result.wifiOnly) conflicts += "Wi-Fi-only (yeni: kapalı)"
        return if (conflicts.isEmpty()) {
            "Eski ayarlarla çelişki yok."
        } else {
            "Çelişen tercihlerde yeni ayar üstün tutuldu: ${conflicts.joinToString(", ")}."
        }
    }

    private val MUSEUM_KEYS: Set<String> = setOf(
        "met", "cleveland", "nga", "artic", "vam", "rijks", "smithsonian", "harvard", "europeana"
    )
}
