package com.wallpaperstudio.app

import android.app.WallpaperManager
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.WorkManager
import androidx.work.NetworkType
import com.wallpaperstudio.app.data.local.AppDatabase
import com.wallpaperstudio.app.data.prefs.SettingsRepository
import com.wallpaperstudio.app.domain.model.DailyLiveConfig
import com.wallpaperstudio.app.domain.model.DailyWallpaperConfig
import com.wallpaperstudio.app.domain.model.RotationFrequency
import com.wallpaperstudio.app.ui.viewmodel.DailyViewModel
import com.wallpaperstudio.app.wallpaper.DailyWallpaperRepository
import com.wallpaperstudio.app.worker.AutoChangeScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import androidx.lifecycle.viewModelScope
import org.junit.Assert.*
import org.junit.Test
import org.junit.BeforeClass
import org.junit.AfterClass

/** Real DataStore, WorkManager and WallpaperManager; never clears user data. */
class DailyRotationDeviceTest {
    companion object {
        private lateinit var savedConfig: DailyWallpaperConfig

        @JvmStatic @BeforeClass
        fun pauseScheduledRotationDuringTests() = runBlocking {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val repo = SettingsRepository(context)
            savedConfig = repo.dailyWallpaper.first()
            repo.setDailyWallpaper(savedConfig.copy(enabled = false))
            AutoChangeScheduler.sync(context)
        }

        @JvmStatic @AfterClass
        fun restoreUserSettings() = runBlocking {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            SettingsRepository(context).setDailyWallpaper(savedConfig)
            AutoChangeScheduler.sync(context)
        }
    }

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val app get() = instrumentation.targetContext.applicationContext as WallpaperStudioApp

    @Test
    fun remoteJobsDeclareNetworkAccessAndLocalJobsWorkOffline() {
        assertEquals(NetworkType.CONNECTED, AutoChangeScheduler.constraints(
            DailyWallpaperConfig(sourceKeys = setOf("cleveland"))
        ).requiredNetworkType)
        assertEquals(NetworkType.UNMETERED, AutoChangeScheduler.constraints(
            DailyWallpaperConfig(sourceKeys = setOf("cleveland"), wifiOnly = true)
        ).requiredNetworkType)
        assertEquals(NetworkType.NOT_REQUIRED, AutoChangeScheduler.constraints(
            DailyWallpaperConfig(localSourceKeys = setOf("local:daily_art"), wifiOnly = true)
        ).requiredNetworkType)
    }

    @Test
    fun concurrentWallpaperEditsAreNotLost() = runBlocking {
        val repo = SettingsRepository(app)
        val original = repo.dailyWallpaper.first()
        try {
            repo.setDailyWallpaper(DailyWallpaperConfig())
            AutoChangeScheduler.sync(app)
            coroutineScope {
                repeat(30) { index ->
                    launch(Dispatchers.Default) {
                        repo.updateDailyWallpaper { it.copy(sourceKeys = it.sourceKeys + "test-$index") }
                    }
                }
            }
            assertEquals((0 until 30).map { "test-$it" }.toSet(), repo.dailyWallpaper.first().sourceKeys)
        } finally {
            repo.setDailyWallpaper(original)
            AutoChangeScheduler.sync(app)
        }
    }

    @Test
    fun concurrentLiveEditsAreNotLost() = runBlocking {
        val repo = SettingsRepository(app)
        val original = repo.dailyLive.first()
        try {
            repo.setDailyLive(DailyLiveConfig(enabled = false, sourceKeys = emptySet()))
            coroutineScope {
                repeat(20) { index ->
                    launch(Dispatchers.Default) {
                        repo.updateDailyLive { it.copy(sourceKeys = it.sourceKeys + "test-$index") }
                    }
                }
            }
            assertEquals((0 until 20).map { "test-$it" }.toSet(), repo.dailyLive.first().sourceKeys)
        } finally {
            repo.setDailyLive(original)
        }
    }

