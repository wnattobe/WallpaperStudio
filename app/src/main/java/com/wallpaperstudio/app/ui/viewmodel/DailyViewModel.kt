package com.wallpaperstudio.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.wallpaperstudio.app.data.FavoritesRepository
import com.wallpaperstudio.app.data.local.AppDatabase
import com.wallpaperstudio.app.data.local.RotationHistoryEntity
import com.wallpaperstudio.app.data.prefs.RotationStatusStore
import com.wallpaperstudio.app.data.prefs.SettingsRepository
import com.wallpaperstudio.app.domain.model.DailyLiveConfig
import com.wallpaperstudio.app.domain.model.DailyWallpaperConfig
import com.wallpaperstudio.app.museum.MuseumGraph
import com.wallpaperstudio.app.wallpaper.DailyWallpaperRepository
import com.wallpaperstudio.app.wallpaper.RotationResult
import com.wallpaperstudio.app.worker.AutoChangeScheduler
import com.wallpaperstudio.app.worker.AutoChangeWorker
import com.wallpaperstudio.app.worker.DailyLiveScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import com.wallpaperstudio.app.util.suspendRunCatching

/** Holds both daily experiences; updates are persisted immediately. */
class DailyViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = SettingsRepository(app)
    private val db = AppDatabase.get(app)
    private val statusStore = RotationStatusStore(app)
    private val favRepo = FavoritesRepository(app)
    private val settingsMutex = Mutex()

    var isRotating by mutableStateOf(false)
        private set
    var isSaving by mutableStateOf(false)
        private set
    var saveMessage by mutableStateOf("")
        private set

    val wallpaper: StateFlow<DailyWallpaperConfig> = repo.dailyWallpaper.stateIn(
        viewModelScope, SharingStarted.Eagerly, DailyWallpaperConfig()
    )
    val live: StateFlow<DailyLiveConfig> = repo.dailyLive.stateIn(
        viewModelScope, SharingStarted.Eagerly, DailyLiveConfig()
    )
    val providerStates = MuseumGraph.credentials.states
    val collections = favRepo.observeCollections()
    val migrationNotes: StateFlow<String> = repo.migrationNotes.stateIn(
        viewModelScope, SharingStarted.Eagerly, ""
    )

    private val _history = mutableStateOf<List<RotationHistoryEntity>>(emptyList())
    val history: List<RotationHistoryEntity> get() = _history.value

    private val _workSummary = mutableStateOf("WorkManager durumu okunuyor…")
    val workSummary: String get() = _workSummary.value

    private val _lastTest = mutableStateOf<RotationResult?>(null)
    val lastTest: RotationResult? get() = _lastTest.value

    val rotationStatus = statusStore.status

    init {
        viewModelScope.launch { refreshDiagnostics() }
    }

    fun updateWallpaper(block: (DailyWallpaperConfig) -> DailyWallpaperConfig) {
        viewModelScope.launch {
            suspendRunCatching {
                settingsMutex.withLock {
                    withContext(Dispatchers.IO) {
                        repo.updateDailyWallpaper(block)
                        AutoChangeScheduler.sync(getApplication())
                    }
                }
            }.onFailure {
                saveMessage = "Ayar kaydedilemedi: ${it.message}"
            }
        }
    }

    /** Explicit save action: settings are already persisted; this reconciles WorkManager. */
    fun commitSettings() {
        if (isSaving) return
        isSaving = true
        viewModelScope.launch {
            try {
                suspendRunCatching {
                    settingsMutex.withLock {
                        withContext(Dispatchers.IO) { AutoChangeScheduler.sync(getApplication()) }
                    }
                    refreshDiagnostics()
                }.onSuccess {
                    saveMessage = "Ayarlar kaydedildi · zamanlayıcı doğrulandı"
                }.onFailure {
                    saveMessage = "Kaydetme başarısız: ${it.message}"
                }
            } finally {
                isSaving = false
            }
        }
    }

    fun updateLive(block: (DailyLiveConfig) -> DailyLiveConfig) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repo.updateDailyLive(block)
                DailyLiveScheduler.sync(getApplication())
            }
        }
    }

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
            !it.state.isFinished &&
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
        if (isRotating) return
        isRotating = true
        viewModelScope.launch {
            // Network, download, decode and WallpaperManager calls must not run
            // on the Main dispatcher — that caused an ANR on the physical device.
            try {
                suspendRunCatching {
                    settingsMutex.withLock { /* Wait for pending settings writes. */ }
                    val result = withContext(Dispatchers.IO) {
                        DailyWallpaperRepository(getApplication()).rotate()
                    }
                    _lastTest.value = result
                    refreshDiagnostics()
                }.onFailure {
                    saveMessage = "Değiştirme başarısız: ${it.message}"
                }
            } finally {
                isRotating = false
            }
        }
    }

    fun changeWallpaperNow() {
        testRotationNow()
    }

    fun changeLiveNow() {
        DailyLiveScheduler.changeNow(getApplication(), live.value)
    }
}
