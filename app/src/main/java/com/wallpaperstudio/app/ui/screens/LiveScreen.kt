package com.wallpaperstudio.app.ui.screens
import com.wallpaperstudio.app.ui.theme.AppColors

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wallpaperstudio.app.data.SampleWallpapers
import com.wallpaperstudio.app.domain.model.LiveFilter
import com.wallpaperstudio.app.domain.model.WallpaperItem
import com.wallpaperstudio.app.live.LiveConfig
import com.wallpaperstudio.app.live.LiveConfigStore
import com.wallpaperstudio.app.live.LiveWallpaperService
import com.wallpaperstudio.app.ui.components.EffectPreviewDialog
import com.wallpaperstudio.app.ui.components.LiveSettingsDialog
import com.wallpaperstudio.app.ui.components.VideoPreview
import com.wallpaperstudio.app.ui.components.WallpaperAsyncImage
import com.wallpaperstudio.app.ui.components.installLiveWallpaper
import com.wallpaperstudio.app.ui.components.LiveBadge
import com.wallpaperstudio.app.ui.components.ScreenHeader

/**
 * Live wallpaper tab.
 *
 * Three distinct things live here, and the screen says so:
 *  1. animated effects included in Wallpaper Studio (rendered by the app's own
 *     Canvas engine — nothing to download, no third-party licence);
 *  2. a video the user picks from their own storage (Media3 playback, muted by
 *     default, persisted across restarts);
 *  3. static wallpapers, which are handled in the other tabs.
 *
 * Installation always ends in Android's own live-wallpaper preview so the user
 * confirms the change; the app never installs a wallpaper silently.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveScreen() {
    val context = LocalContext.current
    var filter by rememberSaveable { mutableStateOf(LiveFilter.RECOMMENDED) }
    var config by remember { mutableStateOf(LiveConfigStore.read(context)) }
    var previewKind by remember { mutableStateOf<String?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var videoError by remember { mutableStateOf<String?>(null) }

    fun update(next: LiveConfig) {
        config = next
        LiveConfigStore.write(context, next)
    }

    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        videoError = null
        val granted = runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }.isSuccess
        update(config.copy(kind = LiveWallpaperService.KIND_VIDEO, videoUri = uri.toString()))
        if (!granted) {
            videoError = "Video seçildi ancak kalıcı okuma izni alınamadı. " +
                "Uygulama yeniden başlatıldıktan sonra videoyu tekrar seçmen gerekebilir."
        } else {
            Toast.makeText(context, "Video seçildi ve kaydedildi", Toast.LENGTH_SHORT).show()
        }
    }

    // The SAF URI's last segment is opaque ("video:637"); show the real file name.
    val videoName = remember(config.videoUri) {
        config.videoUri?.let { uriValue ->
            val uri = Uri.parse(uriValue)
            runCatching {
                context.contentResolver.query(
                    uri,
                    arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
            }.getOrNull() ?: uri.lastPathSegment
        }
    }

    val allLive = SampleWallpapers.live()
    val effects = when (filter) {
        LiveFilter.PARTICLE -> allLive.filter { it.uri == "effect://particle" }
        LiveFilter.GRADIENT -> allLive.filter { it.uri == "effect://gradient" }
        LiveFilter.VIDEO, LiveFilter.GIF -> emptyList()
        LiveFilter.RECOMMENDED -> allLive
    }
    val showVideoPanel = filter == LiveFilter.VIDEO || filter == LiveFilter.GIF

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenHeader("Canlı", "Hareketli duvar kâğıtlarını önizle ve ayarla")

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(LiveFilter.entries) { f ->
                FilterChip(
                    selected = filter == f,
                    onClick = { filter = f },
                    label = { Text(f.label) }
                )
            }
        }

        Surface(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = AppColors.surfaceVariant
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = AppColors.secondary)
                Text(
                    if (showVideoPanel) {
                        "Videolar sessiz oynatılır; kurulum Android'in önizleme ekranında onaylanır."
                    } else {
                        "Efektler cihazında çizilir. Kurulumu Android'in önizleme ekranında onayla."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        if (showVideoPanel) {
            VideoPanel(
                config = config,
                videoName = videoName,
                error = videoError,
                onPick = { videoPicker.launch(arrayOf("video/*")) },
                onLoopChange = { update(config.copy(loop = it)) },
                onMuteChange = { update(config.copy(mute = it)) },
                onPreview = {
                    if (!config.hasVideo) {
                        videoError = "Önce bir video seç."
                    } else {
                        update(config.copy(kind = LiveWallpaperService.KIND_VIDEO))
                    }
                },
                onInstall = {
                    if (!config.hasVideo) {
                        videoError = "Video seçilmeden canlı duvar kâğıdı kurulamaz."
                    } else {
                        installLiveWallpaper(
                            context,
                            config.copy(kind = LiveWallpaperService.KIND_VIDEO)
                        )
                    }
                },
                onSettings = { showSettings = true }
            )
        }

        if (effects.isNotEmpty()) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    // Two effects per row, so a bounded height keeps the lazy grid
                    // usable inside the vertically scrolling tab.
                    .height((((effects.size + 1) / 2) * 330).dp)
            ) {
                items(effects, key = { it.id }) { item ->
                    LiveCard(
                        item = item,
                        selected = config.kind == effectKind(item) && config.isEffect,
                        onPreview = { previewKind = effectKind(item) },
                        onInstall = {
                            // Keep the user's video selection: switching to an effect
                            // must not forget which video they picked.
                            installLiveWallpaper(context, config.copy(kind = effectKind(item)))
                        },
                        onSettings = {
                            update(config.copy(kind = effectKind(item)))
                            showSettings = true
                        }
                    )
                }
            }
        } else if (!showVideoPanel) {
            EmptyState("Bu kategori için içerik yok", "Parçacık veya Gradient sekmesini dene.")
        }
    }

    previewKind?.let { kind ->
        EffectPreviewDialog(
            config = config.copy(kind = kind),
            onDismiss = { previewKind = null },
            onInstall = {
                previewKind = null
                installLiveWallpaper(context, config.copy(kind = kind))
            }
        )
    }

    if (showSettings) {
        LiveSettingsDialog(
            config = config,
            onDismiss = { showSettings = false },
            onSave = { saved ->
                update(saved)
                showSettings = false
            }
        )
    }
}

@Composable
private fun VideoPanel(
    config: LiveConfig,
    videoName: String?,
    error: String?,
    onPick: () -> Unit,
    onLoopChange: (Boolean) -> Unit,
    onMuteChange: (Boolean) -> Unit,
    onPreview: () -> Unit,
    onInstall: () -> Unit,
    onSettings: () -> Unit
) {
    Surface(
        modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = AppColors.surface
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                "Kendi videon",
                style = MaterialTheme.typography.titleMedium,
                color = AppColors.onBackground,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                "Android dosya seçici ile bir video seç. Seçim kaydedilir, uygulama yeniden " +
                    "başlatıldığında video geri yüklenir. Ses varsayılan olarak kapalıdır.",
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp)
            )

            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = onPick, modifier = Modifier.fillMaxWidth()) {
                Text(if (config.hasVideo) "Başka video seç" else "Video seç")
            }

            if (config.hasVideo) {
                Text(
                    "Seçildi: ${videoName ?: "video"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.onBackground,
                    modifier = Modifier.padding(top = 8.dp)
                )
                VideoPreview(
                    uri = config.videoUri!!,
                    muted = config.mute,
                    loop = config.loop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .padding(top = 10.dp)
                )
            } else {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .padding(top = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Henüz video seçilmedi. Efektler video olmadan da çalışır.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.onSurfaceVariant
                    )
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = { onLoopChange(!config.loop) }, modifier = Modifier.weight(1f)) {
                    Text(if (config.loop) "Döngü: açık" else "Döngü: kapalı")
                }
                OutlinedButton(onClick = { onMuteChange(!config.mute) }, modifier = Modifier.weight(1f)) {
                    Text(if (config.mute) "Ses: kapalı" else "Ses: açık")
                }
            }

            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onInstall,
                enabled = config.hasVideo,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Canlı Duvar Kâğıdı Olarak Ayarla")
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = onPreview, modifier = Modifier.weight(1f)) {
                    Text("Önizle")
                }
                OutlinedButton(onClick = onSettings, modifier = Modifier.weight(1f)) {
                    Text("Oynatma Ayarları")
                }
            }

            if (!config.hasVideo) {
                Text(
                    "Kurulum düğmesi video seçilene kadar kapalı — nedeni burada yazıyor.",
                    style = MaterialTheme.typography.labelSmall,
                    color = AppColors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            error?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun LiveCard(
    item: WallpaperItem,
    selected: Boolean,
    onPreview: () -> Unit,
    onInstall: () -> Unit,
    onSettings: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = AppColors.surface
    ) {
        Column {
            Box(Modifier.fillMaxWidth().height(150.dp).clickable(onClick = onPreview)) {
                WallpaperAsyncImage(
                    uri = item.thumbnailUri,
                    contentDescription = item.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                LiveBadge(Modifier.align(Alignment.TopStart).padding(8.dp))
                if (selected) {
                    Surface(
                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                        shape = RoundedCornerShape(50),
                        color = AppColors.primary
                    ) {
                        Text(
                            "Seçili",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Surface(
                    modifier = Modifier.align(Alignment.Center),
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.45f)
                ) {
                    Icon(
                        Icons.Rounded.PlayArrow,
                        contentDescription = "Önizle",
                        tint = Color.White,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
            Column(Modifier.padding(10.dp)) {
                Text(
                    item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.onBackground,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                Text(
                    "döngü · ${item.fps} fps · uygulama efekti",
                    style = MaterialTheme.typography.labelSmall,
                    color = AppColors.onSurfaceVariant
                )
                Row(
                    Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = onPreview,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                    ) {
                        Text("Önizle", maxLines = 1)
                    }
                    Button(
                        onClick = onInstall,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                    ) {
                        Text(
                            "Canlı Ayarla",
                            maxLines = 1,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                OutlinedButton(
                    onClick = onSettings,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                ) {
                    Icon(
                        Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = AppColors.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        "  Efekt Ayarları",
                        style = MaterialTheme.typography.labelMedium,
                        color = AppColors.onBackground
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyState(title: String, subtitle: String) {
    Box(Modifier.fillMaxWidth().height(240.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = AppColors.onBackground)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

private fun effectKind(item: WallpaperItem): String =
    if (item.uri == "effect://gradient") LiveWallpaperService.KIND_GRADIENT
    else LiveWallpaperService.KIND_PARTICLE
