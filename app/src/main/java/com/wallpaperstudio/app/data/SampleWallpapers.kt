package com.wallpaperstudio.app.data

import com.wallpaperstudio.app.domain.model.ContentOwnership
import com.wallpaperstudio.app.domain.model.WallpaperCategory
import com.wallpaperstudio.app.domain.model.WallpaperItem
import com.wallpaperstudio.app.domain.model.WallpaperType
import kotlinx.coroutines.flow.first

/**
 * Local sample catalog.
 *
 * Every entry now resolves to a real bundled JPEG in
 * `app/src/main/res/drawable-nodpi/` — no XML gradient stands in for a
 * photograph. The images are original, generated for this app (`APP_ORIGINAL`),
 * so there is no third-party licence to verify and no empty card: "Minimal Alan"
 * is a photographic minimal desert scene, not a blue-grey gradient.
 *
 * The two live effects carry a dedicated poster that depicts the actual effect
 * (drifting bioluminescent particles / pulsing gradient waves) instead of an
 * unrelated artwork thumbnail.
 */
object SampleWallpapers {

    private val all = listOf(
        WallpaperItem(
            id = 1, title = "Geceye Diagonal", type = WallpaperType.CLASSIC,
            uri = "res://drawable/wp_diagonal", width = 752, height = 1392,
            fileSizeBytes = 58_550, mimeType = "image/jpeg",
            category = WallpaperCategory.AMOLED, applyable = true
        ),
        WallpaperItem(
            id = 2, title = "Yansıyan Zirve", type = WallpaperType.CLASSIC,
            uri = "res://drawable/wp_peak", width = 752, height = 1392,
            fileSizeBytes = 79_085, mimeType = "image/jpeg",
            category = WallpaperCategory.NATURE, applyable = true
        ),
        WallpaperItem(
            id = 3, title = "Minimal Alan", type = WallpaperType.CLASSIC,
            uri = "res://drawable/wp_minimal", width = 752, height = 1392,
            fileSizeBytes = 43_719, mimeType = "image/jpeg",
            category = WallpaperCategory.MINIMAL, applyable = true
        ),
        WallpaperItem(
            id = 4, title = "Akışkan Ribbon", type = WallpaperType.CLASSIC,
            uri = "res://drawable/wp_ribbon", width = 752, height = 1392,
            fileSizeBytes = 48_316, mimeType = "image/jpeg",
            category = WallpaperCategory.ABSTRACT, applyable = true
        ),
        WallpaperItem(
            id = 5, title = "Derin Uzay", type = WallpaperType.CLASSIC,
            uri = "res://drawable/wp_space", width = 752, height = 1392,
            fileSizeBytes = 201_519, mimeType = "image/jpeg",
            category = WallpaperCategory.SPACE, applyable = true
        ),
        WallpaperItem(
            id = 6, title = "Cam Geometri", type = WallpaperType.CLASSIC,
            uri = "res://drawable/wp_geometry", width = 752, height = 1392,
            fileSizeBytes = 105_091, mimeType = "image/jpeg",
            category = WallpaperCategory.ARCHITECTURE, applyable = true
        ),
        WallpaperItem(
            id = 7, title = "Harika Bitki Örtüsü", type = WallpaperType.CLASSIC,
            uri = "res://drawable/wp_botanical", width = 752, height = 1392,
            fileSizeBytes = 199_173, mimeType = "image/jpeg",
            category = WallpaperCategory.ANIME, applyable = true
        ),
        WallpaperItem(
            id = 8, title = "Gece Pist", type = WallpaperType.CLASSIC,
            uri = "res://drawable/wp_track", width = 752, height = 1392,
            fileSizeBytes = 121_483, mimeType = "image/jpeg",
            category = WallpaperCategory.CARS, applyable = true
        ),
        // Live effects: rendered by the app's own Canvas engine. The thumbnail is a
        // poster of the effect itself, and there is no file to download.
        WallpaperItem(
            id = 9, title = "Biyolüminesans", type = WallpaperType.LIVE_EFFECT,
            uri = "effect://particle", thumbnailUri = "res://drawable/poster_particle",
            width = 1080, height = 2340,
            fileSizeBytes = 0, mimeType = "effect", category = WallpaperCategory.ABSTRACT,
            applyable = true, isLive = true, fps = 30, loop = true,
            ownership = ContentOwnership.APP_ORIGINAL
        ),
        WallpaperItem(
            id = 10, title = "Nabız Gradient", type = WallpaperType.LIVE_EFFECT,
            uri = "effect://gradient", thumbnailUri = "res://drawable/poster_gradient",
            width = 1080, height = 2340,
            fileSizeBytes = 0, mimeType = "effect", category = WallpaperCategory.ABSTRACT,
            applyable = true, isLive = true, fps = 30, loop = true,
            ownership = ContentOwnership.APP_ORIGINAL
        )
    )

    /** Items that can be rendered in explore/home. Live effects included. */
    val catalog: List<WallpaperItem> get() = all

    /**
     * Catalog of downloaded/offline items (reads persisted download rows).
     * Returns only items that were actually persisted to disk and are apply-able.
     */
    fun downloadedCatalog(db: com.wallpaperstudio.app.data.local.AppDatabase): List<WallpaperItem> {
        val persisted = kotlinx.coroutines.runBlocking {
            db.wallpaperDao().observeDownloaded().first()
        }
        return all.filter { item -> persisted.any { it.id == item.id } && item.applyable }
    }

    fun byId(id: Long): WallpaperItem? = all.firstOrNull { it.id == id }

    fun byCategory(category: WallpaperCategory): List<WallpaperItem> =
        if (category == WallpaperCategory.ALL) all else all.filter { it.category == category }

    fun live(): List<WallpaperItem> = all.filter { it.isLive }

    fun classic(): List<WallpaperItem> = all.filter { !it.isLive }

    val featured: List<WallpaperItem> = listOf(all[1], all[4], all[7], all[3])
    val recommended: List<WallpaperItem> = listOf(all[3], all[0], all[5], all[6])
}
