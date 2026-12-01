package com.wallpaperstudio.app.ui.screens
import com.wallpaperstudio.app.ui.theme.AppColors

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wallpaperstudio.app.data.FavoritesRepository
import com.wallpaperstudio.app.data.SampleArtwork
import com.wallpaperstudio.app.domain.model.DailyArtwork
import com.wallpaperstudio.app.domain.model.MuseumArtwork
import com.wallpaperstudio.app.domain.model.MuseumSourceId
import com.wallpaperstudio.app.museum.MuseumGraph
import com.wallpaperstudio.app.ui.components.MuseumImage
import com.wallpaperstudio.app.ui.components.WallpaperAsyncImage
import com.wallpaperstudio.app.ui.components.WallpaperCard
import com.wallpaperstudio.app.ui.components.ScreenHeader
import com.wallpaperstudio.app.ui.navigation.ViewModels

/**
 * Favorites grid. Wallpapers and Daily Art artworks are favorited in the same
 * Room table, so both kinds are shown here: wallpapers as usual cards, artworks
 * with their bundled painting. State is Room-backed and updates live.
 */
@Composable
fun FavoritesScreen(
    onOpenWallpaper: (Long) -> Unit,
    onOpenArt: (Long) -> Unit,
    onOpenMuseumArtwork: (MuseumSourceId, String) -> Unit = { _, _ -> },
    onExplore: () -> Unit = {}
) {
    val context = LocalContext.current
    val catalogVm = ViewModels.catalog()
    val items by catalogVm.items.collectAsState()
    val favorites = items.filter { it.isFavorite }

    val favRepo = remember { FavoritesRepository(context) }
    val favoriteIds by favRepo.observeFavoriteIds().collectAsState(initial = emptyList())
    val artFavorites = SampleArtwork.gallery.filter { it.id in favoriteIds }

    // Museum favorites are stored with their metadata so they render offline.
    val museumRepo = remember { MuseumGraph.favorites(context) }
    val museumFavorites by museumRepo.observeAll().collectAsState(initial = emptyList())

    if (favorites.isEmpty() && artFavorites.isEmpty() && museumFavorites.isEmpty()) {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader("Favoriler", "Kaydettiklerin burada")
            EmptyState(
                title = "Henüz favorin yok",
                body = "Beğendiğin duvar kâğıtlarını ve sanat eserlerini kalbe dokunarak kaydet.",
                modifier = Modifier.weight(1f),
                actionLabel = "Keşfet",
                onAction = onExplore
            )
        }
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 164.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "favorites-heading", span = { GridItemSpan(maxLineSpan) }) {
            ScreenHeader("Favoriler", "Kaydettiklerin burada", modifier = Modifier.padding(start = 0.dp, end = 0.dp))
        }
        item(key = "header-art", span = { GridItemSpan(maxLineSpan) }) {
            if (artFavorites.isNotEmpty()) {
                Text(
                    "Daily Art",
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.onBackground,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
        }
        items(artFavorites, key = { "art-${it.id}" }) { art ->
            ArtFavoriteCard(
                artwork = art,
                onClick = { onOpenArt(art.id) },
                onRemove = { catalogVm.toggleFavorite(art.id) }
            )
        }
        item(key = "header-museum", span = { GridItemSpan(maxLineSpan) }) {
            if (museumFavorites.isNotEmpty()) {
                Text(
                    "Müze galerisi",
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.onBackground,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                )
            }
        }
        items(museumFavorites, key = { "museum-${it.key}" }) { art ->
            MuseumFavoriteCard(
                artwork = art,
                onClick = { onOpenMuseumArtwork(art.source, art.sourceId) }
            )
        }
        item(key = "header-wallpapers", span = { GridItemSpan(maxLineSpan) }) {
            if (favorites.isNotEmpty() && artFavorites.isNotEmpty()) {
                Text(
                    "Duvar kâğıtları",
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.onBackground,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                )
            }
        }
        items(favorites, key = { it.id }) { item ->
            WallpaperCard(
                item = item,
                onClick = { onOpenWallpaper(item.id) },
                onFavoriteClick = { catalogVm.toggleFavorite(item.id) },
                modifier = Modifier.height(260.dp)
            )
        }
    }
}

/** Favorited artwork card: the real painting plus title/artist and a remove heart. */
@Composable
private fun ArtFavoriteCard(
    artwork: DailyArtwork,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Surface(
        modifier = Modifier.height(260.dp),
        shape = shape,
        color = AppColors.surface
    ) {
        Box(Modifier.fillMaxSize().clip(shape).clickable(onClick = onClick)) {
            WallpaperAsyncImage(
                uri = artwork.imageUri,
                contentDescription = "${artwork.title} — ${artwork.artist}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            IconButton(
                onClick = onRemove,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(48.dp)
                    .background(Color.Black.copy(alpha = 0.42f), CircleShape)
            ) {
                Icon(
                    Icons.Rounded.Favorite,
                    contentDescription = "Favorilerden çıkar",
                    tint = AppColors.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(10.dp)
            ) {
                Text(
                    artwork.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = FontFamily.Serif,
                    color = AppColors.onBackground,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                Text(
                    artwork.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.onBackground.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Favorited museum artwork: thumbnail + title/artist + museum badge. */
@Composable
private fun MuseumFavoriteCard(
    artwork: MuseumArtwork,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Surface(
        modifier = Modifier.height(260.dp),
        shape = shape,
        color = AppColors.surface
    ) {
        Box(Modifier.fillMaxSize().clip(shape).clickable(onClick = onClick)) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(AppColors.surfaceVariant)
            ) {
                MuseumImage(
                    url = artwork.thumbUrl,
                    contentDescription = "${artwork.title} — ${artwork.artist}",
                    contentScale = ContentScale.Crop,
                    label = artwork.source.shortLabel,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(10.dp)
            ) {
                Text(
                    artwork.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = FontFamily.Serif,
                    color = AppColors.onBackground,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                Text(
                    artwork.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.onBackground.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                Text(
                    artwork.source.shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = AppColors.tertiary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun EmptyState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(shape = RoundedCornerShape(20.dp), color = AppColors.surfaceVariant) {
            Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                Icon(
                    androidx.compose.material.icons.Icons.Rounded.Favorite,
                    contentDescription = null,
                    tint = AppColors.primary,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
        Text(title, style = MaterialTheme.typography.titleMedium, color = AppColors.onBackground)
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = AppColors.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp).fillMaxWidth(),
            softWrap = true,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction, modifier = Modifier.height(48.dp)) {
                Text(actionLabel)
            }
        }
    }
}
