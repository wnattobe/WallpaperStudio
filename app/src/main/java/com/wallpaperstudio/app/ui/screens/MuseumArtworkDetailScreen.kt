package com.wallpaperstudio.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import coil.request.ImageRequest
import com.wallpaperstudio.app.domain.model.MuseumArtwork
import com.wallpaperstudio.app.domain.model.MuseumSourceId
import com.wallpaperstudio.app.museum.MuseumGraph
import com.wallpaperstudio.app.ui.components.MuseumImage
import com.wallpaperstudio.app.ui.theme.AppColors
import com.wallpaperstudio.app.wallpaper.ApplyResult
import com.wallpaperstudio.app.wallpaper.ArtworkWallpaperApplier
import com.wallpaperstudio.app.wallpaper.StaticWallpaperApplier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Detail for one museum artwork: the real image, full metadata, the museum's
 * rights statement, download-on-demand and "Ana Ekrana Uygula".
 *
 * Apply is a home-screen-only operation ([ArtworkWallpaperApplier] uses
 * WallpaperManager.FLAG_SYSTEM exclusively); the button is enabled only for
 * records the museum publishes as Open Access / CC0, and success is shown only
 * after the platform confirms the new wallpaper.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MuseumArtworkDetailScreen(
    sourceKey: String,
    sourceId: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val repo = remember { MuseumGraph.catalog }
    val media = remember { MuseumGraph.media(context) }
    val favorites = remember { MuseumGraph.favorites(context) }
    val applier = remember { ArtworkWallpaperApplier(context) }
    val scope = rememberCoroutineScope()
    val key = "$sourceKey:$sourceId"

    var artwork by remember { mutableStateOf<MuseumArtwork?>(null) }
    var loading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var localFile by remember { mutableStateOf<File?>(null) }

    var busy by remember { mutableStateOf(false) }
    var showTargetDialog by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var busyLabel by remember { mutableStateOf<String?>(null) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var statusOk by remember { mutableStateOf(false) }

    val isFavorite by favorites.isFavorite(key).collectAsState(initial = false)

    LaunchedEffect(sourceKey, sourceId) {
        loading = true
        loadError = null
        val source = MuseumSourceId.fromKey(sourceKey)
        val remote = source?.let { runCatching { repo.artwork(it, sourceId) }.getOrNull() }
        val saved = favorites.observeAll().first().firstOrNull { it.key == key }
        artwork = remote ?: saved
        if (remote == null && saved == null) {
            loadError = "Eser bilgisi alınamadı. İnternet bağlantısını kontrol edip yeniden deneyin."
        } else if (remote == null) {
            loadError = "Çevrimdışı: kayıtlı favori bilgileri gösteriliyor."
        }
        localFile = artwork?.let { media.savedFile(it) }
        loading = false
    }

    val current = artwork

    fun download(
        thenApply: Boolean,
        target: StaticWallpaperApplier.Target = StaticWallpaperApplier.Target.HOME
    ) {
        val art = current ?: return
        if (busy) return
        busy = true
        busyLabel = if (thenApply) "Görsel hazırlanıyor" else "İndiriliyor"
        progress = 0f
        statusText = null
        scope.launch {
            val existing = media.savedFile(art)
            val file = try {
                existing ?: media.download(art) { fraction -> progress = fraction }
            } catch (e: Exception) {
                null
            }
            if (file == null) {
                busy = false
                busyLabel = null
                statusOk = false
                statusText = "İndirme başarısız: ${art.imageUrl?.let { "görsele ulaşılamadı" } ?: "görsel yok"}. Tekrar deneyin."
                return@launch
            }
            localFile = file
            if (!thenApply) {
                busy = false
                busyLabel = null
                statusOk = true
                statusText = "Yüksek çözünürlüklü görsel indirildi — çevrimdışı açılabilir."
                return@launch
            }
            busyLabel = "Duvar kâğıdı ayarlanıyor"
            val result = withContext(Dispatchers.IO) { applier.applyFile(file, target) }
            busy = false
            busyLabel = null
            when (result) {
                is ApplyResult.Success -> {
                    statusOk = true
                    statusText = when (target) {
                        StaticWallpaperApplier.Target.HOME -> "Ana ekran duvar kâğıdı güncellendi."
                        StaticWallpaperApplier.Target.LOCK -> "Aynı görsel kilit ekranına eklendi."
                        StaticWallpaperApplier.Target.BOTH -> "Ana ekran ve kilit ekranı güncellendi."
                    }
                }
                is ApplyResult.Fail -> {
                    statusOk = false
                    statusText = "Uygulanamadı: ${result.message}"
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Müze eseri", style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    if (current != null) {
                        IconButton(onClick = {
                            scope.launch { favorites.toggle(current) }
                        }) {
                            Icon(
                                if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = if (isFavorite) "Favorilerden çıkar" else "Favorilere ekle",
                                tint = if (isFavorite) AppColors.primary else AppColors.onBackground
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            if (loading) {
                Box(Modifier.fillMaxWidth().height(280.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AppColors.primary, strokeWidth = 2.dp)
                }
            }

            if (!loading && current == null) {
                Column(Modifier.fillMaxWidth().padding(24.dp)) {
                    Text("Eser bulunamadı", style = MaterialTheme.typography.titleMedium)
                    Text(
                        loadError ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }

            if (current != null) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 240.dp, max = 520.dp)
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(AppColors.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    val local = localFile
                    if (local != null) {
                        SubcomposeAsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(local)
                                .crossfade(true)
                                .build(),
                            contentDescription = "${current.title} — ${current.artist}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            when (painter.state) {
                                is AsyncImagePainter.State.Loading -> CircularProgressIndicator(
                                    color = AppColors.primary,
                                    strokeWidth = 2.dp
                                )
                                is AsyncImagePainter.State.Error -> Text(
                                    "Yerel kopya açılamadı",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AppColors.onSurfaceVariant
                                )
                                else -> SubcomposeAsyncImageContent()
                            }
                        }
                    } else {
                        // Display-sized IIIF render + Wikimedia/Openverse fallback.
                        MuseumImage(
                            url = current.displayUrl,
                            contentDescription = "${current.title} — ${current.artist}",
                            contentScale = ContentScale.Fit,
                            label = current.source.shortLabel,
                            title = current.title,
                            artist = current.artist,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Column(Modifier.padding(16.dp)) {
                    Text(
                        current.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.onBackground
                    )
                    Text(
                        current.artist,
                        style = MaterialTheme.typography.titleMedium,
                        color = AppColors.tertiary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Text(
                        listOfNotNull(
                            current.date.takeIf { it.isNotBlank() },
                            current.source.label
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = AppColors.onBackground.copy(alpha = 0.05f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text(
                                "Künye",
                                style = MaterialTheme.typography.titleSmall,
                                color = AppColors.onBackground,
                                fontWeight = FontWeight.SemiBold
                            )
                            DetailRow("Sanatçı", current.artist)
                            DetailRow("Tarih", current.date)
                            DetailRow("Teknik", current.medium)
                            DetailRow("Ölçüler", current.dimensions)
                            DetailRow("Bölüm", current.department)
                            DetailRow("Müze", current.source.label)
                            DetailRow("Dönem (yaklaşık)", current.period.label)
                            DetailRow("Kayıt", current.sourceUrl)
                        }
                    }

                    if (loadError != null) {
                        Text(
                            loadError ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.tertiary,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    if (busy) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = AppColors.primary
                        )
                        Text(
                            if (progress > 0f) {
                                "${busyLabel ?: "İşleniyor"}… ${(progress * 100).toInt()}%"
                            } else {
                                "${busyLabel ?: "İşleniyor"}…"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }

                    Button(
                        onClick = { showTargetDialog = true },
                        enabled = current.isApplyable && !busy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(if (localFile != null) "Duvar Kâğıdı Olarak Uygula" else "İndir ve Uygula")
                    }
                    Text(
                        "Ana ekran, kilit ekranı veya her ikisi — hedef onay penceresinde seçilir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )

                    OutlinedButton(
                        onClick = {
                            // Aynı eser, yalnızca kilit ekranına; ana ekran değişmez.
                            download(
                                thenApply = true,
                                target = StaticWallpaperApplier.Target.LOCK
                            )
                        },
                        enabled = current.isApplyable && !busy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .padding(top = 8.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Kilit Ekranına da Ekle")
                    }
                    if (!current.isApplyable) {
                        Text(
                            "Bu kayıt için görsel adresi yok; eser bilgileri görüntülenebilir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }

                    OutlinedButton(
                        onClick = { download(thenApply = false) },
                        enabled = current.isApplyable && !busy && localFile == null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .padding(top = 8.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(
                            when {
                                localFile != null -> "  İndirildi (çevrimdışı hazır)"
                                else -> "  Yüksek çözünürlüğü indir"
                            },
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }

                    localFile?.let { file ->
                        Text(
                            "Yerel kopya: ${(file.length() / 1024)} KB · uygulama deposu",
                            style = MaterialTheme.typography.labelSmall,
                            color = AppColors.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }

                    statusText?.let { message ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (statusOk) AppColors.secondary.copy(alpha = 0.14f)
                            else AppColors.primary.copy(alpha = 0.14f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                        ) {
                            Text(
                                message,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (statusOk) AppColors.secondary else AppColors.error(),
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }

    if (showTargetDialog) {
        ApplyTargetDialog(
            onDismiss = { showTargetDialog = false },
            onTarget = { target ->
                showTargetDialog = false
                download(thenApply = true, target = target)
            }
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    if (value.isBlank()) return
    Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            "$label:",
            style = MaterialTheme.typography.bodySmall,
            color = AppColors.onSurfaceVariant
        )
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            color = AppColors.onBackground.copy(alpha = 0.85f)
        )
    }
}

/** Error tint that is readable in both themes. */
@Composable
private fun AppColors.error(): Color = MaterialTheme.colorScheme.error
