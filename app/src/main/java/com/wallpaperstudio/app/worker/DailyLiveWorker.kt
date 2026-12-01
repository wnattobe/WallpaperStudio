package com.wallpaperstudio.app.worker

import android.app.WallpaperManager
import android.content.Context
import android.os.PowerManager
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.wallpaperstudio.app.data.local.AppDatabase
import com.wallpaperstudio.app.data.local.RotationHistoryEntity
import com.wallpaperstudio.app.data.prefs.SettingsRepository
import com.wallpaperstudio.app.live.LiveConfigStore
import com.wallpaperstudio.app.live.LiveWallpaperService
import com.wallpaperstudio.app.motion.MotionMedia
import com.wallpaperstudio.app.motion.MotionRegistry
import com.wallpaperstudio.app.motion.MotionSourceId
import com.wallpaperstudio.app.museum.MuseumGraph
import kotlinx.coroutines.flow.first
import java.io.File

/**
 * Rotates an already-active Wallpaper Studio live wallpaper. It never changes the
 * system wallpaper component: if another live wallpaper is active, the worker
 * exits and the UI asks the user through the normal Android install flow.
 */
class DailyLiveWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val repo = SettingsRepository(applicationContext)
        val config = repo.dailyLive.first()
        if (!config.enabled) return Result.success()
        if (config.pauseOnBatterySaver &&
            applicationContext.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true
        ) return Result.success()

        val active = WallpaperManager.getInstance(applicationContext).wallpaperInfo?.component
        if (active?.className != LiveWallpaperService::class.java.name) {
            // Do not silently replace a user's current live wallpaper component.
            return Result.success()
        }

        val candidates = mutableListOf<MotionMedia>()
        for (source in MotionRegistry.sources(MuseumGraph.http)) {
            if (source.id.key !in config.sourceKeys) continue
            runCatching { source.featured(3) }.getOrNull()?.let(candidates::addAll)
        }
        val current = LiveConfigStore.read(applicationContext)
        if (config.includeUserVideos && !current.videoUri.isNullOrBlank() && !current.isEffect) {
            candidates += MotionMedia(
                key = "user:${current.videoUri}",
                source = MotionSourceId.USER,
                sourceId = current.videoUri,
                title = "Kullanıcı videosu",
                creator = "Kullanıcı",
                posterUrl = null,
                mediaUrl = current.videoUri,
                mimeType = "video/mp4",
                durationLabel = "",
                width = 0,
                height = 0,
                license = "Kullanıcıya ait",
                attribution = "Kullanıcı videosu",
                sourceUrl = "",
                isDownloadable = false
            )
        }
        if (candidates.isEmpty()) return Result.retry()

        val db = AppDatabase.get(applicationContext)
        val since = System.currentTimeMillis() - DailyRotationEngine.DUPLICATE_WINDOW_DAYS * 86_400_000L
        val history = db.rotationHistoryDao().recent("live", since)
        val chosen = DailyRotationEngine.pick(
            candidates = candidates,
            recent = history,
            strategy = com.wallpaperstudio.app.domain.model.RotationStrategy.BALANCED,
            keyOf = { it.key },
            providerOf = { it.source.key },
            categoryOf = { it.source.key }
        ) ?: return Result.success()

        val uri = if (chosen.isDownloadable && chosen.mediaUrl.startsWith("http")) {
            val bytes = runCatching {
                MuseumGraph.http.getBytes(
                    chosen.mediaUrl,
                    mapOf("User-Agent" to "WallpaperStudio/1.0 (personal Android wallpaper app; daily live)")
                )
            }.getOrNull() ?: return Result.retry()
            if (bytes.isEmpty() || bytes.size > MAX_VIDEO_BYTES) return Result.retry()
            val folder = File(applicationContext.filesDir, "live-daily").apply { mkdirs() }
            val file = File(folder, "${chosen.source.key}-${chosen.sourceId}.mp4")
            runCatching { file.writeBytes(bytes) }.getOrNull() ?: return Result.retry()
            "file://${file.absolutePath}"
        } else {
            chosen.mediaUrl
        }

        // Update the persistent config in place; the running service observes
        // SharedPreferences and swaps the player without changing the component.
        LiveConfigStore.write(
            applicationContext,
            LiveConfigStore.read(applicationContext).copy(
                kind = LiveWallpaperService.KIND_VIDEO,
                videoUri = uri,
                mute = config.mute,
                pauseOnBattery = config.pauseOnBatterySaver
            )
        )
        db.rotationHistoryDao().insert(
            RotationHistoryEntity(
                contentType = "live",
                providerId = chosen.source.key,
                remoteItemId = chosen.sourceId,
                contentHash = chosen.key,
                category = chosen.source.key
            )
        )
        return Result.success()
    }

    companion object {
        const val WORK_NAME = "daily_live_work"
        private const val MAX_VIDEO_BYTES = 60L * 1024 * 1024
    }
}
