package com.wallpaperstudio.app.domain.model

/** When an automatic rotation should run. WorkManager never guarantees exact time. */
enum class RotationFrequency(val hours: Int, val label: String) {
    DAILY(24, "Günlük"),
    EVERY_12(12, "12 saatte bir"),
    EVERY_6(6, "6 saatte bir"),
    WEEKLY(168, "Haftalık"),
    MANUAL(0, "Yalnızca elle");

    companion object {
        fun fromHours(hours: Int): RotationFrequency =
            entries.firstOrNull { it.hours == hours } ?: DAILY
    }
}

enum class RotationStrategy(val label: String) {
    RANDOM("Rastgele"),
    BALANCED("Dengeli sağlayıcı dağılımı"),
    CATEGORY("Kategoriye göre")
}

/**
 * Local (on-device) sources that participate in the same rotation as online
 * providers. Keys are persisted as strings so collections do not need a new
 * Room table and a deleted collection simply stops yielding candidates.
 */
object LocalRotationSource {
    const val FAVORITES = "local:favorites"
    const val DOWNLOADS = "local:downloads"
    const val DAILY_ART = "local:daily_art"
    private const val COLLECTION_PREFIX = "local:collection:"

    fun collection(id: Long): String = "$COLLECTION_PREFIX$id"

    fun isLocal(key: String): Boolean = key.startsWith("local:")

    fun collectionId(key: String): Long? =
        key.takeIf { it.startsWith(COLLECTION_PREFIX) }
            ?.removePrefix(COLLECTION_PREFIX)
            ?.toLongOrNull()

    fun label(key: String): String = when {
        key == FAVORITES -> "Favorilerim"
        key == DOWNLOADS -> "İndirilenler"
        key == DAILY_ART -> "Yerleşik Daily Art"
        collectionId(key) != null -> "Koleksiyon #${collectionId(key)}"
        else -> key
    }
}

/**
 * The one and only wallpaper-automation configuration. Both the worker and the
 * settings screen read this exact model; there is no second runtime settings
 * structure. Legacy AutoChangeSettings exists only for one-time migration.
 *
 * `sourceKeys` holds online provider ids; `localSourceKeys` holds the local
 * sources above. Category ids are names of [ArtCategory].
 */
data class DailyWallpaperConfig(
    val enabled: Boolean = false,
    val sourceKeys: Set<String> = emptySet(),
    val localSourceKeys: Set<String> = emptySet(),
    val categoryNames: Set<String> = emptySet(),
    val frequency: RotationFrequency = RotationFrequency.DAILY,
    val strategy: RotationStrategy = RotationStrategy.BALANCED,
    val wifiOnly: Boolean = false,
    val mobileDataAllowed: Boolean = true,
    val maxDownloadBytes: Long = 25L * 1024 * 1024,
    val maxResolution: Int = 3840,
    val pauseOnBatterySaver: Boolean = true,
    val targetHome: Boolean = true,
    val targetLock: Boolean = false
) {
    val hasSources: Boolean get() = sourceKeys.isNotEmpty() || localSourceKeys.isNotEmpty()
}

/** Separate static/motion preference so live rotation can be configured independently. */
data class DailyLiveConfig(
    val enabled: Boolean = false,
    val sourceKeys: Set<String> = setOf("wikimedia"),
    val frequency: RotationFrequency = RotationFrequency.DAILY,
    val includeEffects: Boolean = true,
    val includeUserVideos: Boolean = true,
    val mute: Boolean = true,
    val pauseOnBatterySaver: Boolean = true
)
