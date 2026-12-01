package com.wallpaperstudio.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.wallpaperstudio.app.WallpaperStudioApp
import com.wallpaperstudio.app.data.FavoritesRepository
import com.wallpaperstudio.app.data.local.AppDatabase
import com.wallpaperstudio.app.domain.model.WallpaperItem
import com.wallpaperstudio.app.wallpaper.ApplyInteractor
import com.wallpaperstudio.app.wallpaper.ApplyResult
import com.wallpaperstudio.app.wallpaper.DownloadRepository
import com.wallpaperstudio.app.wallpaper.StaticWallpaperApplier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DetailViewModel(
    application: Application,
    private val item: WallpaperItem,
    private val favRepo: FavoritesRepository
) : AndroidViewModel(application) {

    private val _favorite = MutableStateFlow(item.isFavorite)
    val favorite: StateFlow<Boolean> = _favorite.asStateFlow()

    private val _appliedTarget = MutableStateFlow<StaticWallpaperApplier.Target?>(null)
    val appliedTarget: StateFlow<StaticWallpaperApplier.Target?> = _appliedTarget.asStateFlow()

    init {
        viewModelScope.launch {
            favRepo.isFavorite(item.id).collect { _favorite.value = it }
        }
    }

    fun toggleFavorite() {
        viewModelScope.launch { favRepo.toggleFavorite(item.id) }
    }

    /** Apply to a chosen target. The callback fires only with the real result. */
    fun apply(target: StaticWallpaperApplier.Target, onResult: (ApplyResult) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                ApplyInteractor(getApplication()).apply(item, target)
            }
            _appliedTarget.value = if (result is ApplyResult.Success) target else null
            onResult(result)
        }
    }

    fun download(onDone: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching<Boolean> {
                    val app = getApplication<Application>()
                    val downloader = DownloadRepository(app)
                    val bitmap = downloader.bitmapForDrop(item) ?: return@runCatching false
                    downloader.persistOffline(item, bitmap)
                    AppDatabase.get(app).wallpaperDao().upsert(downloader.asEntity(item, true))
                    true
                }.getOrDefault(false)
            }
            onDone(ok, if (ok) "İndirildi" else "İndirilemedi")
        }
    }

    companion object {
        /** Factory that injects the catalog item into the VM. */
        fun factory(item: WallpaperItem): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val app: Application = WallpaperStudioApp.app
                    return DetailViewModel(app, item, FavoritesRepository(app)) as T
                }
            }
    }
}