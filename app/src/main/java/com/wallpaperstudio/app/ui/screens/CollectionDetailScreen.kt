package com.wallpaperstudio.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wallpaperstudio.app.data.FavoritesRepository
import com.wallpaperstudio.app.data.SampleWallpapers
import com.wallpaperstudio.app.ui.components.WallpaperCard
import com.wallpaperstudio.app.ui.navigation.ViewModels
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.produceState

/**
 * Wallpapers in a single collection. Add/remove is done via the long-press
 * favorite toggle path reusing the same cards; removing happens through the
 * detail "Koleksiyona Ekle" flow. State is Room-backed.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionDetailScreen(
    collectionId: Long,
    onBack: () -> Unit,
    onOpenWallpaper: (Long) -> Unit,
    onAddWallpaper: () -> Unit
) {
    val context = LocalContext.current
    val repo = remember { FavoritesRepository(context) }
    val ids by repo.observeCollectionWallpapers(collectionId).collectAsState(initial = emptyList())
    val items = ids.mapNotNull { SampleWallpapers.byId(it) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Koleksiyon") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                }
            )
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            if (items.isEmpty()) {
                EmptyState(
                    title = "Koleksiyon boş",
                    body = "Duvar kâğıdı detayından 'Koleksiyona Ekle' ile ekleyebilirsin."
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(items, key = { it.id }) { item ->
                        WallpaperCard(
                            item = item,
                            onClick = { onOpenWallpaper(item.id) },
                            onFavoriteClick = { },
                            modifier = Modifier.height(260.dp)
                        )
                    }
                }
            }
        }
    }
}