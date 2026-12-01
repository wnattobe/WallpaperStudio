package com.wallpaperstudio.app.domain.model

/**
 * The four curated experiences. Models are shared across data and UI; they map
 * 1:1 to the Room entities in [com.wallpaperstudio.app.data.local].
 */
enum class WallpaperType {
    CLASSIC,
    DAILY_ART,
    LIVE_VIDEO,
    LIVE_GIF,
    LIVE_EFFECT,
    DEPTH
}

enum class WallpaperCategory(val label: String) {
    AMOLED("AMOLED"),
    NATURE("Doğa"),
    MINIMAL("Minimal"),
    ABSTRACT("Abstract"),
    SPACE("Uzay"),
    ARCHITECTURE("Mimari"),
    ANIME("Anime"),
    CARS("Arabalar"),
    LANDSCAPES("Manzaralar"),
    ALL("Tümü");

    companion object {
        fun fromName(name: String?): WallpaperCategory =
            entries.firstOrNull { it.name == name } ?: ALL
    }
}

/**
 * What the item actually is, which decides the actions offered in the UI.
 * A live effect has no downloadable file and must never show a Download button;
 * a static image cannot be "previewed as an animation".
 */
enum class WallpaperContentType(val label: String) {
    STATIC_IMAGE("Statik görsel"),
    LIVE_PARTICLE_EFFECT("Canlı efekt (uygulama içi)"),
    LIVE_VIDEO("Video duvar kâğıdı"),
    DEPTH_PARALLAX("Derinlik / paralaks")
}

/** Where the content comes from — a rights/ownership statement, not a blocker. */
enum class ContentOwnership(val label: String) {
    APP_ORIGINAL("Wallpaper Studio özgün içeriği"),
    MUSEUM_OPEN_ACCESS("Müze açık erişim eseri"),
    USER_VIDEO("Kullanıcı videosu")
}

enum class LiveFilter(val label: String) {
    RECOMMENDED("Önerilen"),
    VIDEO("Video"),
    GIF("Animasyon"),
    PARTICLE("Parçacık"),
    GRADIENT("Gradient")
}

/**
 * A wallpaper item. Licensed artwork lives in [DailyArtwork]; a wallpaper may
 * optionally carry artwork metadata. A wallpaper is only apply-able when
 * [applyable] is true (licence verified / user-owned / bundled).
 *
 * Remote artwork is never marked public-domain unless verified.
 */
data class WallpaperItem(
    val id: Long = 0,
    val title: String,
    val type: WallpaperType,
    /** Local content:// or file:// URI, or a res:// drawable reference. */
    val uri: String,
    /** The actual URI used for the wallpaper apply step (falls back to [uri]). */
    val applyUri: String = uri,
    val thumbnailUri: String = uri,
    val width: Int,
    val height: Int,
    val fileSizeBytes: Long,
    val mimeType: String,
    val category: WallpaperCategory,
    val isFavorite: Boolean = false,
    val applyable: Boolean = true,
    val fps: Int = 0,
    val loop: Boolean = false,
    val isLive: Boolean = false,
    val resolutionLabel: String? = null,
    val sizeLabel: String? = null,
    val ownership: ContentOwnership = ContentOwnership.APP_ORIGINAL
) {
    /** Effective content type, derived from the type/URI when not set explicitly. */
    val contentType: WallpaperContentType
        get() = when {
            uri.startsWith("effect://") -> WallpaperContentType.LIVE_PARTICLE_EFFECT
            type == WallpaperType.LIVE_VIDEO -> WallpaperContentType.LIVE_VIDEO
            type == WallpaperType.DEPTH -> WallpaperContentType.DEPTH_PARALLAX
            isLive -> WallpaperContentType.LIVE_VIDEO
            else -> WallpaperContentType.STATIC_IMAGE
        }

    /** Rendered by the app's own Canvas engine: no file to download, no licence. */
    val isGeneratedEffect: Boolean
        get() = contentType == WallpaperContentType.LIVE_PARTICLE_EFFECT

    /** Only a real image file can be downloaded/shared. */
    val canDownload: Boolean
        get() = applyable && (contentType == WallpaperContentType.STATIC_IMAGE ||
            contentType == WallpaperContentType.DEPTH_PARALLAX)
}

/**
 * MIGRATION ONLY. The legacy auto-change settings shape is no longer read by the
 * worker, the scheduler, the rotation pipeline or any screen. It exists so an
 * older installation can be upgraded once into [DailyWallpaperConfig].
 */
data class AutoChangeSettings(
    val enabled: Boolean = false,
    val source: AutoChangeSource = AutoChangeSource.MUSEUM,
    val sourceId: Long? = null,
    val intervalHours: Int = 24,
    val preferredHour: Int = 9,
    val targetHome: Boolean = true,
    val targetLock: Boolean = false,
    val wifiOnly: Boolean = false,
    val pauseOnBatterySaver: Boolean = true
)

