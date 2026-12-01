package com.wallpaperstudio.app.ui.screens
import com.wallpaperstudio.app.ui.theme.AppColors

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wallpaperstudio.app.data.FavoritesRepository
import com.wallpaperstudio.app.data.SampleArtwork
import com.wallpaperstudio.app.ui.components.ArtworkImage
import com.wallpaperstudio.app.wallpaper.ApplyResult
import com.wallpaperstudio.app.wallpaper.ArtworkWallpaperApplier
import com.wallpaperstudio.app.wallpaper.StaticWallpaperApplier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Daily Art detail: large artwork, serif title, artist/year/movement/story, the
 * museum source/licence record, and the wallpaper action.
 *
 * The six bundled works are CC0 / public domain (verified against the owning
 * museum's Open Access record), so "Ana Ekrana Uygula" is enabled for them and
 * applies the painting to the home screen only. Copyright/redistribution notes
 * stay in the source block and are independent from this personal-use action.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtDetailScreen(artId: Long, onBack: () -> Unit) {
    val artwork = SampleArtwork.byId(artId)
    val context = LocalContext.current
    if (artwork == null) {
        SafeBack(onBack)
        return
    }

    val repo = remember { FavoritesRepository(context) }
    val applier = remember { ArtworkWallpaperApplier(context) }
    val favorite by repo.isFavorite(artwork.id).collectAsState(initial = artwork.isFavorite)
    var storyExpanded by remember { mutableStateOf(false) }
    var applying by remember { mutableStateOf(false) }
    var showTargetDialog by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var statusOk by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun persistFavorite(newValue: Boolean) {
        scope.launch {
            if (newValue) repo.addFavorite(artwork.id) else repo.removeFavorite(artwork.id)
        }
    }

    fun applyTo(target: StaticWallpaperApplier.Target) {
        if (applying) return
        applying = true
        status = null
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                applier.applyBundled(artwork.imageUri, target)
            }
            applying = false
            when (result) {
                is ApplyResult.Success -> {
                    statusOk = true
                    status = when (target) {
                        StaticWallpaperApplier.Target.HOME -> "Ana ekran duvar kâğıdı güncellendi."
                        StaticWallpaperApplier.Target.LOCK -> "Kilit ekranı duvar kâğıdı güncellendi."
                        StaticWallpaperApplier.Target.BOTH -> "Ana ekran ve kilit ekranı güncellendi."
                    }
                }
                is ApplyResult.Fail -> {
                    statusOk = false
                    status = "Uygulanamadı: ${result.message}"
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Sanat Eseri", style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    IconButton(onClick = { persistFavorite(!favorite) }) {
                        Icon(
                            if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (favorite) "Favorilerden çıkar" else "Favorilere ekle",
                            tint = if (favorite) AppColors.primary else AppColors.onBackground
                        )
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
            // The painting keeps its own aspect ratio: no stretching, no crop.
            ArtworkImage(
                uri = artwork.imageUri,
                contentDescription = "${artwork.title} — ${artwork.artist}",
                modifier = Modifier.padding(horizontal = 16.dp),
                cornerRadius = 24.dp
            )

            Column(Modifier.padding(16.dp)) {
                Text(
                    artwork.title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontFamily = FontFamily.Serif,
                    color = AppColors.onBackground,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "${artwork.artist} · ${artwork.year}",
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.tertiary,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Text(
                    artwork.movement,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )

                Spacer(Modifier.height(16.dp))
                Text("Hikâye", style = MaterialTheme.typography.titleMedium, color = AppColors.onBackground, fontWeight = FontWeight.SemiBold)
                Text(
                    artwork.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppColors.onBackground.copy(alpha = 0.9f),
                    modifier = Modifier.padding(top = 6.dp),
                    maxLines = if (storyExpanded) Int.MAX_VALUE else 4
                )
                androidx.compose.material3.TextButton(onClick = { storyExpanded = !storyExpanded }) {
                    Text(if (storyExpanded) "Daha az" else "Devamını oku", color = AppColors.tertiary)
                }

                // Personal-use app: no licence panel. The museum record link is
                // kept so the work can still be traced back to its source.
                InfoLine("Müze kaydı", artwork.sourceUrl)

                Spacer(Modifier.height(16.dp))

                if (applying) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = AppColors.primary
                    )
                    Text(
                        "Görsel hazırlanıyor ve ana ekrana uygulanıyor…",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                }

                Button(
                    onClick = { showTargetDialog = true },
                    enabled = artwork.availableForUse && !applying,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    if (applying) {
                        CircularProgressIndicator(
                            color = AppColors.onBackground,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Text("Ana Ekrana Uygula")
                    }
                }
                OutlinedButton(
                    onClick = { applyTo(StaticWallpaperApplier.Target.LOCK) },
                    enabled = artwork.availableForUse && !applying,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .padding(top = 8.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Kilit Ekranına da Ekle")
                }

                if (!artwork.availableForUse) {
                    Text(
                        "Bu eser için görsel kaynağı bulunamadı; uygulama şu an kapalı.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }

                status?.let { message ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (statusOk) AppColors.secondary.copy(alpha = 0.14f)
                        else MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                    ) {
                        Text(
                            message,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (statusOk) AppColors.secondary else MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showTargetDialog) {
        ApplyTargetDialog(
            onDismiss = { showTargetDialog = false },
            onTarget = { target ->
                showTargetDialog = false
                applyTo(target)
            }
        )
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(Modifier.padding(top = 8.dp)) {
        Text("$label:  ", style = MaterialTheme.typography.bodySmall, color = AppColors.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, color = AppColors.onBackground.copy(alpha = 0.85f))
    }
}

@Composable
private fun SafeBack(onBack: () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        Text("Sanat eseri bulunamadı", Modifier.align(Alignment.Center))
        IconButton(onClick = onBack, Modifier.align(Alignment.TopStart)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
        }
    }
}