    @Test
    fun rapidViewModelEditsPersistTogether() = runBlocking {
        val repo = SettingsRepository(app)
        val original = repo.dailyWallpaper.first()
        var model: DailyViewModel? = null
        try {
            repo.setDailyWallpaper(DailyWallpaperConfig())
            AutoChangeScheduler.sync(app)
            instrumentation.runOnMainSync {
                model = DailyViewModel(app).also { vm ->
                    repeat(12) { index ->
                        vm.updateWallpaper { it.copy(sourceKeys = it.sourceKeys + "rapid-$index") }
                    }
                    vm.updateWallpaper { it.copy(frequency = RotationFrequency.EVERY_6) }
                    vm.updateWallpaper { it.copy(maxResolution = 1920) }
                    vm.commitSettings()
                }
            }
            val result = withTimeout(30_000) {
                repo.dailyWallpaper.first {
                    it.sourceKeys.size == 12 && it.frequency == RotationFrequency.EVERY_6 && it.maxResolution == 1920
                }
            }
            assertEquals((0 until 12).map { "rapid-$it" }.toSet(), result.sourceKeys)
            withTimeout(30_000) {
                while (model?.isSaving == true) kotlinx.coroutines.delay(50)
            }
            assertTrue(model?.saveMessage.orEmpty().contains("zamanlayıcı doğrulandı"))
        } finally {
            instrumentation.runOnMainSync { model?.viewModelScope?.cancel() }
            repo.setDailyWallpaper(original)
            AutoChangeScheduler.sync(app)
        }
    }

    @Test
    fun unchangedScheduleKeepsOneIdentityAndDisableCancelsIt() = runBlocking {
        val repo = SettingsRepository(app)
        val original = repo.dailyWallpaper.first()
        val manager = WorkManager.getInstance(app)
        try {
            // No sources: initial scheduling cannot change either wallpaper.
            repo.setDailyWallpaper(DailyWallpaperConfig(enabled = true))
            AutoChangeScheduler.sync(app)
            val first = manager.getWorkInfosForUniqueWork(AutoChangeScheduler.WORK_NAME).get()
                .single { !it.state.isFinished }
            repeat(3) { AutoChangeScheduler.sync(app) }
            val active = manager.getWorkInfosForUniqueWork(AutoChangeScheduler.WORK_NAME).get()
                .filter { !it.state.isFinished }
            assertEquals(1, active.size)
            assertEquals(first.id, active.single().id)
            repo.updateDailyWallpaper { it.copy(enabled = false) }
            AutoChangeScheduler.sync(app)
            assertTrue(manager.getWorkInfosForUniqueWork(AutoChangeScheduler.WORK_NAME).get()
                .none { !it.state.isFinished })
        } finally {
            repo.setDailyWallpaper(original)
            AutoChangeScheduler.sync(app)
        }
    }

    @Test
    fun savedSourcesRotateTwiceWithoutRepeatingAndPreserveLockScreen() = runBlocking {
        val repo = SettingsRepository(app)
        val original = savedConfig
        val manager = WallpaperManager.getInstance(app)
        val history = AppDatabase.get(app).rotationHistoryDao()
        try {
            // Keep the user's actual provider selection, limits and categories.
            val keys = mutableSetOf<String>()
            repeat(2) {
                val homeBefore = manager.getWallpaperId(WallpaperManager.FLAG_SYSTEM)
                val lockBefore = manager.getWallpaperId(WallpaperManager.FLAG_LOCK)
                val before = history.recent("static", 0).size
                val result = withTimeout(150_000) {
                    DailyWallpaperRepository(app).rotate(
                        configOverride = original.copy(enabled = true, pauseOnBatterySaver = false),
                        homeOnly = true
                    )
                }
                assertTrue("${result.stage}: ${result.message}", result.ok)
                assertTrue("Repeated wallpaper ${result.itemId}", keys.add(result.itemId))
                assertTrue(result.providerId in original.sourceKeys)
                assertNotEquals(homeBefore, manager.getWallpaperId(WallpaperManager.FLAG_SYSTEM))
                assertEquals(lockBefore, manager.getWallpaperId(WallpaperManager.FLAG_LOCK))
                assertEquals(before + 1, history.recent("static", 0).size)
                Log.i("WallpaperStudioDeviceTest", "rotation_ok item=${result.itemId} homeBefore=$homeBefore " +
                    "homeAfter=${manager.getWallpaperId(WallpaperManager.FLAG_SYSTEM)} lock=$lockBefore")
            }
        } finally {
            repo.setDailyWallpaper(original.copy(enabled = false))
        }
    }
}
