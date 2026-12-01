package com.wallpaperstudio.app.ui.screens
import com.wallpaperstudio.app.ui.theme.AppColors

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wallpaperstudio.app.domain.model.WallpaperItem
import com.wallpaperstudio.app.ui.components.ModeCard
import com.wallpaperstudio.app.ui.components.SectionHeader
import com.wallpaperstudio.app.ui.components.WallpaperCard
import com.wallpaperstudio.app.ui.navigation.Destination
import com.wallpaperstudio.app.ui.navigation.ViewModels
import com.wallpaperstudio.app.ui.navigation.Routes
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.wallpaperstudio.app.domain.model.MuseumArtwork
import com.wallpaperstudio.app.domain.model.MuseumSourceId
import com.wallpaperstudio.app.museum.MuseumGraph
import com.wallpaperstudio.app.museum.MuseumRotation
import com.wallpaperstudio.app.ui.components.MuseumImage
import com.wallpaperstudio.app.ui.components.ArtworkImage

@Composable
fun HomeScreen(
    onSearch: () -> Unit,
    onOpenWallpaper: (Long) -> Unit,
    onMode: (String) -> Unit,
    onSeeStory: (Long) -> Unit,
    onOpenRotation: () -> Unit,
    onOpenMuseum: () -> Unit,
    onOpenMuseumArtwork: (MuseumSourceId, String) -> Unit
) {
    val catalogVm = ViewModels.catalog()
    val dailyVm = ViewModels.daily()
    val rotation by dailyVm.wallpaper.collectAsState()
    val today = catalogVm.todayArtwork

    var museumItems by remember { mutableStateOf(emptyList<MuseumArtwork>()) }
    var museumLoading by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        museumItems = withContext(Dispatchers.IO) {
            runCatching { MuseumGraph.catalog.featured(perSource = 4) }
                .getOrDefault(emptyList())
                .filter { it.source in MuseumRotation.museumSources && it.hasImage }
                .distinctBy { it.key }
                .take(8)
        }
        museumLoading = false
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        item { HomeHeader(onSearch = onSearch) }

        // Günün Sanat Eseri
        item {
            SectionHeader("Günün eseri")
            ArtworkOfDayCard(
                artwork = today,
                onStory = { onSeeStory(today.id) },
                onOpen = { onSeeStory(today.id) }
            )
        }

        item { SectionHeader("Modlar") }
        item { ModeGrid(onMode = onMode) }

        item {
            AutoChangeStatusCard(
                enabled = rotation.enabled,
                detail = if (rotation.enabled) {
                    "Açık · ${rotation.frequency.label} · ${rotation.sourceKeys.size + rotation.localSourceKeys.size} kaynak"
                } else {
                    "Kapalı · dokunarak ayarla"
                },
                onClick = onOpenRotation,
                onEnabledChange = { enabled ->
                    dailyVm.updateWallpaper { it.copy(enabled = enabled) }
                }
            )
        }

        // Open-access museum collection preview
        item {
            SectionHeader("Müze Fotoğrafları")
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Açık erişimli müze eserleri",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onOpenMuseum) {
                    Text("Tümünü gör", color = AppColors.secondary)
                }
            }
        }
        item {
            if (museumLoading) {
                Box(
                    Modifier.fillMaxWidth().height(224.dp).padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = AppColors.primary, strokeWidth = 2.dp)
                }
            } else if (museumItems.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = AppColors.surfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                ) {
                    Text(
                        "Müze eserleri yüklenemedi. Galeriden yeniden deneyebilirsin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(museumItems, key = { it.key }) { art ->
                        MuseumRailCard(
                            artwork = art,
                            onClick = { onOpenMuseumArtwork(art.source, art.sourceId) }
                        )
                    }
                }
            }
        }

        // Popüler / Sana özel raylar
        item { SectionHeader("Sana Özel") }
        item { WallpaperRail(items = catalogVm.recommended, onOpenWallpaper = onOpenWallpaper) }
        item { SectionHeader("Popüler") }
        item { WallpaperRail(items = catalogVm.featured, onOpenWallpaper = onOpenWallpaper) }
    }
}

