package com.wallpaperstudio.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wallpaperstudio.app.data.FavoritesRepository
import com.wallpaperstudio.app.data.SampleArtwork
import com.wallpaperstudio.app.data.SampleWallpapers
import com.wallpaperstudio.app.data.local.AppDatabase
import com.wallpaperstudio.app.domain.model.DailyArtwork
import com.wallpaperstudio.app.domain.model.WallpaperCategory
import com.wallpaperstudio.app.domain.model.WallpaperItem
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * Shared catalog + favorites state for Home and Explore. Combines the static
 * sample catalog with the live favorite ids from Room so the ♥ state stays
 * instantaneous and persistent.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CatalogViewModel(
    private val favRepo: FavoritesRepository
) : ViewModel() {

    private val query = MutableStateFlow("")

    /** Exposed so chips can render the active category. */
    val selectedCategory = MutableStateFlow(WallpaperCategory.ALL)

    val categories = SampleWallpapers.catalog

    /** Every catalog item with a live isFavorite flag. */
    val items: StateFlow<List<WallpaperItem>> =
        selectedCategory.flatMapLatest { cat ->
            favRepo.observeFavoriteIds().flatMapLatest { favIds ->
                query.map { q ->
                    filterItems(cat, favIds, q)
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val featured: List<WallpaperItem> = SampleWallpapers.featured
    val recommended: List<WallpaperItem> = SampleWallpapers.recommended
    val todayArtwork: DailyArtwork get() = SampleArtwork.ofToday()

    fun selectCategory(cat: WallpaperCategory) { selectedCategory.value = cat }
    fun setQuery(q: String) { query.value = q }

    fun toggleFavorite(wallpaperId: Long) {
        viewModelScope.launch {
            favRepo.toggleFavorite(wallpaperId)
        }
    }

    private fun filterItems(
        cat: WallpaperCategory,
        favIds: List<Long>,
        q: String
    ): List<WallpaperItem> {
        return SampleWallpapers.byCategory(cat)
            .filter { item -> q.isBlank() || item.title.contains(q, ignoreCase = true) }
            .map { item -> item.copy(isFavorite = item.id in favIds) }
    }
}