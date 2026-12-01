# 05 — Kod Kesitleri

Aşağıdaki kesitler kaynak dosyalardan **birebir** kopyalanmıştır; değiştirilmemiştir.
Her kesit `dosya — satır A–B — neden` biçiminde etiketlenmiştir.
Gizli değer içeren dosyalar (`local.properties`, gerçek API anahtarları, cihaz verileri) pakete alınmamıştır.

## app/build.gradle.kts — satır 1–103 — Bağımlılıklar, SDK seviyeleri ve debug QA receiver placeholder'ı.

```kotlin
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.kapt")
}

android {
    namespace = "com.wallpaperstudio.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.wallpaperstudio.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        manifestPlaceholders["qaReceiverExported"] = "false"

        // Provider API keys are NOT build-time constants: they are entered in
        // Profile → Settings → API Providers and stored Keystore-encrypted at
        // runtime (see credentials/EncryptedApiKeyStorage.kt).
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        debug {
            // Debug-only QA bridge for physical-device automation.
            manifestPlaceholders["qaReceiverExported"] = "true"
        }
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.splashscreen)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    kapt(libs.androidx.room.compiler)

    implementation(libs.androidx.datastore.preferences)

    implementation(libs.androidx.work.runtime.ktx)

    implementation(libs.coil.compose)

    implementation(libs.media3.exoplayer)
    implementation(libs.media3.ui)

    debugImplementation(libs.androidx.ui.tooling)

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
}


kapt {
    correctErrorTypes = true
}
```

## gradle/libs.versions.toml — satır 1–40 — Sürüm kataloğu; harici inceleyici bağımlılık sürümlerini görmeden yargılayamaz.

```toml
[versions]
agp = "8.7.2"
kotlin = "1.9.24"
ksp = "1.9.24-1.0.20"
coreKtx = "1.13.1"
lifecycle = "2.8.4"
activityCompose = "1.9.1"
composeBom = "2024.06.00"
navigationCompose = "2.7.7"
room = "2.6.1"
datastore = "1.1.1"
workmanager = "2.9.0"
coil = "2.6.0"
media3 = "1.3.1"
coroutines = "1.8.1"
coreSplashscreen = "1.0.1"
junit = "4.13.2"

[libraries]
androidx-core-ktx = { group = "androidx.core", name = "core-ktx", version.ref = "coreKtx" }
androidx-lifecycle-runtime-ktx = { group = "androidx.lifecycle", name = "lifecycle-runtime-ktx", version.ref = "lifecycle" }
androidx-lifecycle-runtime-compose = { group = "androidx.lifecycle", name = "lifecycle-runtime-compose", version.ref = "lifecycle" }
androidx-lifecycle-viewmodel-compose = { group = "androidx.lifecycle", name = "lifecycle-viewmodel-compose", version.ref = "lifecycle" }
androidx-activity-compose = { group = "androidx.activity", name = "activity-compose", version.ref = "activityCompose" }
androidx-compose-bom = { group = "androidx.compose", name = "compose-bom", version.ref = "composeBom" }
androidx-ui = { group = "androidx.compose.ui", name = "ui" }
androidx-ui-graphics = { group = "androidx.compose.ui", name = "ui-graphics" }
androidx-ui-tooling = { group = "androidx.compose.ui", name = "ui-tooling" }
androidx-ui-tooling-preview = { group = "androidx.compose.ui", name = "ui-tooling-preview" }
androidx-material3 = { group = "androidx.compose.material3", name = "material3" }
androidx-material-icons-extended = { group = "androidx.compose.material", name = "material-icons-extended" }
androidx-navigation-compose = { group = "androidx.navigation", name = "navigation-compose", version.ref = "navigationCompose" }
androidx-room-runtime = { group = "androidx.room", name = "room-runtime", version.ref = "room" }
androidx-room-ktx = { group = "androidx.room", name = "room-ktx", version.ref = "room" }
androidx-room-compiler = { group = "androidx.room", name = "room-compiler", version.ref = "room" }
androidx-datastore-preferences = { group = "androidx.datastore", name = "datastore-preferences", version.ref = "datastore" }
androidx-work-runtime-ktx = { group = "androidx.work", name = "work-runtime-ktx", version.ref = "workmanager" }
androidx-core-splashscreen = { group = "androidx.core", name = "core-splashscreen", version.ref = "coreSplashscreen" }
coil-compose = { group = "io.coil-kt", name = "coil-compose", version.ref = "coil" }
media3-exoplayer = { group = "androidx.media3", name = "media3-exoplayer", version.ref = "media3" }
```

## app/src/main/AndroidManifest.xml — satır 1–81 — İzinler ve dört giriş noktası: Activity, QA receiver, FileProvider, WallpaperService.

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">

    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
    <!-- Wallpaper service requires SET_WALLPAPER for live wallpaper installation. -->
    <uses-permission android:name="android.permission.SET_WALLPAPER" />
    <uses-permission
        android:name="android.permission.READ_MEDIA_VIDEO"
        tools:targetApi="33" />
    <uses-permission
        android:name="android.permission.READ_EXTERNAL_STORAGE"
        android:maxSdkVersion="32"
        tools:ignore="ScopedStorage" />

    <!-- Motion sensors for 3D/parallax; no runtime permission required. -->
    <uses-feature
        android:name="android.hardware.sensor.accelerometer"
        android:required="false" />
    <uses-feature
        android:name="android.hardware.sensor.gyroscope"
        android:required="false" />

    <application
        android:name=".WallpaperStudioApp"
        android:allowBackup="true"
        android:dataExtractionRules="@xml/data_extraction_rules"
        android:fullBackupContent="@xml/backup_rules"
        android:icon="@mipmap/ic_launcher"
        android:label="@string/app_name"
        android:roundIcon="@mipmap/ic_launcher_round"
        android:supportsRtl="true"
        android:theme="@style/Theme.WallpaperStudio"
        tools:targetApi="31">

        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:theme="@style/Theme.WallpaperStudio">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

        <receiver
            android:name=".QaTestReceiver"
            android:exported="${qaReceiverExported}" />

        <provider
            android:name="androidx.core.content.FileProvider"
            android:authorities="${applicationId}.fileprovider"
            android:exported="false"
            android:grantUriPermissions="true">
            <meta-data
                android:name="android.support.FILE_PROVIDER_PATHS"
                android:resource="@xml/file_paths" />
        </provider>

        <!--
            Live wallpaper service. ROI_configuration is not used so users can
            only reach the system picker/preview; installation always requires
            the system's explicit user confirmation.
        -->
        <service
            android:name=".live.LiveWallpaperService"
            android:exported="true"
            android:label="@string/live_wallpaper_label"
            android:permission="android.permission.BIND_WALLPAPER">
            <intent-filter>
                <action android:name="android.service.wallpaper.WallpaperService" />
            </intent-filter>
            <meta-data
                android:name="android.service.wallpaper"
                android:resource="@xml/live_wallpaper_metadata" />
        </service>

    </application>

</manifest>
```

## app/src/main/java/com/wallpaperstudio/app/WallpaperStudioApp.kt — satır 1–54 — Application giriş noktası, servis locator ve başlangıç migrasyon/scheduler akışı.

```kotlin
package com.wallpaperstudio.app

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.wallpaperstudio.app.data.FavoritesRepository
import com.wallpaperstudio.app.data.prefs.SettingsRepository
import com.wallpaperstudio.app.museum.MuseumGraph
import com.wallpaperstudio.app.museum.MuseumImageHeaders
import com.wallpaperstudio.app.museum.UrlFetcher
import com.wallpaperstudio.app.worker.AutoChangeScheduler
import com.wallpaperstudio.app.worker.DailyLiveScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Application-level service locator so repositories are created once and shared.
 * Kept intentionally simple (no DI framework) to match a small, dependency-light
 * MVVM setup.
 */
class WallpaperStudioApp : Application(), ImageLoaderFactory {

    val settingsRepository: SettingsRepository by lazy { SettingsRepository(this) }
    val favoritesRepository: FavoritesRepository by lazy { FavoritesRepository(this) }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        app = this
        // Runtime API credentials (Keystore-encrypted) must be available before
        // any screen asks the museum graph for its providers.
        MuseumGraph.init(this)
        // One-time, idempotent upgrade into the canonical configuration must
        // finish BEFORE the single scheduler reads it. WorkManager is left alone
        // when the resulting signature is unchanged.
        appScope.launch {
            val migration = settingsRepository.migrateRotation()
            if (migration.changed || migration.usedLegacy) {
                android.util.Log.i("RotationMigration", migration.notes.joinToString(" | "))
            }
            AutoChangeScheduler.sync(this@WallpaperStudioApp)
        }
        appScope.launch { DailyLiveScheduler.sync(this@WallpaperStudioApp) }
    }
