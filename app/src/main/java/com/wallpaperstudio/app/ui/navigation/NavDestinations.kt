package com.wallpaperstudio.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.ui.graphics.vector.ImageVector

/** App-level destinations, including the non-tab detail/gallery routes. */
enum class Destination(val route: String, val label: String) {
    HOME("home", "Ana Sayfa"),
    EXPLORE("explore", "Keşfet"),
    LIVE("live", "Canlı"),
    FAVORITES("favorites", "Favoriler"),
    PROFILE("profile", "Profil");

    companion object {
        val tabRoutes = entries.map { it.route }
    }
}

/** Bottom-tab icon mapping (one icon per tab). */
fun Destination.icon(): ImageVector = when (this) {
    Destination.HOME -> Icons.Rounded.Home
    Destination.EXPLORE -> Icons.Rounded.Search
    Destination.LIVE -> Icons.Rounded.VideoLibrary
    Destination.FAVORITES -> Icons.Rounded.FavoriteBorder
    Destination.PROFILE -> Icons.Rounded.Person
}

object Routes {
    /** detail/{wallpaperId} */
    const val DETAIL = "detail/{id}"
    fun detail(id: Long) = "detail/$id"

    /** gallery/{artworkId} - Daily Art artwork detail */
    const val ART = "art/{id}"
    fun art(id: Long) = "art/$id"

    /** daily art gallery (museum-style list) */
    const val GALLERY = "gallery"

    /** depth/3d preview */
    const val DEPTH = "depth"

    /** museum Open Access gallery */
    const val MUSEUM = "museum"

    /** museum/{source}/{sourceId} - one museum record */
    const val MUSEUM_ART = "museum/{source}/{sourceId}"
    fun museumArtwork(source: String, sourceId: String) =
        "museum/$source/${android.net.Uri.encode(sourceId)}"

    /** collections list + management */
    const val COLLECTIONS = "collections"

    /** collection detail /{id} */
    const val COLLECTION_DETAIL = "collection/{id}"
    fun collection(id: Long) = "collection/$id"

    /** Daily Wallpaper multi-source setup. */
    const val DAILY_WALLPAPER = "daily-wallpaper"

    /** Daily Live automatic motion rotation. */
    const val DAILY_LIVE = "daily-live"

    /** New Sources discovery, grouped by content type. */
    const val SOURCES = "sources"

    /** Profile → Settings → API Providers (list). */
    const val API_PROVIDERS = "api-providers"

    /** One provider's settings (key entry, test, removal). */
    const val API_PROVIDER = "api-providers/{provider}"
    fun apiProvider(key: String) = "api-providers/$key"

    /** Routes safe to use as a debug-only initial destination. */
    fun allRoutes(): Set<String> = setOf(
        Destination.HOME.route, Destination.EXPLORE.route, Destination.LIVE.route,
        Destination.FAVORITES.route, Destination.PROFILE.route,
        DAILY_WALLPAPER, DAILY_LIVE, SOURCES, API_PROVIDERS, MUSEUM,
        COLLECTIONS, GALLERY, DEPTH
    )
}