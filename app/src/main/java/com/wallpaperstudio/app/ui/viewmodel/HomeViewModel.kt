package com.wallpaperstudio.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wallpaperstudio.app.data.FavoritesRepository
import com.wallpaperstudio.app.data.prefs.SettingsRepository
import com.wallpaperstudio.app.domain.model.DailyWallpaperConfig
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** Home screen state: the single canonical rotation setting plus favorites. */
class HomeViewModel(
    settingsRepository: SettingsRepository,
    @Suppress("UNUSED_PARAMETER") favRepo: FavoritesRepository
) : ViewModel() {

    val rotation: StateFlow<DailyWallpaperConfig> = settingsRepository.dailyWallpaper
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DailyWallpaperConfig())
}