```

## app/src/main/java/com/wallpaperstudio/app/WallpaperStudioApp.kt — satır 65–108 — Paylaşılan Coil ImageLoader, bellek/disk cache sınırları ve başlık interceptor'u.

```kotlin
    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .crossfade(true)
        .okHttpClient {
            OkHttpClient.Builder()
                .addInterceptor(MuseumImageHeaderInterceptor())
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(40, TimeUnit.SECONDS)
                .build()
        }
        // Bound the decoded-bitmap cache. Coil's default is 25% of the app heap;
        // on a 512 MB-heap device that is ~128 MB of full-screen thumbnails held
        // live in GPU/native memory even after the grids are left. A fixed 64 MB
        // budget still keeps the visible pages warm while letting a long museum
        // scroll release the off-screen rows (the disk cache still serves them
        // instantly on scroll-back).
        .memoryCache {
            MemoryCache.Builder(this)
                .maxSizeBytes((Runtime.getRuntime().maxMemory() / 8L)
                    .coerceIn(32L * 1024 * 1024, 64L * 1024 * 1024)
                    .toInt())
                .build()
        }
        .diskCache {
            DiskCache.Builder()
                .directory(File(cacheDir, "image_cache"))
                .maxSizeBytes(adaptedDiskCacheBytes())
                .build()
        }
        .build()

    /**
     * Disk thumbnails stay well under the free space of even a nearly full phone,
     * so browsing never fills the user's storage. 250 MB is enough for several
     * thousand thumbnails and keeps the offline-browse behaviour intact.
     */
    private fun adaptedDiskCacheBytes(): Long {
        val free = try {
            cacheDir.usableSpace
        } catch (e: Exception) {
            Long.MAX_VALUE
        }
        val preferred = 250L * 1024 * 1024
        val floor = 64L * 1024 * 1024
        return minOf(preferred, maxOf(floor, free / 10)).coerceAtLeast(floor)
```

## app/src/main/java/com/wallpaperstudio/app/MainActivity.kt — satır 58–85 — Compose setContent, tema ve QA rota extra'sı.

```kotlin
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
                AppRoot(initialRoute = intent.getStringExtra(EXTRA_QA_ROUTE))
            }
        }
    }
}
```

## app/src/main/java/com/wallpaperstudio/app/MainActivity.kt — satır 95–138 — AppRoot, NavHost ve ilk rota seçimi.

```kotlin
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun AppRoot(initialRoute: String? = null) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isTab = currentRoute in Destination.entries.map { it.route }

    Scaffold(
        bottomBar = {
            if (isTab) {
                BottomNavigationBar(navController = navController, currentRoute = currentRoute)
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = initialRoute?.takeIf { it in Routes.allRoutes() }
                ?: Destination.HOME.route,
            modifier = Modifier.padding(padding)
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
```

## app/src/main/java/com/wallpaperstudio/app/MainActivity.kt — satır 139–230 — Kalan tüm composable rotalar ve argüman tanımları.

```kotlin
                FavoritesScreen(
                    onOpenWallpaper = { navController.navigate(Routes.detail(it)) },
                    onOpenArt = { navController.navigate(Routes.art(it)) },
                    onOpenMuseumArtwork = { source, sourceId ->
                        navController.navigate(Routes.museumArtwork(source.key, sourceId))
                    }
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
```

## app/src/main/java/com/wallpaperstudio/app/MainActivity.kt — satır 262–305 — Alt navigasyonun tema token'larıyla boyanması.

```kotlin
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
                        if (currentRoute == tab.route) return@NavigationBarItem
                        navController.navigate(tab.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            // The start destination must never restore a previously saved
                            // back stack: after a few tab switches that saved stack can end
                            // on another tab, which made the Home tab open Live instead.
                            // Other tabs keep their own saved state (scroll position).
                            restoreState = tab.route != startRoute
                        }
                    },
```

## app/src/main/java/com/wallpaperstudio/app/ui/navigation/NavDestinations.kt — satır 1–86 — Uygulamanın tüm rota sabitleri ve sekme tanımları.

```kotlin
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
```

## app/src/main/java/com/wallpaperstudio/app/QaTestReceiver.kt — satır 26–41 — Debug-only QA köprüsünün release build'de devre dışı kalması.

```kotlin
/**
 * Debug-only QA bridge. Lets automation exercise real repository / platform
 * paths on a physical device even when a launcher or another test runner keeps
 * stealing foreground focus. All actions are inert in release builds.
 */
class QaTestReceiver : BroadcastReceiver() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        if (!BuildConfig.DEBUG) return
        val action = intent.action ?: return
        val pending = goAsync()
        scope.launch {
            try {
                when (action) {
```

## app/src/main/java/com/wallpaperstudio/app/QaTestReceiver.kt — satır 283–323 — Duvar kâğıdı kimliği, hedef denemesi ve üretim rotasyon çağrısı.

```kotlin
                    ACTION_WALLPAPER_IDS -> {
                        val wm = android.app.WallpaperManager.getInstance(context)
                        Log.i(
                            TAG,
                            "wallpaper_ids home=${wm.getWallpaperId(android.app.WallpaperManager.FLAG_SYSTEM)} " +
                                "lock=${wm.getWallpaperId(android.app.WallpaperManager.FLAG_LOCK)}"
                        )
                    }
                    ACTION_TARGET_PROBE -> {
                        val target = when (intent.getStringExtra(EXTRA_TARGET_MODE)) {
                            "BOTH" -> com.wallpaperstudio.app.wallpaper.StaticWallpaperApplier.Target.BOTH
                            "LOCK" -> com.wallpaperstudio.app.wallpaper.StaticWallpaperApplier.Target.LOCK
                            else -> com.wallpaperstudio.app.wallpaper.StaticWallpaperApplier.Target.HOME
                        }
                        val color = intent.getIntExtra(EXTRA_COLOR, 0xFFFF0000.toInt())
                        val bitmap = android.graphics.Bitmap.createBitmap(
                            240, 240, android.graphics.Bitmap.Config.ARGB_8888
                        )
                        bitmap.eraseColor(color)
                        val applied = com.wallpaperstudio.app.wallpaper.StaticWallpaperApplier(context)
                            .apply(bitmap, target)
                        bitmap.recycle()
                        val wm = android.app.WallpaperManager.getInstance(context)
                        Log.i(
                            TAG,
                            "target_probe target=${target.name} result=$applied " +
                                "homeId=${wm.getWallpaperId(android.app.WallpaperManager.FLAG_SYSTEM)} " +
                                "lockId=${wm.getWallpaperId(android.app.WallpaperManager.FLAG_LOCK)}"
                        )
                    }
                    ACTION_ROTATION_RUN -> {
                        // Calls the production pipeline with the saved target.
                        val result = com.wallpaperstudio.app.wallpaper.DailyWallpaperRepository(context)
                            .rotate()
                        Log.i(
                            TAG,
                            "rotation_run ok=${result.ok} stage=${result.stage} " +
                                "provider=${result.providerId} item=${result.itemId} " +
                                "target=${result.target} msg=${result.message}"
                        )
                    }
```

## app/src/main/java/com/wallpaperstudio/app/QaTestReceiver.kt — satır 438–467 — QA broadcast action ve extra sabitleri (güvenlik yüzeyi).

```kotlin
        const val ACTION_PROVIDER_FETCH = "com.wallpaperstudio.app.QA_PROVIDER_FETCH"
        const val ACTION_MOTION_FETCH = "com.wallpaperstudio.app.QA_MOTION_FETCH"
        const val ACTION_DECODE_CHECK = "com.wallpaperstudio.app.QA_DECODE_CHECK"
        const val ACTION_DAILY_CONFIGURE = "com.wallpaperstudio.app.QA_DAILY_CONFIGURE"
        const val ACTION_HISTORY_DUMP = "com.wallpaperstudio.app.QA_HISTORY_DUMP"
        const val ACTION_ROTATION_DIAGNOSE = "com.wallpaperstudio.app.QA_ROTATION_DIAGNOSE"
        const val ACTION_ROTATION_SETUP = "com.wallpaperstudio.app.QA_ROTATION_SETUP"
        const val ACTION_ROTATION_RUN = "com.wallpaperstudio.app.QA_ROTATION_RUN"
        const val ACTION_PERIODIC_PROBE = "com.wallpaperstudio.app.QA_PERIODIC_PROBE"
        const val EXTRA_SOURCES = "sources"
        const val EXTRA_CATEGORIES = "categories"
        const val EXTRA_STRATEGY = "strategy"
        const val EXTRA_WIFI_ONLY = "wifiOnly"
        const val EXTRA_MOBILE = "mobile"
        const val EXTRA_MAX_BYTES = "maxBytes"
        const val ACTION_WALLPAPER_IDS = "com.wallpaperstudio.app.QA_WALLPAPER_IDS"
        const val ACTION_TARGET_PROBE = "com.wallpaperstudio.app.QA_TARGET_PROBE"
        const val EXTRA_TARGET_MODE = "target_mode"
        const val EXTRA_TARGET_HOME = "targetHome"
        const val EXTRA_TARGET_LOCK = "targetLock"
        const val EXTRA_LOCAL_SOURCES = "localSources"
        const val EXTRA_COLOR = "color"
        const val EXTRA_PROVIDER = "provider"
        const val EXTRA_KEY = "key"
        const val EXTRA_ID = "id"
        const val EXTRA_WALLPAPER_ID = "wallpaperId"
        const val EXTRA_NAME = "name"
        const val EXTRA_TARGET = "target"
        const val EXTRA_ENABLED = "enabled"
        const val EXTRA_INTERVAL = "interval"
```

## app/src/main/java/com/wallpaperstudio/app/domain/model/Models.kt — satır 1–80 — WallpaperItem, içerik tipi ve sahiplik modelleri.

```kotlin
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
```

## app/src/main/java/com/wallpaperstudio/app/domain/model/Models.kt — satır 150–221 — Yedi temalı ThemeMode registry ve eski değer dönüşümü.

```kotlin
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
```

## app/src/main/java/com/wallpaperstudio/app/domain/model/MuseumArtwork.kt — satır 1–57 — Sağlayıcı kimlikleri ve hak durumu modeli.

```kotlin
package com.wallpaperstudio.app.domain.model

/**
 * The four museum Open Access providers integrated into the app. Every provider
 * has its own native metadata shape; all of them are mapped into the single
 * [MuseumArtwork] model below.
 */
enum class MuseumSourceId(
    val key: String,
    val label: String,
    val shortLabel: String,
    val homeUrl: String
) {
    MET("met", "The Metropolitan Museum of Art", "The Met", "https://www.metmuseum.org"),
    CLEVELAND("cleveland", "Cleveland Museum of Art", "Cleveland", "https://www.clevelandart.org"),
    NGA("nga", "National Gallery of Art", "NGA", "https://www.nga.gov"),
    ARTIC("artic", "Art Institute of Chicago", "Art Institute", "https://www.artic.edu"),

    VAM("vam", "Victoria and Albert Museum", "V&A", "https://www.vam.ac.uk"),
    RIJKS("rijks", "Rijksmuseum", "Rijksmuseum", "https://www.rijksmuseum.nl"),
    SMITHSONIAN("smithsonian", "Smithsonian Open Access", "Smithsonian", "https://www.si.edu"),
    HARVARD("harvard", "Harvard Art Museums", "Harvard", "https://www.harvardartmuseums.org"),
    EUROPEANA("europeana", "Europeana", "Europeana", "https://www.europeana.eu"),

    /** Photography and space collections (not museums). */
    LOC("loc", "Library of Congress", "LoC", "https://www.loc.gov"),

    /** Supplementary image sources (not museums): searched for artwork images. */
    WIKIMEDIA("wikimedia", "Wikimedia Commons", "Wikimedia", "https://commons.wikimedia.org"),
    OPENVERSE("openverse", "Openverse", "Openverse", "https://openverse.org"),

    // --- Content expansion: non-art image providers ------------------------
    NPS("nps", "National Park Service", "NPS", "https://www.nps.gov"),
    USGS("usgs", "USGS", "USGS", "https://www.usgs.gov"),
    NOAA("noaa", "NOAA", "NOAA", "https://www.noaa.gov"),
    FLICKR("flickr", "Flickr Creative Commons", "Flickr", "https://www.flickr.com"),
    WALLHAVEN("wallhaven", "Wallhaven", "Wallhaven", "https://wallhaven.cc");

    companion object {
        fun fromKey(key: String?): MuseumSourceId? = entries.firstOrNull { it.key == key }
    }
}

/**
 * Rights of a single museum record, taken from what the museum API itself says.
 * Nothing here is inferred from the artist or the age of the work: when the API
 * does not state an open licence the record is [RESTRICTED] or [UNKNOWN].
 */
enum class RightsStatus(val label: String) {
    OPEN_ACCESS("Açık erişim (kamu malı)"),
    CC0("CC0"),
    RESTRICTED("Telif korumalı / yalnızca görüntüleme"),
    UNKNOWN("Lisans bilgisi yok");

    /** True when the museum publishes the image for free reuse. */
    val isFreeToReuse: Boolean get() = this == OPEN_ACCESS || this == CC0
}
```

## app/src/main/java/com/wallpaperstudio/app/domain/model/MuseumArtwork.kt — satır 145–230 — İçerik sınıflandırması ve birleşik eser modeli.

```kotlin
            all.contains("japan") || all.contains("ukiyo") -> ArtCategory.JAPANESE
            titleText.contains("portrait") || titleText.contains("self-portrait") -> ArtCategory.PORTRAIT
            all.contains("still life") -> ArtCategory.STILL_LIFE
            all.contains("abstract") -> ArtCategory.ABSTRACT
            titleText.contains("landscape") || titleText.contains("view of") ||
                titleText.contains("view of") || titleText.contains("mountain") ||
                titleText.contains("river") || titleText.contains("sea") ||
                titleText.contains("forest") || titleText.contains("garden") ||
                titleText.contains("harbor") || titleText.contains("beach") -> ArtCategory.LANDSCAPE
            all.contains("madonna") || all.contains("virgin") || all.contains("saint") ||
                all.contains("christ") || all.contains("annunciation") ||
                all.contains("adoration") -> ArtCategory.RELIGIOUS
            all.contains("ocean") || all.contains("underwater") || all.contains("coral") ||
                all.contains("whale") || all.contains("reef") || all.contains("marine") ->
                ArtCategory.OCEAN
            all.contains("bird") || all.contains("eagle") || all.contains("butterfly") ||
                all.contains("insect") -> ArtCategory.BIRDS
            all.contains("flower") || all.contains("orchid") || all.contains("bloom") ->
                ArtCategory.FLOWERS
            all.contains("wildlife") || all.contains("animal") || all.contains("mammal") ->
                ArtCategory.WILDLIFE
            all.contains("planet") || all.contains("galaxy") || all.contains("nebula") ||
                all.contains("rocket") -> ArtCategory.SPACE
            all.contains("city") || all.contains("street") || all.contains("urban") ->
                ArtCategory.CITIES
            all.contains("car") || all.contains("automobile") || all.contains("vehicle") ->
                ArtCategory.AUTOMOTIVE
            all.contains("macro") -> ArtCategory.MACRO
            all.contains("hdri") || all.contains("3d") || all.contains("texture") ->
                ArtCategory.THREE_D
            all.contains("forest") || all.contains("waterfall") || all.contains("mountain") ||
                all.contains("park") -> ArtCategory.NATURE
            else -> ArtCategory.OTHER
        }
    }
}

/**
 * One artwork from one museum, mapped into a common shape.
 *
 * [key] is the stable internal identifier (`<museum>:<museum id>`) and is what
 * the UI, favorites and the image cache use. [sourceId] is the museum's own
 * identifier so the original record can always be reopened. Missing metadata is
 * left empty rather than invented.
 */
data class MuseumArtwork(
    val key: String,
    val sourceId: String,
    val source: MuseumSourceId,
    val title: String,
    val artist: String,
    val date: String,
    val medium: String,
    val dimensions: String,
    val department: String,
    val thumbUrl: String?,
    val imageUrl: String?,
    val sourceUrl: String,
    val rights: RightsStatus,
    val license: String,
    val attribution: String,
    /** Catalog year (negative = BCE) when the provider exposes a numeric date. */
    val year: Int? = null,
    val culture: String? = null,
    val classification: String? = null
) {
    /** Approximate period bucket used by the browse filters. */
    val period: ArtPeriod get() = ArtClassifier.period(year, date)

    /** Approximate subject bucket used by the browse filters. */
    val category: ArtCategory
        get() = ArtClassifier.category(title, medium, department, culture, classification)

    /** The source did hand us an image reference for this record. */
    val hasImage: Boolean get() = !imageLargeOrThumb().isNullOrBlank()

    /** The URL used for a download: the full image when known, else the thumb. */
    fun imageLargeOrThumb(): String? = imageUrl ?: thumbUrl

    /**
     * URL used for on-screen display.
     *
     * IIIF catalogs often point at the archival master (`/full/full/`): the Art
     * Institute's `The Bedroom` is 12614×9875 px, which cannot be decoded into a
     * bitmap on a phone and failed with a blank hero image even though the
     * thumbnail loaded. On-screen we ask the IIIF server for a 1600 px render;
```

## app/src/main/java/com/wallpaperstudio/app/domain/model/DailyRotation.kt — satır 1–87 — Tek otomasyon yapılandırması, yerel kaynaklar ve stratejiler.

```kotlin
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
```

## app/src/main/java/com/wallpaperstudio/app/domain/model/RotationMigration.kt — satır 1–88 — Eski ayarlardan tek modele tek seferlik geçişin saf modeli.

```kotlin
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
```

## app/src/main/java/com/wallpaperstudio/app/data/local/Entities.kt — satır 1–91 — Altı Room tablosunun alanları ve tipleri.

```kotlin
package com.wallpaperstudio.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Favorite wallpaper (Room-persisted across restarts). */
@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val wallpaperId: Long,
    val addedAt: Long = System.currentTimeMillis()
)

/** A user-created collection. */
@Entity(tableName = "collections")
data class CollectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

/** Maps wallpapers (by wallpaper id) into a collection. */
@Entity(
    tableName = "collection_wallpapers",
    primaryKeys = ["collectionId", "wallpaperId"]
)
data class CollectionWallpaperEntity(
    val collectionId: Long,
    val wallpaperId: Long,
    val addedAt: Long = System.currentTimeMillis()
)

/**
 * A favorited museum artwork. The full display metadata is copied into the row
 * so the favorites screen renders offline, without a museum API round trip.
 */
@Entity(tableName = "museum_favorites")
data class MuseumFavoriteEntity(
    @PrimaryKey val key: String,
    val source: String,
    val sourceId: String,
    val title: String,
    val artist: String,
    val date: String,
    val medium: String,
    val dimensions: String,
    val department: String,
    val thumbUrl: String?,
    val imageUrl: String?,
    val sourceUrl: String,
    val license: String,
    val attribution: String,
    val rights: String,
    val year: Int?,
    val addedAt: Long = System.currentTimeMillis()
)

/**
 * Cached wallpaper metadata for downloaded/user-imported items so they render
 * offline. The actual bytes live in app storage; this row tracks the file.
 */
/**
 * Rotation history. Tracks what was selected and when it was actually applied,
 * plus a content hash so 30-day duplicate prevention works across providers.
 */
@Entity(tableName = "rotation_history")
data class RotationHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val contentType: String,
    val providerId: String,
    val remoteItemId: String,
    val contentHash: String,
    /** Category of the selected item, used by category-based rotation. */
    val category: String = "",
    val selectedAt: Long = System.currentTimeMillis(),
    val appliedAt: Long? = null
)

@Entity(tableName = "wallpapers")
data class WallpaperEntity(
    @PrimaryKey val id: Long,
    val title: String,
    val type: String,
    val uri: String,
    val thumbnailUri: String,
    val width: Int,
    val height: Int,
    val fileSizeBytes: Long,
    val mimeType: String,
    val category: String,
    val isDownloaded: Boolean = false
)
```

## app/src/main/java/com/wallpaperstudio/app/data/local/AppDatabase.kt — satır 1–85 — Veritabanı sürümü, DAO'lar ve 1→4 migrasyonları.

```kotlin
package com.wallpaperstudio.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        FavoriteEntity::class,
        CollectionEntity::class,
        CollectionWallpaperEntity::class,
        WallpaperEntity::class,
        MuseumFavoriteEntity::class,
        RotationHistoryEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun favoriteDao(): FavoriteDao
    abstract fun collectionDao(): CollectionDao
    abstract fun collectionWallpaperDao(): CollectionWallpaperDao
    abstract fun wallpaperDao(): WallpaperDao
    abstract fun museumFavoriteDao(): MuseumFavoriteDao
    abstract fun rotationHistoryDao(): RotationHistoryDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        /**
         * v2 adds the museum favorites table. Existing favorites, collections and
         * downloads are preserved; nothing is dropped or recreated.
         */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `museum_favorites` (" +
                        "`key` TEXT NOT NULL, `source` TEXT NOT NULL, `sourceId` TEXT NOT NULL, " +
                        "`title` TEXT NOT NULL, `artist` TEXT NOT NULL, `date` TEXT NOT NULL, " +
                        "`medium` TEXT NOT NULL, `dimensions` TEXT NOT NULL, " +
                        "`department` TEXT NOT NULL, `thumbUrl` TEXT, `imageUrl` TEXT, " +
                        "`sourceUrl` TEXT NOT NULL, `license` TEXT NOT NULL, " +
                        "`attribution` TEXT NOT NULL, `rights` TEXT NOT NULL, `year` INTEGER, " +
                        "`addedAt` INTEGER NOT NULL, PRIMARY KEY(`key`))"
                )
            }
        }

        /** v3 adds rotation history for 30-day duplicate prevention. */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `rotation_history` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`contentType` TEXT NOT NULL, `providerId` TEXT NOT NULL, " +
                        "`remoteItemId` TEXT NOT NULL, `contentHash` TEXT NOT NULL, " +
                        "`selectedAt` INTEGER NOT NULL, `appliedAt` INTEGER)"
                )
            }
        }

        /** v4 records the selected category so category-based rotation can balance. */
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE `rotation_history` ADD COLUMN `category` TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "wallpaper_studio.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4).build()
                    .also { instance = it }
            }
    }
}
```

## app/src/main/java/com/wallpaperstudio/app/credentials/EncryptedApiKeyStorage.kt — satır 20–97 — API anahtarlarının Keystore + AES-GCM ile saklanması ve self-heal.

```kotlin
/**
 * Encrypted at-rest storage for provider API keys.
 *
 * Keys never go to DataStore, SharedPreferences, Room, BuildConfig or resources:
 * each value is sealed with AES/GCM using a key that lives in the Android
 * Keystore (and therefore never leaves the device's secure hardware/derived
 * storage), and the ciphertext is written to a private app file.
 *
 * Honest limitation: this protects credentials at rest (backups, file copies,
 * a rooted dump of the app's data directory). A client-side key is still
 * recoverable from a running app or from its own network traffic by a
 * determined attacker with physical access; a production release that needs
 * stronger guarantees should proxy these APIs through a backend.
 */
