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

    /**
     * Single Coil loader for the whole app.
     *
     * Museum image hosts are behind bot protection: they want a browser-like
     * User-Agent and the referer of their own site (the Art Institute's IIIF
     * service answers 403 without it). An interceptor applies those headers to
     * every image request, and a disk cache keeps browsed thumbnails available
     * offline.
     */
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
    }

    companion object {
        lateinit var app: WallpaperStudioApp
            private set
    }
}

/** Adds the browser-style headers museum CDNs require for image downloads. */
private class MuseumImageHeaderInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val url = request.url.toString()
        val builder = request.newBuilder()
        // Overwrite — never append — so a request always carries exactly one set
        // of the headers the museum CDNs require.
        MuseumImageHeaders.browserHeaders(url).forEach { (name, value) ->
            builder.header(name, value)
        }
        return chain.proceed(builder.build())
    }
}
