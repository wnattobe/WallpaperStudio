package com.wallpaperstudio.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.wallpaperstudio.app.ui.navigation.Destination
import com.wallpaperstudio.app.ui.navigation.ViewModels
import com.wallpaperstudio.app.ui.navigation.icon
import com.wallpaperstudio.app.ui.navigation.Routes
import com.wallpaperstudio.app.ui.screens.ApiProviderDetailScreen
import com.wallpaperstudio.app.ui.screens.ApiProvidersScreen
import com.wallpaperstudio.app.ui.screens.ArtDetailScreen
import com.wallpaperstudio.app.ui.screens.CollectionDetailScreen
import com.wallpaperstudio.app.ui.screens.CollectionsScreen
import com.wallpaperstudio.app.ui.screens.DailyArtGalleryScreen
import com.wallpaperstudio.app.ui.screens.DailyLiveScreen
import com.wallpaperstudio.app.ui.screens.DailyWallpaperScreen
import com.wallpaperstudio.app.ui.screens.DepthPreviewScreen
import com.wallpaperstudio.app.ui.screens.ExploreScreen
import com.wallpaperstudio.app.ui.screens.FavoritesScreen
import com.wallpaperstudio.app.ui.screens.HomeScreen
import com.wallpaperstudio.app.ui.screens.LiveScreen
import com.wallpaperstudio.app.ui.screens.MuseumArtworkDetailScreen
import com.wallpaperstudio.app.ui.screens.MuseumGalleryScreen
import com.wallpaperstudio.app.ui.screens.ProfileScreen
import com.wallpaperstudio.app.ui.screens.SourcesScreen
import com.wallpaperstudio.app.ui.screens.WallpaperDetailScreen
import com.wallpaperstudio.app.ui.theme.AppColors
import com.wallpaperstudio.app.ui.theme.AppThemeEffects
import com.wallpaperstudio.app.ui.theme.LocalAppPalette
import com.wallpaperstudio.app.ui.theme.WallpaperStudioTheme

/**
 * Single-activity Compose app. Top-level Scaffold hosts the bottom navigation
 * (5 tabs); the NavHost renders each destination. Non-tab screens (detail,
 * gallery, collections, depth, auto-change) push onto the same graph.
 */
class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_QA_ROUTE = "qa_route"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // System bars are painted by WallpaperStudioTheme from the active palette.
        // Edge-to-edge transparency would let the live wallpaper bleed through the
        // navigation bar, which breaks pure-black and neon themes.
        setContent {
            val themeMode by ViewModels.settings().theme.collectAsState()
            WallpaperStudioTheme(themeMode = themeMode) {
                // Debug QA bridge: open a specific screen for screenshot verification.
                // The QA deep-link is a debug bridge only: an exported
                // activity in a release build must not accept internal
                // routes from arbitrary installed apps.
                AppRoot(
                    initialRoute = if (BuildConfig.DEBUG) {
                        intent.getStringExtra(EXTRA_QA_ROUTE)
                    } else {
                        null
                    }
                )
            }
        }
    }
}