interface ApiKeyStore {
    suspend fun put(providerKey: String, apiKey: String)
    suspend fun get(providerKey: String): String?
    suspend fun delete(providerKey: String)
    /** Provider keys that currently have a decryptable, non-blank entry. */
    suspend fun configured(): Set<String>
}

/**
 * Keystore-backed [ApiKeyStore].
 *
 * Restore safety: a backup that captured the ciphertext but not the Keystore
 * key (Keystore material is never backed up) cannot be decrypted. Instead of
 * crashing or showing a corrupt state, an entry that fails authentication is
 * dropped and the provider is reported as needing a key again — the user simply
 * re-enters it in the Provider Manager.
 */
class KeystoreApiKeyStore(context: Context) : ApiKeyStore {

    private val directory = File(context.filesDir, "secure_credentials")
    private val file = File(directory, FILE_NAME)
    private val mutex = Mutex()

    override suspend fun put(providerKey: String, apiKey: String) = mutex.withLock {
        withContext(Dispatchers.IO) {
            val entries = readEntries().toMutableMap()
            entries[providerKey] = encrypt(apiKey)
            writeEntries(entries)
        }
    }

    override suspend fun get(providerKey: String): String? = mutex.withLock {
        withContext(Dispatchers.IO) {
            val entries = readEntries()
            val sealed = entries[providerKey] ?: return@withContext null
            val plain = decrypt(sealed)
            if (plain == null) {
                // Keystore key rotated or restore without key: self-heal.
                runCatching { writeEntries(entries - providerKey) }
                return@withContext null
            }
            plain.takeIf { it.isNotBlank() }
        }
    }

    override suspend fun delete(providerKey: String) = mutex.withLock {
        withContext(Dispatchers.IO) {
            val entries = readEntries()
            if (providerKey !in entries) return@withContext
            writeEntries(entries - providerKey)
        }
    }

    override suspend fun configured(): Set<String> = mutex.withLock {
        withContext(Dispatchers.IO) {
            val entries = readEntries()
            val usable = entries.filterValues { decrypt(it) != null }
            if (usable.size != entries.size) {
                // Drop what cannot be decrypted so status never lies.
                runCatching { writeEntries(usable) }
            }
            usable.keys
        }
    }
```

## app/src/main/java/com/wallpaperstudio/app/credentials/EncryptedApiKeyStorage.kt — satır 99–186 — Anahtar üretimi, şifreleme ve dosya biçimi.

```kotlin
    // --- crypto -----------------------------------------------------------

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (keyStore.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    /** Returns `v1:<iv b64>:<ciphertext b64>`. */
    private fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val ciphertext = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return "v1:" + Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" +
            Base64.encodeToString(ciphertext, Base64.NO_WRAP)
    }

