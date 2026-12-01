package com.wallpaperstudio.app.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.Composable
import com.wallpaperstudio.app.ui.viewmodel.CatalogViewModel
import com.wallpaperstudio.app.ui.viewmodel.DailyViewModel
import com.wallpaperstudio.app.ui.viewmodel.HomeViewModel
import com.wallpaperstudio.app.ui.viewmodel.SettingsViewModel

/** Convenience accessors that build each screen's VM against the app container. */
object ViewModels {

    @Composable
    fun catalog(): CatalogViewModel {
        val app = com.wallpaperstudio.app.WallpaperStudioApp.app
        return viewModel(factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                CatalogViewModel(com.wallpaperstudio.app.data.FavoritesRepository(app)) as T
        })
    }

    @Composable
    fun home(): HomeViewModel {
        val app = com.wallpaperstudio.app.WallpaperStudioApp.app
        return viewModel(factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                HomeViewModel(
                    com.wallpaperstudio.app.data.prefs.SettingsRepository(app),
                    com.wallpaperstudio.app.data.FavoritesRepository(app)
                ) as T
        })
    }

    @Composable
    fun daily(): DailyViewModel {
        val app = com.wallpaperstudio.app.WallpaperStudioApp.app
        return viewModel(factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                DailyViewModel(app) as T
        })
    }

    @Composable
    fun settings(): SettingsViewModel {
        val app = com.wallpaperstudio.app.WallpaperStudioApp.app
        return viewModel(factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                SettingsViewModel(app) as T
        })
    }
}