private val topLevelTabs = listOf(
    Destination.HOME,
    Destination.EXPLORE,
    Destination.LIVE,
    Destination.FAVORITES,
    Destination.PROFILE
)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun AppRoot(initialRoute: String? = null) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isTab = currentRoute in Destination.tabRoutes
    val expandedWidth = LocalConfiguration.current.screenWidthDp >= 600

    Scaffold(
        bottomBar = {
            if (isTab && !expandedWidth) {
                BottomNavigationBar(navController = navController, currentRoute = currentRoute)
            }
        }
    ) { padding ->
        Row(Modifier.fillMaxSize().padding(padding)) {
            if (isTab && expandedWidth) {
                AdaptiveNavigationRail(navController, currentRoute)
            }
            NavHost(
                navController = navController,
                startDestination = initialRoute?.takeIf { it in Routes.allRoutes() }
                    ?: Destination.HOME.route,
                modifier = Modifier.weight(1f).fillMaxSize()
            ) {
            composable(Destination.HOME.route) {
                HomeScreen(
                    onSearch = { navController.navigate(Destination.EXPLORE.route) },
                    onOpenWallpaper = { navController.navigate(Routes.detail(it)) },
                    onMode = { navController.navigate(it) },
                    onSeeStory = { navController.navigate(Routes.art(it)) },
                    onOpenRotation = { navController.navigate(Routes.DAILY_WALLPAPER) },
                    onOpenMuseum = { navController.navigate(Routes.MUSEUM) },
                    onOpenMuseumArtwork = { source, sourceId ->
                        navController.navigate(Routes.museumArtwork(source.key, sourceId))
                    }
                )
            }
            composable(Destination.EXPLORE.route) {
                ExploreScreen(
                    onOpenWallpaper = { navController.navigate(Routes.detail(it)) },
                    onOpenMuseum = { navController.navigate(Routes.MUSEUM) }
                )
            }
            composable(Destination.LIVE.route) {
                LiveScreen()
            }
            composable(Destination.FAVORITES.route) {
                FavoritesScreen(
                    onOpenWallpaper = { navController.navigate(Routes.detail(it)) },
                    onOpenArt = { navController.navigate(Routes.art(it)) },
                    onOpenMuseumArtwork = { source, sourceId ->
                        navController.navigate(Routes.museumArtwork(source.key, sourceId))
                    },
                    onExplore = { navController.navigate(Destination.EXPLORE.route) }
                )
            }
            composable(Destination.PROFILE.route) {
                ProfileScreen(
                    onOpenRotation = { navController.navigate(Routes.DAILY_WALLPAPER) },
                    onOpenCollections = { navController.navigate(Routes.COLLECTIONS) },
                    onOpenApiProviders = { navController.navigate(Routes.API_PROVIDERS) },
                    onOpenDailyLive = { navController.navigate(Routes.DAILY_LIVE) },
                    onOpenSources = { navController.navigate(Routes.SOURCES) }
                )
            }
            composable(Routes.API_PROVIDERS) {
                ApiProvidersScreen(
                    onBack = { navController.popBackStack() },
                    onOpenProvider = { provider ->
                        navController.navigate(Routes.apiProvider(provider.key))
                    }
                )
            }
            composable(
                route = Routes.API_PROVIDER,
                arguments = listOf(navArgument("provider") { type = NavType.StringType })
            ) { entry ->
                ApiProviderDetailScreen(
                    providerKey = entry.arguments?.getString("provider").orEmpty(),
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                route = Routes.DETAIL,
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) { entry ->
                val id = entry.arguments?.getLong("id") ?: 0L
                WallpaperDetailScreen(
                    wallpaperId = id,
                    onBack = { navController.popBackStack() },
                    onOpenCollections = {
                        // Open the collection picker for adding.
                        navController.navigate(Routes.COLLECTIONS)
                    }
                )
            }
            composable(
                route = Routes.ART,
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) { entry ->
                val id = entry.arguments?.getLong("id") ?: 0L
                ArtDetailScreen(artId = id, onBack = { navController.popBackStack() })
            }
            composable(Routes.DEPTH) {
                DepthPreviewScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.GALLERY) {
                DailyArtGalleryScreen(
                    onOpenArt = { navController.navigate(Routes.art(it)) },
                    onOpenWallpaper = { navController.navigate(Routes.detail(it)) }
                )
            }
            composable(Routes.MUSEUM) {
                MuseumGalleryScreen(
                    onBack = { navController.popBackStack() },
                    onOpenArtwork = { source, sourceId ->
                        navController.navigate(Routes.museumArtwork(source.key, sourceId))
                    }
                )
            }
            composable(
                route = Routes.MUSEUM_ART,
                arguments = listOf(
                    navArgument("source") { type = NavType.StringType },
                    navArgument("sourceId") { type = NavType.StringType }
                )
            ) { entry ->
                MuseumArtworkDetailScreen(
                    sourceKey = entry.arguments?.getString("source").orEmpty(),
                    sourceId = entry.arguments?.getString("sourceId").orEmpty(),
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.DAILY_WALLPAPER) {
                DailyWallpaperScreen(
                    onBack = { navController.popBackStack() },
                    onOpenSources = { navController.navigate(Routes.SOURCES) }
                )
            }
            composable(Routes.DAILY_LIVE) {
                DailyLiveScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.SOURCES) {
                SourcesScreen(
                    onBack = { navController.popBackStack() },
                    onOpenProvider = { navController.navigate(Routes.apiProvider(it.key)) },
                    onOpenProviders = { navController.navigate(Routes.API_PROVIDERS) }
                )
            }
            composable(Routes.COLLECTIONS) {
                CollectionsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenCollection = { navController.navigate(Routes.collection(it)) }
                )
            }
            composable(
                route = Routes.COLLECTION_DETAIL,
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) { entry ->
                val id = entry.arguments?.getLong("id") ?: 0L
                CollectionDetailScreen(
                    collectionId = id,
                    onBack = { navController.popBackStack() },
                    onOpenWallpaper = { navController.navigate(Routes.detail(it)) },
                    onAddWallpaper = { }
                )
            }
            }
        }
    }
}