enum class AutoChangeSource(val label: String) {
    MUSEUM("Müze fotoğrafları"),
    DAILY_ART("Daily Art (müze)"),
    FAVORITES("Favoriler"),
    COLLECTION("Seçili koleksiyon"),
    DOWNLOADS("İndirilenler")
}

/**
 * Settings for a single live wallpaper instance.
 */
data class LiveWallpaperSettings(
    val loopEnabled: Boolean = true,
    val mute: Boolean = true,
    val motionIntensity: Float = 1f,
    val pauseOnBatterySaver: Boolean = true
)

enum class DownloadQuality(val label: String) {
    DATA_SAVER("Veri tasarrufu"),
    HIGH("Yüksek kalite"),
    ORIGINAL("Orijinal")
}

/** Selector grouping used by the unified theme picker. */
enum class ThemeGroup(val label: String) {
    DARK_MINIMAL("Dark & Minimal"),
    CYBER_HACKER("Cyber & Hacker"),
    NATURE_WARM("Nature & Warm"),
    LIGHT("Light")
}

/** Typography/component personality; one theme registry drives all of it. */
enum class ThemePersonality {
    STANDARD, AMOLED, NEON
}

/**
 * The seven selectable visual themes. Each one is a complete Material 3 palette
 * (see `paletteFor`), not a preview card: every screen reads these tokens.
 *
 * IDs are stable: AMOLED_PURE_BLACK and NEON_CYBER keep their IDs while their
 * display names are "Pure AMOLED Black" and "Neon Cyber", so existing
 * DataStore preferences remain valid. Old DARK/LIGHT/SYSTEM values and retired
 * theme ids are mapped on read without deleting user data.
 */
enum class ThemeMode(
    val label: String,
    val description: String,
    val group: ThemeGroup,
    val personality: ThemePersonality
) {
    MIDNIGHT_VIOLET(
        "Midnight Violet", "Koyu lacivert, mor ve camgöbeği vurgular",
        ThemeGroup.DARK_MINIMAL, ThemePersonality.STANDARD
    ),
    AMOLED_PURE_BLACK(
        "Pure AMOLED Black", "Gerçek siyah zemin, yüksek kontrast, minimum süs",
        ThemeGroup.DARK_MINIMAL, ThemePersonality.AMOLED
    ),
    OCEAN_BLUE(
        "Ocean Blue", "Derin okyanus mavisi ve aquamarin tonları",
        ThemeGroup.NATURE_WARM, ThemePersonality.STANDARD
    ),
    EMERALD_FOREST(
        "Emerald Forest", "Zümrüt yeşili ve sıcak altın vurgular",
        ThemeGroup.NATURE_WARM, ThemePersonality.STANDARD
    ),
    SUNSET_AMBER(
        "Sunset Amber", "Sıcak kehribar ve mercan tonları",
        ThemeGroup.NATURE_WARM, ThemePersonality.STANDARD
    ),
    LIGHT_GALLERY(
        "Light Gallery", "Açık galeri beyazı, yumuşak indigo vurgular",
        ThemeGroup.LIGHT, ThemePersonality.STANDARD
    ),
    NEON_CYBER(
        "Neon Cyber", "Siyah-grafit zemin, electric cyan ve neon magenta",
        ThemeGroup.CYBER_HACKER, ThemePersonality.NEON
    );

    val isDark: Boolean get() = this != LIGHT_GALLERY

    companion object {
        /** Maps legacy DARK/LIGHT/SYSTEM values; unchanged IDs keep working. */
        fun fromPersisted(value: String?): ThemeMode = when (value) {
            "DARK", "SYSTEM" -> MIDNIGHT_VIOLET
            "LIGHT" -> LIGHT_GALLERY
            // Retired themes from older builds must not break a saved preference.
            "RETRO_TERMINAL", "VIOLET_HACKER", "CYBER_INDUSTRIAL" -> MIDNIGHT_VIOLET
            else -> runCatching { valueOf(value.orEmpty()) }.getOrDefault(MIDNIGHT_VIOLET)
        }
    }
}

/**
 * Licensed artwork gallery item. The licence/attribution fields are required
 * and must be accurate; unverified items are never marked public domain.
 */
data class DailyArtwork(
    val id: Long = 0,
    val title: String,
    val artist: String,
    val year: String,
    val movement: String,
    val description: String,
    val imageUri: String,
    val sourceUrl: String,
    val license: String,
    val attribution: String,
    val isPublicDomainVerified: Boolean,
    /** False until verified => not downloadable / not apply-able. */
    val availableForUse: Boolean = false,
    val isFavorite: Boolean = false
)