@Composable
private fun HomeHeader(onSearch: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(shape = RoundedCornerShape(12.dp), color = AppColors.primary) {
            Box(Modifier.size(40.dp).padding(8.dp)) {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = AppColors.onBackground)
            }
        }
        Column(Modifier.padding(start = 12.dp), verticalArrangement = Arrangement.Center) {
            Text("Wallpaper Studio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Duvar kâğıdı stüdyon", style = MaterialTheme.typography.bodySmall, color = AppColors.onBackground.copy(alpha = 0.7f))
        }
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onSearch) {
            Icon(Icons.Rounded.Search, contentDescription = "Ara", tint = AppColors.onBackground)
        }
    }
}

@Composable
private fun ArtworkOfDayCard(
    artwork: com.wallpaperstudio.app.domain.model.DailyArtwork,
    onStory: () -> Unit,
    onOpen: () -> Unit
) {
    val corner = RoundedCornerShape(24.dp)
    Surface(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(corner)
            .clickable(onClick = onOpen),
        shape = corner,
        color = AppColors.surface,
        tonalElevation = 1.dp
    ) {
        Column {
            ArtworkImage(
                uri = artwork.imageUri,
                contentDescription = "${artwork.title} — ${artwork.artist}",
                cornerRadius = 20.dp,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        artwork.title,
                        color = AppColors.onBackground,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "${artwork.artist} · ${artwork.year}",
                        color = AppColors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(onClick = onStory) {
                    Text("Hikâyeyi gör", color = AppColors.primary, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun ModeGrid(onMode: (String) -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ModeCard("Klasik", "Yüksek çözünürlüklü görseller", Icons.Rounded.Image,
                AppColors.primary, { onMode(Destination.EXPLORE.route) }, Modifier.weight(1f).heightIn(min = 126.dp))
            ModeCard("Daily Art", "Günün eseri ve galerisi", Icons.Rounded.Palette,
                AppColors.tertiary, { onMode(Routes.GALLERY) }, Modifier.weight(1f).heightIn(min = 126.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ModeCard("Canlı", "Video ve cihaz içi efektler", Icons.Rounded.Movie,
                AppColors.secondary, { onMode(Destination.LIVE.route) }, Modifier.weight(1f).heightIn(min = 126.dp))
            ModeCard("3D Derinlik", "Hafif parallax hissi", Icons.Rounded.Layers,
                AppColors.primary, { onMode("depth") }, Modifier.weight(1f).heightIn(min = 126.dp))
        }
    }
}

@Composable
private fun AutoChangeStatusCard(
    enabled: Boolean,
    detail: String,
    onClick: () -> Unit,
    onEnabledChange: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = AppColors.surfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = RoundedCornerShape(12.dp), color = if (enabled) AppColors.primary else AppColors.surface) {
                Box(Modifier.size(40.dp).padding(8.dp)) {
                    Icon(
                        Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = if (enabled) AppColors.onBackground else AppColors.onBackground.copy(alpha = 0.6f)
                    )
                }
            }
            Column(Modifier.padding(start = 12.dp).weight(1f)) {
                Text("Günlük Duvar Kâğıdı", style = MaterialTheme.typography.titleMedium)
                Text(
                    detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.onBackground.copy(alpha = 0.75f)
                )
            }
            Switch(checked = enabled, onCheckedChange = onEnabledChange)
        }
    }
}

@Composable
private fun MuseumRailCard(artwork: MuseumArtwork, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.width(158.dp).heightIn(min = 248.dp).clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = AppColors.surface
    ) {
        Column {
            Box(Modifier.fillMaxWidth().height(138.dp).clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))) {
                MuseumImage(
                    url = artwork.thumbUrl,
                    contentDescription = "${artwork.title} — ${artwork.artist}",
                    contentScale = ContentScale.Crop,
                    label = artwork.source.shortLabel,
                    title = artwork.title,
                    artist = artwork.artist,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                Text(
                    artwork.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = AppColors.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    artwork.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    artwork.source.shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = AppColors.tertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun WallpaperRail(
    items: List<WallpaperItem>,
    onOpenWallpaper: (Long) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(items, key = { it.id }) { item ->
            WallpaperCard(
                item = item,
                onClick = { onOpenWallpaper(item.id) },
                modifier = Modifier.width(160.dp).height(280.dp)
            )
        }
    }
}
