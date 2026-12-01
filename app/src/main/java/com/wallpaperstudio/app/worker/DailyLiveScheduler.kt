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
import com.wallpaperstudio.app.domain.model.DailyLiveConfig
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit
import kotlin.math.max

object DailyLiveScheduler {
    private const val MIN_PERIOD_MILLIS = 15 * 60 * 1000L

    suspend fun sync(context: Context) {
        val config = SettingsRepository(context).dailyLive.first()
        if (!config.enabled || config.frequency.hours <= 0) {
            WorkManager.getInstance(context).cancelUniqueWork(DailyLiveWorker.WORK_NAME)
            return
        }
        val request = PeriodicWorkRequestBuilder<DailyLiveWorker>(
            max(MIN_PERIOD_MILLIS, TimeUnit.HOURS.toMillis(config.frequency.hours.toLong())),
            TimeUnit.MILLISECONDS
        )
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            DailyLiveWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun changeNow(context: Context, config: DailyLiveConfig) {
        if (!config.enabled) return
        WorkManager.getInstance(context).enqueueUniqueWork(
            DailyLiveWorker.WORK_NAME + "_once",
            ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<DailyLiveWorker>().build()
        )
    }
}