    private fun decrypt(sealed: String): String? = try {
        val parts = sealed.split(':')
        if (parts.size != 3 || parts[0] != "v1") {
            null
        } else {
            val iv = Base64.decode(parts[1], Base64.NO_WRAP)
            val ciphertext = Base64.decode(parts[2], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(TAG_BITS, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        }
    } catch (e: GeneralSecurityException) {
        null
    } catch (e: IllegalArgumentException) {
        null
    } catch (e: IOException) {
        null
    }

    // --- file -------------------------------------------------------------

    private fun readEntries(): Map<String, String> {
        if (!file.exists()) return emptyMap()
        val out = LinkedHashMap<String, String>()
        runCatching {
            file.forEachLine { line ->
                val separator = line.indexOf('|')
                if (separator > 0 && separator < line.length - 1) {
                    val provider = line.substring(0, separator)
                    val payload = line.substring(separator + 1)
                    if (provider.isNotBlank() && payload.startsWith("v1:")) out[provider] = payload
                }
            }
        }
        return out
    }

    private fun writeEntries(entries: Map<String, String>) {
        if (!directory.exists()) directory.mkdirs()
        if (entries.isEmpty()) {
            file.delete()
            return
        }
        val temp = File(directory, "$FILE_NAME.tmp")
        temp.writeText(entries.entries.joinToString("\n") { (provider, payload) -> "$provider|$payload" })
        if (!temp.renameTo(file)) {
            file.writeText(temp.readText())
            temp.delete()
        }
    }

    private companion object {
        const val FILE_NAME = "api_keys.bin"
        const val KEYSTORE = "AndroidKeyStore"
        const val ALIAS = "wallpaper_studio_api_credentials_v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val TAG_BITS = 128
    }
}
```

## app/src/main/java/com/wallpaperstudio/app/credentials/ApiCredentialRepository.kt — satır 16–78 — Runtime credential state'i ve masked UI durumu.

```kotlin
/**
 * The single place provider credentials live at runtime.
 *
 * Keys are decrypted from [ApiKeyStore] into process memory on start and after
 * every change, so provider code can ask for a key synchronously while the UI
 * only ever sees [ApiProviderState] with a masked value. Saving or deleting a key
 * updates [states] and [activeSources] reactively and calls [onSourcesChanged],
 * so the museum graph rebuilds its provider list and the gallery, the filters and
 * the daily rotation pick the change up without a reinstall.
 */
class ApiCredentialRepository(
    private val store: ApiKeyStore,
    private val healthStore: ApiProviderHealthStore,
    private val tester: ApiProviderConnectionTester,
    private val onSourcesChanged: () -> Unit = {}
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Plaintext keys, process memory only; never exposed through [states]. */
    private val keys = ConcurrentHashMap<ApiProviderId, String>()

    private val configured = MutableStateFlow<Set<ApiProviderId>>(emptySet())
    private val masked = MutableStateFlow<Map<ApiProviderId, String>>(emptyMap())
    private val health = MutableStateFlow<Map<String, ProviderHealth>>(emptyMap())
    private val loaded = MutableStateFlow(false)

    /** True once the encrypted store has been read (prevents a "no key" flash). */
    val ready: StateFlow<Boolean> = loaded

    /** Every provider with its derived status, for the Provider Manager UI. */
    val states: StateFlow<List<ApiProviderState>> =
        combine(configured, masked, health) { ids, masks, facts ->
            buildProviderStates(ids, masks, facts)
        }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    /** Museum sources usable right now (key present, or no key needed at all). */
    val activeSources: StateFlow<List<MuseumSourceId>> =
        configured
            .map { ids ->
                ApiProviderId.entries
                    .filter { provider ->
                        !provider.isBlocked && (!provider.requiresKey || provider in ids)
                    }
                    .map { it.museumSource }
            }
            .stateIn(
                scope,
                SharingStarted.Eagerly,
                ApiProviderId.entries
                    .filter { !it.isBlocked && !it.requiresKey }
                    .map { it.museumSource }
            )

    init {
        scope.launch {
            healthStore.health.collect { facts -> health.value = facts }
        }
        scope.launch {
            load()
            loaded.value = true
        }
    }
```

## app/src/main/java/com/wallpaperstudio/app/credentials/ApiCredentialRepository.kt — satır 80–137 — Anahtar kaydetme/test etme/silme ve maskelenmiş değer.

```kotlin
    /**
     * Keys for building the provider list. Data-layer only: screens must never
     * call this, they observe [states].
     */
    fun configuredKeys(): Map<ApiProviderId, String> = keys.toMap()

    /** Stores (or replaces) a key, then immediately verifies it for real. */
    suspend fun save(provider: ApiProviderId, apiKey: String): ApiTestResult {
        val clean = apiKey.trim()
        if (clean.isEmpty()) {
            return ApiTestResult(false, ApiErrorKind.INVALID_KEY, "API anahtarı boş olamaz.")
        }
        if (clean.any { it.isWhitespace() }) {
            return ApiTestResult(
                false,
                ApiErrorKind.INVALID_KEY,
                "API anahtarı boşluk içeremez; kopyalarken fazladan karakter almış olabilirsin."
            )
        }
        store.put(provider.key, clean)
        keys[provider] = clean
        publish()
        onSourcesChanged()
        return test(provider)
    }

    /** Runs a real request with the stored key (or with none when not required). */
    suspend fun test(provider: ApiProviderId): ApiTestResult {
        val result = tester.test(provider, keys[provider])
        healthStore.record(provider.key, result, hasKey = keys.containsKey(provider))
        return result
    }

    /** Removes the key; the provider is disabled, nothing else is touched. */
    suspend fun delete(provider: ApiProviderId) {
        store.delete(provider.key)
        keys.remove(provider)
        publish()
        onSourcesChanged()
    }

    private suspend fun load() {
        val entries = runCatching { store.configured() }.getOrDefault(emptySet())
        for (raw in entries) {
            val provider = ApiProviderId.fromKey(raw) ?: continue
            val value = runCatching { store.get(raw) }.getOrNull()
            if (!value.isNullOrBlank()) keys[provider] = value
        }
        publish()
        onSourcesChanged()
    }

    private fun publish() {
        val ids = keys.keys.toSet()
        configured.value = ids
        masked.value = keys.mapValues { (_, value) -> maskApiKey(value) }
    }
}
```

## app/src/main/java/com/wallpaperstudio/app/credentials/ApiProvider.kt — satır 28–72 — Provider kayıt şeması ve anahtar isteyen sağlayıcılar.

```kotlin
enum class ApiProviderId(
    val key: String,
    val label: String,
    val description: String,
    val museumSource: MuseumSourceId,
    val requiresKey: Boolean,
    val keyParameter: String? = null,
    val registrationUrl: String? = null,
    /** Non-null when no usable official media endpoint could be verified. */
    val blockedReason: String? = null,
    /** Discovery grouping used by the New Sources screen. */
    val group: ProviderGroup = ProviderGroup.ART_AND_MUSEUMS
) {
    SMITHSONIAN(
        key = "smithsonian",
        label = "Smithsonian Open Access",
        description = "Smithsonian müzelerinin açık erişimli görselleri. api.data.gov üzerinden " +
            "alınan ücretsiz anahtar gerekir.",
        museumSource = MuseumSourceId.SMITHSONIAN,
        requiresKey = true,
        keyParameter = "api_key",
        registrationUrl = "https://api.data.gov/signup/"
    ),
    EUROPEANA(
        key = "europeana",
        label = "Europeana",
        description = "Avrupa müzelerinden açık lisanslı görseller. Europeana hesabından alınan " +
            "ücretsiz API anahtarı gerekir.",
        museumSource = MuseumSourceId.EUROPEANA,
        requiresKey = true,
        keyParameter = "wskey",
        registrationUrl = "https://pro.europeana.eu/page/get-api"
    ),
    HARVARD(
        key = "harvard",
        label = "Harvard Art Museums",
        description = "Harvard sanat müzelerinin açık erişimli eserleri. Müzenin API sayfasından " +
            "alınan ücretsiz anahtar gerekir.",
        museumSource = MuseumSourceId.HARVARD,
        requiresKey = true,
        keyParameter = "apikey",
        registrationUrl = "https://harvardartmuseums.org/collections/api"
    ),
    RIJKS(
        key = "rijks",
```

## app/src/main/java/com/wallpaperstudio/app/credentials/ApiProvider.kt — satır 125–181 — Ek sağlayıcılar, bloklananlar ve keyless kaynaklar.

```kotlin
    // --- Content expansion -------------------------------------------------
    NPS(
        key = "nps",
        label = "National Park Service",
        description = "ABD ulusal parkları, dağlar, şelaleler ve yaban hayatı. " +
            "developer.nps.gov üzerinden alınan ücretsiz API anahtarı gerekir.",
        museumSource = MuseumSourceId.NPS,
        requiresKey = true,
        keyParameter = "api_key",
        registrationUrl = "https://developer.nps.gov/api/v1/",
        group = ProviderGroup.NATURE
    ),
    USGS(
        key = "usgs",
        label = "USGS",
        description = "Uydu görüntüleri, yanardağlar ve jeolojik oluşumlar.",
        museumSource = MuseumSourceId.USGS,
        requiresKey = false,
        // No official JSON media endpoint was reachable during verification;
        // HTML scraping is deliberately not used as a substitute.
        blockedReason = "Resmî JSON medya uç noktası doğrulanamadı (403/404). " +
            "HTML kazıma kullanılmıyor.",
        group = ProviderGroup.SPACE_AND_SCIENCE
    ),
    NOAA(
        key = "noaa",
        label = "NOAA",
        description = "Okyanus, atmosfer ve deniz yaşamı görselleri.",
        museumSource = MuseumSourceId.NOAA,
        requiresKey = false,
        blockedReason = "noaa.gov/photolib uç noktaları bu ortamdan 403 döndürdü; " +
            "tek bir resmî medya API'si bulunamadı.",
        group = ProviderGroup.NATURE
    ),
    FLICKR(
        key = "flickr",
        label = "Flickr Creative Commons",
        description = "Doğa, şehir, mimari ve makro fotoğraflar. Yalnızca CC lisanslı " +
            "kayıtlar; Flickr API anahtarı gerekir.",
        museumSource = MuseumSourceId.FLICKR,
        requiresKey = true,
        keyParameter = "api_key",
        registrationUrl = "https://www.flickr.com/services/apps/create/",
        group = ProviderGroup.PHOTOGRAPHY
    ),
    WALLHAVEN(
        key = "wallhaven",
        label = "Wallhaven",
        description = "AMOLED, minimal, anime, abstrakt ve 4K duvar kâğıtları. " +
            "Yalnızca SFW içerik; anahtar gerekmez.",
        museumSource = MuseumSourceId.WALLHAVEN,
        requiresKey = false,
        group = ProviderGroup.COMMUNITY
    );

    val isBlocked: Boolean get() = blockedReason != null

```

## app/src/main/java/com/wallpaperstudio/app/credentials/ApiProviderRegistry.kt — satır 21–55 — Anahtara göre aktif sağlayıcı listesinin kurulması.

```kotlin
/**
 * Builds the active provider list from the credentials currently stored.
 *
 * Keyless providers are always present; a key-gated provider exists only while a
 * key is stored, so the gallery never offers a chip that can only answer 401.
 * Called again after every credential change, which is what makes saving or
 * clearing a key take effect without restarting the app.
 */
class ApiProviderRegistry(
    private val configuredKeys: () -> Map<ApiProviderId, String>
) {

    fun sources(http: HttpFetcher): List<ArtworkSource> {
        val keys = configuredKeys()
        return buildList {
            add(MetMuseumSource(http))
            add(NationalGallerySource())
            add(ClevelandMuseumSource(http))
            add(ArtInstituteSource(http))
            add(VictoriaAlbertSource(http))
            add(RijksmuseumSource(http))
            add(LibraryOfCongressSource(http))
            keys[ApiProviderId.SMITHSONIAN]?.let { add(SmithsonianSource(http, it)) }
            keys[ApiProviderId.EUROPEANA]?.let { add(EuropeanaSource(http, it)) }
            keys[ApiProviderId.HARVARD]?.let { add(HarvardArtSource(http, it)) }
            add(WikimediaSource(http))
            add(OpenverseSource(http))
            // New content providers. Key-gated sources are only registered when
            // the user has stored a credential; blocked sources are never added.
            keys[ApiProviderId.NPS]?.let { add(NpsSource(http, it)) }
            keys[ApiProviderId.FLICKR]?.let { add(FlickrSource(http, it)) }
            add(WallhavenSource(http, keys[ApiProviderId.WALLHAVEN]))
        }
    }
}
```

## app/src/main/java/com/wallpaperstudio/app/credentials/ApiProviderConnectionTester.kt — satır 32–67 — Gerçek bağlantı testi ve hata sınıflandırması.

```kotlin
class ApiProviderConnectionTester(
    private val http: HttpFetcher,
    private val sourceFor: (MuseumSourceId) -> ArtworkSource?
) {

    suspend fun test(provider: ApiProviderId, apiKey: String?): ApiTestResult {
        if (provider.requiresKey && apiKey.isNullOrBlank()) {
            return ApiTestResult(
                ok = false,
                kind = ApiErrorKind.INVALID_KEY,
                message = "Kayıtlı API anahtarı yok. Önce bir anahtar kaydet."
            )
        }
        return try {
            when (provider) {
                ApiProviderId.SMITHSONIAN -> probeSmithsonian(apiKey!!)
                ApiProviderId.EUROPEANA -> probeEuropeana(apiKey!!)
                ApiProviderId.HARVARD -> probeHarvard(apiKey!!)
                ApiProviderId.NPS -> probeNps(apiKey!!)
                ApiProviderId.FLICKR -> probeFlickr(apiKey!!)
                else -> probeKeyless(provider)
            }
        } catch (e: MuseumHttpException) {
            httpFailure(e.status)
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            ApiTestResult(
                ok = false,
                kind = ApiErrorKind.NETWORK,
                message = "Ağa ulaşılamadı. Bağlantını ve sağlayıcının erişilebilirliğini kontrol et."
            )
        } catch (e: RuntimeException) {
            invalidResponse("${provider.label} yanıtı okunamadı.")
        }
    }
```

## app/src/main/java/com/wallpaperstudio/app/museum/MuseumHttp.kt — satır 42–88 — Paylaşılan OkHttp fetcher, retry ve iptal davranışı.

```kotlin
interface HttpFetcher {
    /** @param headers extra request headers (some museum APIs require an app-identifying one). */
    suspend fun getText(url: String, headers: Map<String, String> = emptyMap()): String

    /** Binary download on the SAME shared client, cancellable with the caller. */
    suspend fun getBytes(url: String, headers: Map<String, String> = emptyMap()): ByteArray
}

/** Real network fetcher over OkHttp. */
class UrlFetcher(
    private val userAgent: String = DEFAULT_USER_AGENT,
    private val connectTimeoutMs: Long = 15_000,
    private val readTimeoutMs: Long = 25_000,
    private val maxRetries: Int = 2
) : HttpFetcher {

    /** Shared pool dispatcher: at most 12 in flight, 3 per museum host. */
    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(connectTimeoutMs, TimeUnit.MILLISECONDS)
            .readTimeout(readTimeoutMs, TimeUnit.MILLISECONDS)
            .connectionPool(ConnectionPool(5, 5, TimeUnit.MINUTES))
            .dispatcher(
                Dispatcher().apply {
                    maxRequests = 12
                    maxRequestsPerHost = 3
                }
            )
            .retryOnConnectionFailure(true)
            .build()
    }

    override suspend fun getText(url: String, headers: Map<String, String>): String {
        var attempt = 0
        while (true) {
            attempt++
            try {
                return fetchOnce(url, headers)
            } catch (e: MuseumHttpException) {
                // Only retry transient server/rate-limit responses. A 4xx such as
                // 404 must fail immediately, and a true network outage should
                // surface fast instead of waiting through repeated timeouts.
                if (!e.retryable || attempt > maxRetries) throw e
                delay(e.retryAfterMillis ?: backoffMillis(attempt))
            }
        }
    }
```

## app/src/main/java/com/wallpaperstudio/app/museum/MuseumCatalogRepository.kt — satır 35–107 — Sağlayıcıları birleştiren, hatayı izole eden katalog.

```kotlin
/**
 * Unified catalog over all museum providers.
 *
 * Results from every enabled source are fetched concurrently, interleaved so one
 * museum cannot dominate a page, de-duplicated by `<museum>:<object id>`, and
 * then filtered by the local period/category/artist buckets (the museum APIs do
 * not know about them). A provider that fails does not sink the page: its id is
 * reported in [MuseumFeed.failedSources] and the rest still render.
 *
 * The provider list is read from [sourcesProvider] on every call, so a key saved
 * or removed in the Provider Manager changes the active catalog immediately.
 */
class MuseumCatalogRepository(
    private val sourcesProvider: () -> List<ArtworkSource>,
    /** Failure sink (wired to logcat in the app, silent in unit tests). */
    private val log: (String) -> Unit = {}
) {

    /** Fixed-list constructor, used by unit tests and any offline catalog. */
    constructor(sources: List<ArtworkSource>, log: (String) -> Unit = {}) :
        this({ sources }, log)

    private val sources: List<ArtworkSource> get() = sourcesProvider()

    val availableSources: List<MuseumSourceId> get() = sources.map { it.id }

    /**
     * Featured row memo. Re-entering the gallery used to re-run the curated
     * lookup on every provider again; the curated set does not change during a
     * session, so the merged result is reused. Only a non-empty result is kept,
     * so a provider outage on first entry can still recover on the next try.
     */
    @Volatile
    private var featuredCache: List<MuseumArtwork>? = null

    /** Called after a credential change so featured rows reflect the new provider set. */
    fun invalidateCaches() {
        featuredCache = null
    }

    fun sourceFor(id: MuseumSourceId): ArtworkSource? = sources.firstOrNull { it.id == id }

    suspend fun page(query: MuseumQuery): MuseumFeed = coroutineScope {
        val active = sources.filter { query.sources.isEmpty() || it.id in query.sources }
        val results = active.map { source ->
            async {
                val outcome = runCatching { source.search(query.text, query.page, query.pageSize) }
                outcome.exceptionOrNull()?.let { failure ->
                    log("${source.id.key} page ${query.page} failed: ${failure.javaClass.simpleName}: ${failure.message}")
                }
                Triple(source.id, outcome.getOrNull(), outcome.isFailure)
            }
        }.awaitAll()

        val pages = results.mapNotNull { it.second }
        val failed = results.filter { it.third }.map { it.first }
        val merged = interleave(pages.map { it.artworks })
            .distinctBy { it.key }
            .filter { art -> query.period == null || art.period == query.period }
            .filter { art -> query.category == null || art.category == query.category }
            .filter { art ->
                val artist = query.artist
                artist == null || art.artist.equals(artist, ignoreCase = true)
            }
            // Safety net: any provider that bypasses its mapper still renders clean text.
            .map { it.sanitized() }

        MuseumFeed(
            artworks = merged,
            hasMore = pages.any { it.hasMore },
            failedSources = failed
        )
    }
```

## app/src/main/java/com/wallpaperstudio/app/museum/sources/ArtworkSource.kt — satır 1–31 — Tüm sağlayıcıların uyması gereken sözleşme.

```kotlin
package com.wallpaperstudio.app.museum.sources

import com.wallpaperstudio.app.domain.model.MuseumArtwork
import com.wallpaperstudio.app.domain.model.MuseumSourceId

/** One page of results from a provider. */
data class MuseumPage(
    val artworks: List<MuseumArtwork>,
    val hasMore: Boolean
)

/**
 * A museum Open Access provider.
 *
 * Every provider maps its own metadata into [MuseumArtwork]; callers never see
 * provider-specific shapes. [remote] is false for providers whose metadata is a
 * local index and only the image bytes come from the network.
 */
interface ArtworkSource {
    val id: MuseumSourceId
    val remote: Boolean

    /** Searches (or lists, when [query] is blank) one page of results. */
    suspend fun search(query: String, page: Int, pageSize: Int): MuseumPage

    /** A small curated set for the gallery's featured row. */
    suspend fun featured(limit: Int): List<MuseumArtwork>

    /** Resolves a single record by the museum's own object id. */
    suspend fun artworkById(sourceId: String): MuseumArtwork?
}
```

## app/src/main/java/com/wallpaperstudio/app/museum/MiniJson.kt — satır 147–185 — Harici JSON kütüphanesi olmadan veri çıkarma yardımcıları.

```kotlin
// --- Typed accessors used by the provider mappers -------------------------

fun Any?.asObject(): Map<String, Any?>? = this as? Map<String, Any?>

fun Any?.asArray(): List<Any?> = this as? List<Any?> ?: emptyList()

@Suppress("UNCHECKED_CAST")
fun Map<String, Any?>.child(key: String): Map<String, Any?>? = this[key].asObject()

@Suppress("UNCHECKED_CAST")
fun Map<String, Any?>.children(key: String): List<Any?> = this[key].asArray()

fun Map<String, Any?>.raw(key: String): Any? = this[key]

/** Trimmed, non-blank string value, or null (museum payloads use "" for absent). */
fun Map<String, Any?>.text(key: String): String? {
    val v = this[key]
    val s = when (v) {
        is String -> v
        is Number -> v.toString()
        else -> return null
    }
    val t = s.trim()
    return if (t.isEmpty() || t.equals("null", ignoreCase = true)) null else t
}

/**
 * Identifier as a string. Museum ids are sometimes numbers, and a few
 * (Cleveland accessions) are decimal numbers such as `1960.81` — truncating
 * those to a Long would point at the wrong record, so decimals keep their
 * fraction and integral values lose the `.0`.
 */
fun Map<String, Any?>.idString(key: String): String? = when (val v = this[key]) {
    is Number -> {
        val d = v.toDouble()
        if (d == Math.floor(d) && !d.isInfinite()) d.toLong().toString() else v.toString()
    }
    is String -> v.trim().takeIf { it.isNotEmpty() }
    else -> null
```

## app/src/main/java/com/wallpaperstudio/app/museum/NewProviderMappers.kt — satır 1–52 — Metadata→model dönüşümü, URL ve hak doğrulaması.

```kotlin
package com.wallpaperstudio.app.museum

import com.wallpaperstudio.app.domain.model.MuseumArtwork
import com.wallpaperstudio.app.domain.model.MuseumSourceId
import com.wallpaperstudio.app.domain.model.RightsStatus

/**
 * Pure mappers for the content providers added in the provider-expansion phase.
 *
 * Every mapper rejects a record when the image reference is missing, so a failed
 * upstream record can never become an empty card. Rights are copied from the
 * provider's own metadata — community uploads are never declared CC0.
 */

private fun isImageUrl(url: String?): Boolean {
    if (url.isNullOrBlank()) return false
    val path = url.substringBefore('?').lowercase()
    return path.endsWith(".jpg") || path.endsWith(".jpeg") ||
        path.endsWith(".png") || path.endsWith(".webp")
}

/** National Park Service park record (`developer.nps.gov/api/v1/parks`). */
fun npsArtwork(json: Map<String, Any?>): MuseumArtwork? {
    val id = json.text("id") ?: return null
    val image = json.children("images")
        .mapNotNull { it.asObject() }
        .firstOrNull { isImageUrl(it.text("url")) } ?: return null
    val url = image.text("url") ?: return null
    val title = image.text("title")?.takeIf { it.isNotBlank() }
        ?: json.text("fullName") ?: return null
    val credit = image.text("credit")?.takeIf { it.isNotBlank() }
        ?: json.text("credit") ?: "National Park Service"
    return MuseumArtwork(
        key = "${MuseumSourceId.NPS.key}:$id",
        sourceId = id,
        source = MuseumSourceId.NPS,
        title = title.sanitizeText(),
        artist = credit,
        date = "",
        medium = json.text("designation").orEmpty(),
        dimensions = "",
        department = "National Park Service",
        thumbUrl = url,
        imageUrl = url,
        sourceUrl = json.text("url") ?: "https://www.nps.gov/places/$id.htm",
        rights = RightsStatus.OPEN_ACCESS,
        license = "National Park Service — kamu malı (NPS görsel kullanım koşulları)",
        attribution = credit,
        classification = "park"
    ).sanitized()
}

```

## app/src/main/java/com/wallpaperstudio/app/wallpaper/DailyWallpaperRepository.kt — satır 58–129 — Üretim rotasyon hattı: config, kısıtlar, kaynak ve aday toplama.

```kotlin
    private sealed class Candidate {
        data class Remote(val art: MuseumArtwork) : Candidate()
        data class Local(val item: WallpaperItem) : Candidate()
        data class Bundled(val art: DailyArtwork) : Candidate()
    }

    private data class Wrapped(
        val key: String,
        val provider: String,
        val category: String,
        val candidate: Candidate
    )

    /**
     * @param homeOnly forces `FLAG_SYSTEM` only. Used by QA so the lock screen is
     *   never touched; production callers leave it false and honour saved targets.
     */
    suspend fun rotate(
        configOverride: DailyWallpaperConfig? = null,
        homeOnly: Boolean = false
    ): RotationResult {
        val config = configOverride ?: settings.dailyWallpaper.first()

        fun stage(s: RotationStage, msg: String, provider: String = "", item: String = "", target: String = ""): RotationStatus {
            android.util.Log.i("RotationPipeline", "${s.name}: $msg")
            return statusStore.update(s, msg, providerId = provider, itemId = item, target = target)
        }

        if (!config.enabled) {
            val s = stage(RotationStage.CONFIG, "Otomatik değişim kapalı; hiçbir işlem yapılmadı.")
            return RotationResult(false, s.stage, s.message, status = s)
        }
        stage(RotationStage.CONFIG, "Ayarlar okundu: ${config.frequency.label}, ${config.strategy.label}.")

        val power = context.getSystemService(PowerManager::class.java)
        if (config.pauseOnBatterySaver && power?.isPowerSaveMode == true) {
            val s = stage(RotationStage.CONSTRAINTS, "Pil tasarrufu açık; rotasyon duraklatıldı.")
            return RotationResult(false, s.stage, s.message, status = s)
        }
        val online = isOnline(config)
        stage(RotationStage.CONSTRAINTS, if (online) "Ağ kullanılabilir." else "Çevrimdışı; yerel adaylar aranacak.")

        if (!config.hasSources) {
            val s = stage(RotationStage.SOURCES, "Hiçbir kaynak seçilmedi; mevcut duvar kâğıdı korundu.")
            return RotationResult(false, s.stage, s.message, status = s)
        }
        stage(
            RotationStage.SOURCES,
            "Seçili kaynaklar: ${(config.sourceKeys + config.localSourceKeys).joinToString(", ")}"
        )

        val eligible = ArrayList<MuseumArtwork>()
        val failures = ArrayList<String>()
        for (key in config.sourceKeys) {
            val sourceId = MuseumSourceId.fromKey(key)
            val source = sourceId?.let { MuseumGraph.catalog.sourceFor(it) }
            if (source == null) {
                failures += "$key (etkin değil veya anahtar yok)"
                continue
            }
            val sourceItems = ArrayList<MuseumArtwork>()
            var sourceError = ""
            if (online) {
                for (page in 0 until 2) {
                    val attempt = runCatching { source.search("", page, 12) }
                    val result = attempt.getOrNull()
                    if (result == null) {
                        sourceError = attempt.exceptionOrNull()?.message?.take(120) ?: "bilinmeyen hata"
                        break
                    }
                    sourceItems += result.artworks.filter { it.isApplyable }
                    if (!result.hasMore) break
```

## app/src/main/java/com/wallpaperstudio/app/wallpaper/DailyWallpaperRepository.kt — satır 200–259 — Hedef seçimi, fallback, uygulama ve geçmiş yazımı.

```kotlin
        val url = when (val c = chosen.candidate) {
            is Candidate.Remote -> c.art.imageLargeOrThumb()
            else -> "yerel içerik"
        }
        if (url.isNullOrBlank()) {
            val s = stage(RotationStage.URL, "Seçilen eserin görsel adresi yok.", chosen.provider, chosen.key)
            return RotationResult(false, s.stage, s.message, chosen.provider, chosen.key, status = s)
        }
        stage(RotationStage.URL, "Görsel adresi çözümlendi: ${chosen.provider}.", chosen.provider, chosen.key)

        val target = when {
            homeOnly -> StaticWallpaperApplier.Target.HOME
            config.targetHome && config.targetLock -> StaticWallpaperApplier.Target.BOTH
            config.targetLock -> StaticWallpaperApplier.Target.LOCK
            else -> StaticWallpaperApplier.Target.HOME
        }

        val recentHashes = history.map { it.contentHash }.toSet()
        val fallbacks = all.filter { w ->
            w.key != chosen.key && w.key !in recentHashes
        }.take(3)
        val ordered = listOf(chosen) + fallbacks
        var lastFailure = "Görsel indirilemedi"

        for (candidate in ordered) {
            val applied = when (val c = candidate.candidate) {
                is Candidate.Remote -> applyRemote(c.art, candidate, config, target, ::stage) { lastFailure = it }
                is Candidate.Local -> {
                    stage(RotationStage.VALIDATE, "Yerel görsel doğrulandı.", candidate.provider, candidate.key, target.name)
                    stage(RotationStage.APPLY, "Duvar kâğıdı uygulanıyor (${target.name}).", candidate.provider, candidate.key, target.name)
                    localApplier.apply(c.item, target)
                }
                is Candidate.Bundled -> {
                    stage(RotationStage.VALIDATE, "Yerleşik eser doğrulandı.", candidate.provider, candidate.key, target.name)
                    stage(RotationStage.APPLY, "Duvar kâğıdı uygulanıyor (${target.name}).", candidate.provider, candidate.key, target.name)
                    applier.applyBundled(c.art.imageUri, target, config.maxResolution)
                }
            }
            when (applied) {
                is ApplyResult.Success -> {
                    db.rotationHistoryDao().insert(
                        RotationHistoryEntity(
                            contentType = "static",
                            providerId = candidate.provider,
                            remoteItemId = candidate.key.substringAfterLast(':'),
                            contentHash = candidate.key,
                            category = candidate.category,
                            selectedAt = System.currentTimeMillis(),
                            appliedAt = System.currentTimeMillis()
                        )
                    )
                    val s = stage(
                        RotationStage.SUCCESS,
                        "Otomatik değişim başarılı: ${describe(candidate)} · ${candidate.provider}.",
                        candidate.provider, candidate.key, target.name
                    ).copy(ok = true)
                    // Persist ok=true, not only the in-memory status.
                    statusStore.update(
                        RotationStage.SUCCESS, s.message, ok = true,
                        providerId = candidate.provider, itemId = candidate.key, target = target.name
```

## app/src/main/java/com/wallpaperstudio/app/wallpaper/StaticWallpaperApplier.kt — satır 1–96 — FLAG_LOCK/FLAG_SYSTEM uygulama mantığı ve OEM workaround'u.

```kotlin
package com.wallpaperstudio.app.wallpaper

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.RectF
import android.os.Build
import java.io.File

/**
 * Applies a [Bitmap] to the home and/or lock screen via [WallpaperManager].
 *
 * Honors API-level flag availability:
 *  - FLAG_SYSTEM (home) and FLAG_LOCK (lock) are supported on API 24+.
 *  - On older/lockless devices a plain [WallpaperManager.setBitmap] fallback is
 *    used so the action still succeeds.
 *
 * Only returns success after the platform call returns without throwing.
 */
class StaticWallpaperApplier(private val context: Context) {

    enum class Target(val home: Boolean, val lock: Boolean) {
        HOME(true, false),
        LOCK(false, true),
        BOTH(true, true)
    }

    /**
     * Applies a bitmap to the HOME SCREEN only.
     *
     * This is the artwork path: it always passes exactly
     * [WallpaperManager.FLAG_SYSTEM], never FLAG_LOCK and never both, then reads
     * the platform's wallpaper id back for confirmation — success is reported
     * only when the system accepted the bitmap and reports a wallpaper for the
     * home screen.
     */
    fun applyToHomeScreen(bitmap: Bitmap): ApplyResult {
        val manager = WallpaperManager.getInstance(context)
        return try {
            val safeBitmap = constrainToSupportedSize(bitmap, manager)
            manager.setBitmap(safeBitmap, null, true, WallpaperManager.FLAG_SYSTEM)
            val confirmed = manager.getWallpaperId(WallpaperManager.FLAG_SYSTEM)
            if (confirmed >= 0) ApplyResult.Success
            else ApplyResult.Fail("Sistem duvar kâğıdını onaylamadı")
        } catch (e: SecurityException) {
            ApplyResult.Fail("Duvar kâğıdı izni yok: ${e.message ?: "SET_WALLPAPER"}")
        } catch (e: Exception) {
            ApplyResult.Fail(e.message ?: "Duvar kâğıdı uygulanamadı")
        }
    }

    /**
     * @return true when the platform accepted the apply; false (with [errorMessage])
     * on any failure.
     */
    fun apply(urlLike: Any, target: Target): ApplyResult {
        val manager = WallpaperManager.getInstance(context)

        try {
            val bitmap = decodeForApply(urlLike)
                ?: return ApplyResult.Fail("Görsel okunamadı")

            val safeBitmap = constrainToSupportedSize(bitmap, manager)
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                // IMPORTANT: do not send FLAG_SYSTEM|FLAG_LOCK in one call. On
                // Samsung/One UI that single call updates only the home screen
                // and clears the lock wallpaper (getWallpaperId(FLAG_LOCK) == 0).
                // Two separate calls are required for "both".
                if (target.lock) {
                    var lockId = -1
                    repeat(2) {
                        manager.setBitmap(safeBitmap, null, true, WallpaperManager.FLAG_LOCK)
                        lockId = manager.getWallpaperId(WallpaperManager.FLAG_LOCK)
                    }
                    if (lockId <= 0) {
                        return ApplyResult.Fail("Kilit ekranı duvar kâğıdı onaylanmadı")
                    }
                }
                if (target.home) {
                    manager.setBitmap(safeBitmap, null, true, WallpaperManager.FLAG_SYSTEM)
                    if (manager.getWallpaperId(WallpaperManager.FLAG_SYSTEM) < 0) {
                        return ApplyResult.Fail("Ana ekran duvar kâğıdı onaylanmadı")
                    }
                }
                ApplyResult.Success
            } else {
                // Legacy fallback (single wallpaper, no per-screen target).
                manager.setBitmap(safeBitmap)
                ApplyResult.Success
            }
        } catch (e: Exception) {
            return ApplyResult.Fail(e.message ?: "Duvar kâğıdı uygulanamadı")
        }
    }
```

## app/src/main/java/com/wallpaperstudio/app/worker/AutoChangeScheduler.kt — satır 17–83 — Unique periodic WorkManager işi ve config imzası.

```kotlin
/**
 * The only wallpaper scheduler. It reads the single canonical
 * [DailyWallpaperConfig]; the legacy AutoChangeSettings model is never consulted
 * at runtime. One unique periodic WorkManager job keeps the existing identity
 * `auto_change_work`.
 *
 * A configuration signature is stored as a WorkManager tag. `sync()` runs on app
 * start, but an unchanged signature leaves the existing request — and therefore
 * its next eligible window — completely untouched.
 */
object AutoChangeScheduler {

    const val WORK_NAME = AutoChangeWorker.WORK_NAME
    const val CONFIG_TAG_PREFIX = "config_v3"

    private const val MIN_PERIOD_MILLIS = 15 * 60 * 1000L

    private fun periodMillis(intervalHours: Int): Long =
        max(MIN_PERIOD_MILLIS, TimeUnit.HOURS.toMillis(max(1L, intervalHours.toLong())))

    /** Pure and testable: identical configurations always produce one identical signature. */
    fun signature(config: DailyWallpaperConfig): String {
        val pool = config.sourceKeys + config.localSourceKeys
        return "$CONFIG_TAG_PREFIX:h=${config.frequency.hours}:w=${config.wifiOnly}:" +
            "p=${pool.sorted().joinToString("+")}"
    }

    suspend fun sync(context: Context) {
        val config = SettingsRepository(context).dailyWallpaper.first()
        if (!config.enabled || config.frequency.hours <= 0) {
            cancel(context)
            return
        }
        enqueue(context, config)
    }

    private suspend fun enqueue(context: Context, config: DailyWallpaperConfig) {
        val manager = WorkManager.getInstance(context)
        val wanted = signature(config)
        val existing = runCatching {
            manager.getWorkInfosForUniqueWork(WORK_NAME).get()
        }.getOrDefault(emptyList())
        val active = existing.firstOrNull { !it.state.isFinished }
        if (active != null && wanted in active.tags) {
            // Unchanged configuration: preserve the original schedule and window.
            return
        }
        val pool = config.sourceKeys + config.localSourceKeys
        val request = PeriodicWorkRequestBuilder<AutoChangeWorker>(
            periodMillis(config.frequency.hours), TimeUnit.MILLISECONDS
        )
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(
                        if (config.wifiOnly) NetworkType.UNMETERED else NetworkType.NOT_REQUIRED
                    )
                    .build()
            )
            .addTag(wanted)
            .addTag("pool=${pool.sorted().joinToString("+")}")
            .build()
        manager.enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }
```

## app/src/main/java/com/wallpaperstudio/app/worker/AutoChangeWorker.kt — satır 1–62 — Tek worker, yeniden tetikleme kilidi ve sonuç eşlemesi.

```kotlin
package com.wallpaperstudio.app.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.wallpaperstudio.app.data.prefs.SettingsRepository
import com.wallpaperstudio.app.domain.model.RotationStage
import com.wallpaperstudio.app.wallpaper.DailyWallpaperRepository
import kotlinx.coroutines.flow.first
import java.util.concurrent.atomic.AtomicBoolean

/**
 * The single worker for wallpaper rotation. It reads only the canonical
 * [com.wallpaperstudio.app.domain.model.DailyWallpaperConfig] and delegates the
 * entire selection/download/validation/apply pipeline to DailyWallpaperRepository,
 * which is also used by "Şimdi Test Et" and "Şimdi Değiştir".
 */
class AutoChangeWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        // A manual trigger and the periodic job must never rotate simultaneously.
        if (!RUNNING.compareAndSet(false, true)) {
            android.util.Log.w(TAG, "rotation already running; skipped duplicate trigger")
            return Result.success()
        }
        try {
            val config = SettingsRepository(applicationContext).dailyWallpaper.first()
            if (!config.enabled) return Result.success()

            val homeOnly = inputData.getBoolean(EXTRA_HOME_ONLY, false)
            val result = DailyWallpaperRepository(applicationContext).rotate(
                configOverride = config,
                homeOnly = homeOnly
            )
            android.util.Log.i(
                TAG,
                "rotation stage=${result.stage.label} ok=${result.ok} " +
                    "provider=${result.providerId} item=${result.itemId} " +
                    "target=${result.target} msg=${result.message}"
            )
            return when (result.stage) {
                RotationStage.FAILED -> Result.retry()
                RotationStage.SUCCESS -> Result.success()
                // Paused, offline or no fresh candidate: keep the current wallpaper.
                else -> Result.success()
            }
        } finally {
            RUNNING.set(false)
        }
    }

    companion object {
        private const val TAG = "AutoChangeWorker"
        const val WORK_NAME = "auto_change_work"
        /** Debug QA requests set this so testing never touches the lock screen. */
        const val EXTRA_HOME_ONLY = "home_only"
        private val RUNNING = AtomicBoolean(false)
    }
}
```

## app/src/main/java/com/wallpaperstudio/app/worker/DailyRotationEngine.kt — satır 1–55 — 30 günlük tekrar önleme ve dengeli seçim algoritması.

```kotlin
package com.wallpaperstudio.app.worker

import com.wallpaperstudio.app.data.local.RotationHistoryEntity
import com.wallpaperstudio.app.domain.model.RotationStrategy
import kotlin.random.Random

/**
 * Pure selection logic for Daily Wallpaper and Daily Live. Kept free of Android
 * so the duplicate-prevention and provider-balancing rules can be unit tested.
 */
object DailyRotationEngine {

    const val DUPLICATE_WINDOW_DAYS: Int = 30

    /**
     * Picks one candidate that has not been applied in the previous [windowDays].
     * Returns null when no fresh candidate exists, so the caller keeps the
     * current wallpaper instead of showing an empty or repeated one.
     */
    fun <T> pick(
        candidates: List<T>,
        recent: List<RotationHistoryEntity>,
        now: Long = System.currentTimeMillis(),
        strategy: RotationStrategy = RotationStrategy.BALANCED,
        windowDays: Int = DUPLICATE_WINDOW_DAYS,
        keyOf: (T) -> String,
        providerOf: (T) -> String,
        categoryOf: (T) -> String = { "" }
    ): T? {
        if (candidates.isEmpty()) return null
        val cutoff = now - windowDays * 86_400_000L
        val window = recent.filter { it.selectedAt >= cutoff }
        val usedKeys = window.map { it.contentHash }.toSet()
        val eligible = candidates.filterNot { keyOf(it) in usedKeys }
        if (eligible.isEmpty()) return null

        return when (strategy) {
            RotationStrategy.RANDOM -> eligible.random(Random)
            RotationStrategy.BALANCED -> {
                val counts = window.groupingBy { it.providerId }.eachCount()
                val min = eligible.minOf { counts[providerOf(it)] ?: 0 }
                eligible.filter { (counts[providerOf(it)] ?: 0) == min }.random(Random)
            }
            RotationStrategy.CATEGORY -> {
                val counts = window.groupingBy { it.category }.eachCount()
                val min = eligible.minOf { counts[categoryOf(it)] ?: 0 }
                eligible.filter { (counts[categoryOf(it)] ?: 0) == min }.random(Random)
            }
        }
    }

    /** Stable identity used in history; the URL is the best available content hash. */
    fun hash(providerId: String, remoteItemId: String): String =
        "$providerId:$remoteItemId"
}
```

## app/src/main/java/com/wallpaperstudio/app/data/prefs/SettingsRepository.kt — satır 165–217 — Canonical DailyWallpaperConfig okuma ve yazma.

```kotlin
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

    val dailyLive: Flow<DailyLiveConfig> = context.dataStore.data.map { p ->
        DailyLiveConfig(
            enabled = p[Keys.LIVE_DAILY_ENABLED] ?: false,
            sourceKeys = csvToSet(p[Keys.LIVE_DAILY_SOURCES]).ifEmpty { setOf("wikimedia") },
            frequency = RotationFrequency.fromHours(p[Keys.LIVE_DAILY_FREQUENCY] ?: 24),
            includeEffects = p[Keys.LIVE_DAILY_EFFECTS] ?: true,
            includeUserVideos = p[Keys.LIVE_DAILY_USER] ?: true,
            mute = p[Keys.LIVE_MUTE] ?: true,
            pauseOnBatterySaver = p[Keys.LIVE_DAILY_PAUSE] ?: true
        )
    }

    suspend fun setDailyWallpaper(c: DailyWallpaperConfig) {
        context.dataStore.edit { writeDaily(it, c) }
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
```

## app/src/main/java/com/wallpaperstudio/app/live/LiveWallpaperService.kt — satır 36–82 — Canlı duvar kâğıdı config'i ve sistem preview kaydı.

```kotlin

    private val prefs: SharedPreferences
        get() = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)

    override fun onCreateEngine(): Engine {
        val kind = prefs.getString(KEY_KIND, KIND_PARTICLE) ?: KIND_PARTICLE
        val loop = prefs.getBoolean(KEY_LOOP, true)
        val motion = prefs.getFloat(KEY_MOTION, 1f)
        val mute = prefs.getBoolean(KEY_MUTE, true)
        val uri = prefs.getString(KEY_URI, null)
        return RenderEngine(loop, motion, kind, uri, mute)
    }

    companion object {
        const val PREFS_NAME = "live_wallpaper_config"
        const val KEY_KIND = "kind"
        const val KEY_URI = "uri"
        const val KEY_LOOP = "loop"
        const val KEY_MUTE = "mute"
        const val KEY_MOTION = "motion"
        const val KEY_PAUSE_ON_BATTERY = "pause_on_battery"

        const val KIND_VIDEO = "video"
        const val KIND_PARTICLE = "particle"
        const val KIND_GRADIENT = "gradient"

        /** Persist the engine configuration before opening the system preview. */
        fun saveConfig(
            context: Context,
            kind: String,
            videoUri: String? = null,
            loop: Boolean = true,
            motion: Float = 1f,
            pauseOnBattery: Boolean = true,
            mute: Boolean = true
        ) {
            context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit().apply {
                putString(KEY_KIND, kind)
                if (videoUri.isNullOrBlank()) remove(KEY_URI) else putString(KEY_URI, videoUri)
                putBoolean(KEY_LOOP, loop)
                putBoolean(KEY_MUTE, mute)
                putFloat(KEY_MOTION, motion)
                putBoolean(KEY_PAUSE_ON_BATTERY, pauseOnBattery)
                apply()
            }
        }
    }
```

## app/src/main/java/com/wallpaperstudio/app/live/LiveWallpaperService.kt — satır 214–257 — Çalışan engine'in config değişimini güvenli yeniden yüklemesi.

```kotlin
        /** Apply a newly persisted kind/video/loop/motion without restarting the service. */
        private fun reloadConfig() {
            val newKind = prefs.getString(KEY_KIND, KIND_PARTICLE) ?: KIND_PARTICLE
            val newUri = prefs.getString(KEY_URI, null)
            val newLoop = prefs.getBoolean(KEY_LOOP, true)
            val newMute = prefs.getBoolean(KEY_MUTE, true)
            val newMotion = prefs.getFloat(KEY_MOTION, 1f)
            if (newKind == kind && newUri == videoUri && newLoop == loop &&
                newMotion == motionIntensity && newMute == mute
            ) {
                return
            }
            val muteChangedOnly = newKind == kind && newUri == videoUri &&
                newLoop == loop && newMotion == motionIntensity && newMute != mute
            if (muteChangedOnly) {
                mute = newMute
                player?.volume = if (mute) 0f else 1f
                return
            }
            kind = newKind
            videoUri = newUri
            loop = newLoop
            motionIntensity = newMotion
            mute = newMute
            isEffect = kind == KIND_PARTICLE || kind == KIND_GRADIENT
            particleRenderer.update(motionIntensity, kind == KIND_GRADIENT)
            errorMessage = null
            uiHandler.removeCallbacks(frameCallback)
            player?.release()
            player = null
            if (!visible) return
            val holder = surfaceHolder ?: return
            when {
                isEffect -> startFrameLoop()
                videoUri.isNullOrBlank() -> {
                    errorMessage = "Video seçilmedi. Canlı ekrandan bir video seçin."
                    startFrameLoop()
                }
                else -> {
                    ensurePlayer(holder)
                    startPlayback()
                }
            }
        }
```

## app/src/main/java/com/wallpaperstudio/app/live/LiveConfig.kt — satır 1–65 — Canlı duvar kâğıdı kalıcı config'i.

```kotlin
package com.wallpaperstudio.app.live

import android.content.Context

/**
 * The configuration of the installed live wallpaper.
 *
 * It is persisted in the same SharedPreferences the [LiveWallpaperService] reads,
 * so the app can restore the user's chosen effect/video after a restart and the
 * running wallpaper follows changes immediately (the service listens for edits).
 */
data class LiveConfig(
    val kind: String = LiveWallpaperService.KIND_PARTICLE,
    val videoUri: String? = null,
    val loop: Boolean = true,
    val mute: Boolean = true,
    val motion: Float = 1f,
    val pauseOnBattery: Boolean = true
) {
    val isEffect: Boolean
        get() = kind == LiveWallpaperService.KIND_PARTICLE || kind == LiveWallpaperService.KIND_GRADIENT

    val hasVideo: Boolean get() = !videoUri.isNullOrBlank()

    /** Short human label for the currently selected mode. */
    val label: String
        get() = when {
            isEffect && kind == LiveWallpaperService.KIND_GRADIENT -> "Nabız Gradient"
            isEffect -> "Biyolüminesans"
            hasVideo -> "Video duvar kâğıdı"
            else -> "Video seçilmedi"
        }
}

object LiveConfigStore {

    fun read(context: Context): LiveConfig {
        val prefs = context.getSharedPreferences(LiveWallpaperService.PREFS_NAME, Context.MODE_PRIVATE)
        return LiveConfig(
            kind = prefs.getString(LiveWallpaperService.KEY_KIND, LiveWallpaperService.KIND_PARTICLE)
                ?: LiveWallpaperService.KIND_PARTICLE,
            videoUri = prefs.getString(LiveWallpaperService.KEY_URI, null),
            loop = prefs.getBoolean(LiveWallpaperService.KEY_LOOP, true),
            mute = prefs.getBoolean(LiveWallpaperService.KEY_MUTE, true),
            motion = prefs.getFloat(LiveWallpaperService.KEY_MOTION, 1f),
            pauseOnBattery = prefs.getBoolean(LiveWallpaperService.KEY_PAUSE_ON_BATTERY, true)
        )
    }

    fun write(context: Context, config: LiveConfig) {
        context.getSharedPreferences(LiveWallpaperService.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .apply {
                putString(LiveWallpaperService.KEY_KIND, config.kind)
                val uri = config.videoUri
                if (uri.isNullOrBlank()) remove(LiveWallpaperService.KEY_URI)
                else putString(LiveWallpaperService.KEY_URI, uri)
                putBoolean(LiveWallpaperService.KEY_LOOP, config.loop)
                putBoolean(LiveWallpaperService.KEY_MUTE, config.mute)
                putFloat(LiveWallpaperService.KEY_MOTION, config.motion)
                putBoolean(LiveWallpaperService.KEY_PAUSE_ON_BATTERY, config.pauseOnBattery)
            }
            .apply()
    }
}
```

## app/src/main/java/com/wallpaperstudio/app/ui/theme/Color.kt — satır 37–129 — ThemePalette şeması ve saf siyah AMOLED token'ları.

```kotlin
data class ThemePalette(
    val mode: ThemeMode,
    val isDark: Boolean,
    val personality: ThemePersonality,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    /** Elevated surface ("surfaceHigh" in older code). */
    val elevatedSurface: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val onBackground: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
    val error: Color,
    /** Semantic success/warning are distinct from the decorative accent colours. */
    val success: Color,
    val warning: Color,
    val statusBar: Color = background,
    val navigationBar: Color = background,
    val cardRadius: Dp = 20.dp,
    val controlRadius: Dp = 14.dp,
    val cardElevation: Dp = 0.dp,
    val borderAlpha: Float = 0.10f
) {
    /** Backwards-compatible alias used by older components. */
    val surfaceHigh: Color get() = elevatedSurface
}

/** Midnight Violet — the design-kit default: deep navy, violet + cyan. */
private val MidnightViolet = ThemePalette(
    mode = ThemeMode.MIDNIGHT_VIOLET,
    isDark = true,
    personality = ThemePersonality.STANDARD,
    background = Color(0xFF0B0F1A),
    surface = Color(0xFF151A2B),
    surfaceVariant = Color(0xFF202842),
    elevatedSurface = Color(0xFF1C2340),
    primary = Color(0xFF7C5CFF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF4D3BB8),
    onPrimaryContainer = Color(0xFFF1EDFF),
    secondary = Color(0xFF00D4FF),
    onSecondary = Color(0xFF00202A),
    secondaryContainer = Color(0xFF0B3B4A),
    onSecondaryContainer = Color(0xFFD6FAFF),
    tertiary = Color(0xFFFFB86B),
    onTertiary = Color(0xFF3B2A00),
    onBackground = Color(0xFFF3F4FA),
    onSurfaceVariant = Color(0xFFAAB4CC),
    outline = Color(0xFF343D58),
    error = Color(0xFFFF6B78),
    success = Color(0xFF4ADE80),
    warning = Color(0xFFFFB454)
)

/** Pure AMOLED Black — true #000000, high contrast, minimal decoration. */
private val PureAmoledBlack = ThemePalette(
    mode = ThemeMode.AMOLED_PURE_BLACK,
    isDark = true,
    personality = ThemePersonality.AMOLED,
    background = Color(0xFF000000),
    surface = Color(0xFF080808),
    surfaceVariant = Color(0xFF121212),
    elevatedSurface = Color(0xFF121212),
    primary = Color(0xFF8B5CFF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF2E1B5E),
    onPrimaryContainer = Color(0xFFF3E8FF),
    secondary = Color(0xFF00D4FF),
    onSecondary = Color(0xFF00202A),
    secondaryContainer = Color(0xFF06333B),
    onSecondaryContainer = Color(0xFFD0FBFF),
    tertiary = Color(0xFFB26CFF),
    onTertiary = Color(0xFFFFFFFF),
    onBackground = Color(0xFFFFFFFF),
    onSurfaceVariant = Color(0xFFA8A8B5),
    outline = Color(0xFF222222),
    error = Color(0xFFFF5A6E),
    success = Color(0xFF3DDC97),
    warning = Color(0xFFFFB454),
    cardRadius = 14.dp,
    controlRadius = 10.dp,
    borderAlpha = 0.55f
)
```

## app/src/main/java/com/wallpaperstudio/app/ui/theme/Color.kt — satır 239–308 — Neon Cyber paleti ve yedi temalı registry.

```kotlin
/**
 * Neon Cyber — deep black/graphite with electric cyan, neon magenta and
 * electric purple. Distinct from Midnight Violet: near-black surfaces, high
 * chromatic accents and only controlled luminous borders (no full-page glow).
 */
private val NeonCyberpunk = ThemePalette(
    mode = ThemeMode.NEON_CYBER,
    isDark = true,
    personality = ThemePersonality.NEON,
    background = Color(0xFF050508),
    surface = Color(0xFF0C0C12),
    surfaceVariant = Color(0xFF141420),
    elevatedSurface = Color(0xFF141420),
    primary = Color(0xFF00E5FF),
    onPrimary = Color(0xFF001014),
    primaryContainer = Color(0xFF07343A),
    onPrimaryContainer = Color(0xFFCFFFFF),
    secondary = Color(0xFFFF35B8),
    onSecondary = Color(0xFF2B0024),
    secondaryContainer = Color(0xFF3A0B2A),
    onSecondaryContainer = Color(0xFFFFD9F7),
    tertiary = Color(0xFF9B5CFF),
    onTertiary = Color(0xFF1E0038),
    onBackground = Color(0xFFF5F1FF),
    onSurfaceVariant = Color(0xFFB9AFCF),
    outline = Color(0xFF2A2A3A),
    error = Color(0xFFFF4D6D),
    success = Color(0xFF00FFA3),
    warning = Color(0xFFFFC247),
    cardRadius = 18.dp,
    controlRadius = 14.dp,
    borderAlpha = 0.38f
)

/** One canonical registry — all seven themes, no duplicates. */
fun paletteFor(mode: ThemeMode): ThemePalette = when (mode) {
    ThemeMode.MIDNIGHT_VIOLET -> MidnightViolet
    ThemeMode.AMOLED_PURE_BLACK -> PureAmoledBlack
    ThemeMode.OCEAN_BLUE -> OceanBlue
    ThemeMode.EMERALD_FOREST -> EmeraldForest
    ThemeMode.SUNSET_AMBER -> SunsetAmber
    ThemeMode.LIGHT_GALLERY -> LightGallery
    ThemeMode.NEON_CYBER -> NeonCyberpunk
}

/** Exposes the active palette to shared components that need theme-specific effects. */
val LocalAppPalette = compositionLocalOf { MidnightViolet }

object AppThemeEffects {
    val personality: ThemePersonality @Composable get() = LocalAppPalette.current.personality
    val isNeon: Boolean @Composable get() = personality == ThemePersonality.NEON
    val isPureBlack: Boolean @Composable get() = personality == ThemePersonality.AMOLED

    val cardBorderColor: Color @Composable get() {
        val p = LocalAppPalette.current
        // Only Neon gets a luminous border; all other themes use a restrained outline.
        return if (p.personality == ThemePersonality.NEON) {
            p.primary.copy(alpha = p.borderAlpha)
        } else {
            p.outline.copy(alpha = p.borderAlpha)
        }
    }
}

/**
 * Theme-aware aliases. Screens use these so the same layout renders correctly
 * in all seven themes.
 */
object AppColors {
    val background: Color @Composable get() = MaterialTheme.colorScheme.background
```

## app/src/main/java/com/wallpaperstudio/app/ui/theme/Theme.kt — satır 20–108 — MaterialTheme + sistem barlarının tema uygulaması.

```kotlin
/** Single colour-scheme factory used by the app and by selector previews. */
fun colorSchemeFor(p: ThemePalette): ColorScheme = if (p.isDark) {
    darkColorScheme(
        primary = p.primary,
        onPrimary = p.onPrimary,
        primaryContainer = p.primaryContainer,
        onPrimaryContainer = p.onPrimaryContainer,
        secondary = p.secondary,
        onSecondary = p.onSecondary,
        secondaryContainer = p.secondaryContainer,
        onSecondaryContainer = p.onSecondaryContainer,
        tertiary = p.tertiary,
        onTertiary = p.onTertiary,
        background = p.background,
        surface = p.surface,
        surfaceVariant = p.surfaceVariant,
        onBackground = p.onBackground,
        onSurface = p.onBackground,
        onSurfaceVariant = p.onSurfaceVariant,
        outline = p.outline,
        error = p.error
    )
} else {
    lightColorScheme(
        primary = p.primary,
        onPrimary = p.onPrimary,
        primaryContainer = p.primaryContainer,
        onPrimaryContainer = p.onPrimaryContainer,
        secondary = p.secondary,
        onSecondary = p.onSecondary,
        secondaryContainer = p.secondaryContainer,
        onSecondaryContainer = p.onSecondaryContainer,
        tertiary = p.tertiary,
        onTertiary = p.onTertiary,
        background = p.background,
        surface = p.surface,
        surfaceVariant = p.surfaceVariant,
        onBackground = p.onBackground,
        onSurface = p.onBackground,
        onSurfaceVariant = p.onSurfaceVariant,
        outline = p.outline,
        error = p.error
    )
}

/** Shape personality: squared for terminal/industrial, rounded elsewhere. */
fun shapesFor(p: ThemePalette): Shapes = Shapes(
    extraSmall = RoundedCornerShape(p.controlRadius / 2),
    small = RoundedCornerShape(p.controlRadius),
    medium = RoundedCornerShape(p.cardRadius),
    large = RoundedCornerShape(p.cardRadius + 4.dp)
)

/**
 * Applies one of the seven complete themes. Every screen and shared Compose
 * component reads MaterialTheme / AppColors, so a theme change recomposes the
 * whole app immediately, without an activity restart. The preference is
 * persisted in DataStore by the caller.
 */
@Composable
fun WallpaperStudioTheme(
    themeMode: ThemeMode = ThemeMode.MIDNIGHT_VIOLET,
    content: @Composable () -> Unit
) {
    val palette = paletteFor(themeMode)
    CompositionLocalProvider(LocalAppPalette provides palette) {
        val view = LocalView.current
        if (!view.isInEditMode) {
            SideEffect {
                val window = (view.context as Activity).window
                window.statusBarColor = palette.statusBar.toArgb()
                window.navigationBarColor = palette.navigationBar.toArgb()
                WindowCompat.getInsetsController(window, view)
                    .isAppearanceLightStatusBars = !palette.isDark
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    WindowCompat.getInsetsController(window, view)
                        .isAppearanceLightNavigationBars = !palette.isDark
                }
            }
        }

        MaterialTheme(
            colorScheme = colorSchemeFor(palette),
            typography = typographyFor(themeMode),
            shapes = shapesFor(palette),
            content = content
        )
    }
}
```

## app/src/main/java/com/wallpaperstudio/app/ui/viewmodel/DailyViewModel.kt — satır 90–137 — Teşhis ve test rotasyonunun IO dispatcher'a alınması.

```kotlin
    suspend fun refreshHistory() {
        val since = System.currentTimeMillis() - 30L * 86_400_000L
        val items = withContext(Dispatchers.IO) {
            db.rotationHistoryDao().recent("static", since) +
                db.rotationHistoryDao().recent("live", since)
        }
        _history.value = items
    }

    suspend fun refreshDiagnostics() {
        refreshHistory()
        val infos = withContext(Dispatchers.IO) {
            runCatching {
                androidx.work.WorkManager.getInstance(getApplication())
                    .getWorkInfosForUniqueWork(AutoChangeWorker.WORK_NAME).get()
            }.getOrDefault(emptyList())
        }
        val periodic = infos.firstOrNull {
            it.tags.any { tag -> tag.startsWith(AutoChangeScheduler.CONFIG_TAG_PREFIX) }
        }
        _workSummary.value = when {
            periodic == null -> "Periyodik iş kayıtlı değil"
            else -> "Periyodik iş: ${periodic.state} · deneme=${periodic.runAttemptCount} · " +
                "ayar=${periodic.tags.first { it.startsWith(AutoChangeScheduler.CONFIG_TAG_PREFIX) }}"
        }
    }

    /** Same production pipeline and same saved target as the scheduled worker. */
    fun testRotationNow() {
        viewModelScope.launch {
            // Network, download, decode and WallpaperManager calls must not run
            // on the Main dispatcher — that caused an ANR on the physical device.
            val result = withContext(Dispatchers.IO) {
                DailyWallpaperRepository(getApplication()).rotate()
            }
            _lastTest.value = result
            refreshDiagnostics()
        }
    }

    fun changeWallpaperNow() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                AutoChangeScheduler.sync(getApplication())
                AutoChangeScheduler.triggerNow(getApplication())
            }
            refreshDiagnostics()
        }
```
