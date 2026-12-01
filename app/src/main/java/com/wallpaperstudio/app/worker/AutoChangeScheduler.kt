package com.wallpaperstudio.app.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.wallpaperstudio.app.data.prefs.SettingsRepository
import com.wallpaperstudio.app.domain.model.DailyWallpaperConfig
import com.wallpaperstudio.app.util.suspendRunCatching
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.TimeUnit
import kotlin.math.max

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
    const val CONFIG_TAG_PREFIX = "config_v4"

    private const val MIN_PERIOD_MILLIS = 15 * 60 * 1000L
    private val syncMutex = Mutex()

    private fun periodMillis(intervalHours: Int): Long =
        max(MIN_PERIOD_MILLIS, TimeUnit.HOURS.toMillis(max(1L, intervalHours.toLong())))

    /** Android must know that a background job needs network access. */
    fun constraints(config: DailyWallpaperConfig): Constraints = Constraints.Builder()
        .setRequiredNetworkType(
            when {
                config.sourceKeys.isEmpty() -> NetworkType.NOT_REQUIRED
                config.wifiOnly -> NetworkType.UNMETERED
                else -> NetworkType.CONNECTED
            }
        ).build()

    /** Pure and testable: identical configurations always produce one identical signature. */
    fun signature(config: DailyWallpaperConfig): String {
        val pool = config.sourceKeys + config.localSourceKeys
        return "$CONFIG_TAG_PREFIX:h=${config.frequency.hours}:w=${config.wifiOnly}:" +
            "p=${pool.sorted().joinToString("+")}"
    }

    suspend fun sync(context: Context) = syncMutex.withLock {
        val config = SettingsRepository(context).dailyWallpaper.first()
        if (!config.enabled || config.frequency.hours <= 0) {
            withContext(Dispatchers.IO) {
                WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME).result.get()
            }
            return@withLock
        }
        enqueue(context, config)
    }

    /** WorkManager's blocking ListenableFuture.get() must never run on Main. */
    private suspend fun enqueue(context: Context, config: DailyWallpaperConfig) {
        withContext(Dispatchers.IO) {
            val manager = WorkManager.getInstance(context)
            val wanted = signature(config)
            val existing = suspendRunCatching {
                manager.getWorkInfosForUniqueWork(WORK_NAME).get()
            }.getOrDefault(emptyList())
            val active = existing.firstOrNull { !it.state.isFinished }
            if (active != null && wanted in active.tags) {
                // Unchanged configuration: preserve the original schedule and window.
                return@withContext
            }
            val pool = config.sourceKeys + config.localSourceKeys
            val request = PeriodicWorkRequestBuilder<AutoChangeWorker>(
                periodMillis(config.frequency.hours), TimeUnit.MILLISECONDS
            )
                .setConstraints(constraints(config))
                .addTag(wanted)
                .addTag("pool=${pool.sorted().joinToString("+")}")
                .build()
            manager.enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            ).result.get()
        }
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    /** Debug-only immediate run; uses the same worker and the same production pipeline. */
    suspend fun triggerNow(context: Context) {
        val config = SettingsRepository(context).dailyWallpaper.first()
        val request = OneTimeWorkRequestBuilder<AutoChangeWorker>()
            .setConstraints(constraints(config))
            .addTag("manual_trigger")
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            WORK_NAME + "_once",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}
