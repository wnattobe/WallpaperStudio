package com.wallpaperstudio.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wallpaperstudio.app.data.FavoritesRepository
import com.wallpaperstudio.app.data.prefs.SettingsRepository
import com.wallpaperstudio.app.domain.model.DownloadQuality
import com.wallpaperstudio.app.domain.model.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Non-rotation preferences. Wallpaper automation lives in DailyViewModel only. */
class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val settings = SettingsRepository(application)
    private val favRepo = FavoritesRepository(application)

    val downloadQuality: StateFlow<DownloadQuality> = settings.downloadQuality
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DownloadQuality.HIGH)

    val theme: StateFlow<ThemeMode> = settings.theme
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.MIDNIGHT_VIOLET)

    val collections = favRepo.observeCollections()

    fun setDownloadQuality(quality: DownloadQuality) {
        viewModelScope.launch { settings.setDownloadQuality(quality) }
    }

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { settings.setTheme(mode) }
    }

    fun createCollection(name: String, onDone: (Long) -> Unit) {
        viewModelScope.launch { onDone(favRepo.createCollection(name.trim())) }
    }

    fun renameCollection(id: Long, name: String) {
        viewModelScope.launch { favRepo.renameCollection(id, name.trim()) }
    }

    fun deleteCollection(id: Long) {
        viewModelScope.launch { favRepo.deleteCollection(id) }
    }

    fun clearCache(onDone: (Long) -> Unit) {
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) {
                com.wallpaperstudio.app.wallpaper.DownloadRepository(getApplication()).clearCache()
            }
            onDone(bytes)
        }
    }
}
