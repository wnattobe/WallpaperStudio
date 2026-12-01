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
