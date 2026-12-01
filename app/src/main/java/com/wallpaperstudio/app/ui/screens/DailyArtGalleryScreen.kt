package com.wallpaperstudio.app.ui.screens
import com.wallpaperstudio.app.ui.theme.AppColors

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wallpaperstudio.app.data.SampleArtwork
import com.wallpaperstudio.app.data.SampleWallpapers
import com.wallpaperstudio.app.domain.model.DailyArtwork
import com.wallpaperstudio.app.ui.components.WallpaperAsyncImage
import com.wallpaperstudio.app.ui.components.WallpaperCard
import com.wallpaperstudio.app.ui.navigation.ViewModels

/**
 * Daily Art gallery: museum-style presentation of the artwork of the day, with
 * a serif art title, artist, year, movement and a story entry point. All
 * entries carry license/attribution metadata (see SampleArtwork).
 */
@Composable
fun DailyArtGalleryScreen(
    onOpenArt: (Long) -> Unit,
    onOpenWallpaper: (Long) -> Unit
) {
    val today = SampleArtwork.ofToday()

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        item {
            Text(
                "Günün Sanat Eseri",
                style = MaterialTheme.typography.headlineMedium,
                color = AppColors.onBackground,
                modifier = Modifier.padding(16.dp)
            )
            DailyHero(today = today, onClick = { onOpenArt(today.id) })
        }

        item {
            Text(
                "Sanatçıya göre",
                style = MaterialTheme.typography.titleMedium,
                color = AppColors.onBackground,
                modifier = Modifier.padding(16.dp)
            )
        }
        SampleArtwork.byArtist.forEach { (artist, works) ->
            item {
                ArtistRow(artist = artist, works = works, onOpenArt = onOpenArt)
            }
        }
    }
}

@Composable
private fun DailyHero(today: DailyArtwork, onClick: () -> Unit) {
    val corner = RoundedCornerShape(24.dp)
    Surface(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .height(320.dp)
            .clickable(onClick = onClick),
        shape = corner,
        color = Color.Transparent
    ) {
        Box(Modifier.fillMaxSize()) {
            WallpaperAsyncImage(
                uri = today.imageUri,
                contentDescription = today.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(16.dp)
            ) {
                Text(
                    today.title,
                    color = AppColors.onBackground,
                    style = MaterialTheme.typography.headlineSmall,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "${today.artist} · ${today.year} · ${today.movement}",
                    color = AppColors.onBackground.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
private fun ArtistRow(artist: String, works: List<DailyArtwork>, onOpenArt: (Long) -> Unit) {
    Column(Modifier.padding(bottom = 20.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(artist, style = MaterialTheme.typography.titleMedium, color = AppColors.onBackground, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = AppColors.onSurfaceVariant)
        }
        Spacer(Modifier.height(8.dp))
        androidx.compose.foundation.lazy.LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(works) { work ->
                Surface(
                    modifier = Modifier
                        .width(220.dp)
                        .height(280.dp)
                        .clickable { onOpenArt(work.id) },
                    shape = RoundedCornerShape(20.dp),
                    color = com.wallpaperstudio.app.ui.theme.AppColors.surface
                ) {
                    Column {
                        WallpaperAsyncImage(
                            uri = work.imageUri,
                            contentDescription = work.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                        )
                        Column(Modifier.padding(10.dp)) {
                            Text(
                                work.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = FontFamily.Serif,
                                color = AppColors.onBackground
                            )
                            Text(
                                work.year,
                                style = MaterialTheme.typography.bodySmall,
                                color = AppColors.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}