@Composable
private fun BottomNavigationBar(navController: NavHostController, currentRoute: String?) {
    val startRoute = navController.graph.findStartDestination().route
    val palette = LocalAppPalette.current
    // Opaque themed backing: edge-to-edge mode otherwise lets the live wallpaper
    // show through the translucent M3 navigation bar on dark themes.
    Box(Modifier.fillMaxWidth().background(palette.surface)) {
        NavigationBar(
            containerColor = palette.surface,
            contentColor = AppColors.onBackground,
            // No tonal overlay: dark themes must stay truly black/graphite
            // instead of being tinted by the accent colour (cyan in AMOLED).
            tonalElevation = 0.dp
        ) {
            topLevelTabs.forEach { tab ->
                NavigationBarItem(
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = palette.primary,
                        selectedTextColor = AppColors.onBackground,
                        unselectedIconColor = AppColors.onSurfaceVariant,
                        unselectedTextColor = AppColors.onSurfaceVariant,
                        indicatorColor = if (AppThemeEffects.isPureBlack) {
                            palette.surfaceVariant
                        } else {
                            palette.primary.copy(
                                alpha = if (AppThemeEffects.isNeon) 0.24f else 0.16f
                            )
                        }
                    ),
                    selected = currentRoute == tab.route,
                    onClick = {
                        navigateToTab(navController, tab, currentRoute, startRoute)
                    },
                    icon = { Icon(imageVector = tab.icon(), contentDescription = tab.label) },
                    label = { Text(if (tab == Destination.HOME) "Ana" else tab.label, maxLines = 1) },
                    alwaysShowLabel = true
                )
            }
        }
    }
}

@Composable
private fun AdaptiveNavigationRail(navController: NavHostController, currentRoute: String?) {
    val startRoute = navController.graph.findStartDestination().route
    val palette = LocalAppPalette.current
    NavigationRail(
        containerColor = palette.surface,
        contentColor = AppColors.onBackground
    ) {
        topLevelTabs.forEach { tab ->
            NavigationRailItem(
                selected = currentRoute == tab.route,
                onClick = { navigateToTab(navController, tab, currentRoute, startRoute) },
                icon = { Icon(imageVector = tab.icon(), contentDescription = tab.label) },
                label = { Text(tab.label) },
                alwaysShowLabel = true,
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = palette.primary,
                    selectedTextColor = AppColors.onBackground,
                    unselectedIconColor = AppColors.onSurfaceVariant,
                    unselectedTextColor = AppColors.onSurfaceVariant,
                    indicatorColor = if (AppThemeEffects.isPureBlack) {
                        palette.surfaceVariant
                    } else {
                        palette.primary.copy(alpha = if (AppThemeEffects.isNeon) 0.24f else 0.16f)
                    }
                )
            )
        }
    }
}

private fun navigateToTab(
    navController: NavHostController,
    tab: Destination,
    currentRoute: String?,
    startRoute: String?
) {
    if (currentRoute == tab.route) return
    navController.navigate(tab.route) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        // Keep the start tab from restoring a stack that ends on another tab.
        restoreState = tab.route != startRoute
    }
}
