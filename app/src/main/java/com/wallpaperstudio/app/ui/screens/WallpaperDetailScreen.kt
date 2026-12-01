package com.wallpaperstudio.app.ui.screens
import com.wallpaperstudio.app.ui.theme.AppColors

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.core.content.FileProvider
import com.wallpaperstudio.app.data.SampleWallpapers
import com.wallpaperstudio.app.domain.model.WallpaperItem
import com.wallpaperstudio.app.live.LiveConfigStore
import com.wallpaperstudio.app.live.LiveWallpaperService
import com.wallpaperstudio.app.ui.components.EffectCanvas
import com.wallpaperstudio.app.ui.components.EffectPreviewDialog
import com.wallpaperstudio.app.ui.components.LiveBadge
import com.wallpaperstudio.app.ui.components.LiveSettingsDialog
import com.wallpaperstudio.app.ui.components.WallpaperAsyncImage
import com.wallpaperstudio.app.ui.components.installLiveWallpaper
import androidx.compose.material.icons.rounded.Tune
import com.wallpaperstudio.app.wallpaper.ApplyResult
import com.wallpaperstudio.app.wallpaper.StaticWallpaperApplier
import com.wallpaperstudio.app.wallpaper.DownloadRepository
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Surface
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Wallpaper detail: big preview, metadata (resolution/size/format/category),
 * and real actions: download, favorite, apply (target selector), share, and
 * collection add. Apply success is only shown when the platform call succeeds.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WallpaperDetailScreen(
    wallpaperId: Long,
    onBack: () -> Unit,
    onOpenCollections: () -> Unit
) {
    val item = SampleWallpapers.byId(wallpaperId)
    if (item == null) {
        BackPlaceholder(onBack)
        return
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val vm = viewModel<com.wallpaperstudio.app.ui.viewmodel.DetailViewModel>(
        factory = com.wallpaperstudio.app.ui.viewmodel.DetailViewModel.factory(item)
    )
    val favorite by vm.favorite.collectAsState()
    val appliedTarget by vm.appliedTarget.collectAsState()
    var showTargetDialog by remember { mutableStateOf(false) }
    var showCollectionPicker by remember { mutableStateOf(false) }
    var showEffectPreview by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var downloadNote by remember { mutableStateOf<String?>(null) }
    var liveConfig by remember { mutableStateOf(LiveConfigStore.read(context)) }
    val configuration = LocalConfiguration.current
    val previewAspectRatio = if (item.width > 0 && item.height > 0) {
        item.width.toFloat() / item.height.toFloat()
    } else {
        9f / 16f
    }
    val maxPreviewWidth = (configuration.screenWidthDp - 32)
        .coerceAtLeast(1)
        .coerceAtMost(720)
        .dp
    val maxPreviewHeight = (configuration.screenHeightDp * 0.68f)
        .coerceIn(220f, 540f)
        .dp
    val previewHeight = minOf(maxPreviewHeight, maxPreviewWidth * (1f / previewAspectRatio))
    val previewWidth = previewHeight * previewAspectRatio

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(item.title, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    IconButton(onClick = { vm.toggleFavorite() }) {
                        Icon(
                            if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (favorite) "Favorilerden çıkar" else "Favorilere ekle",
                            tint = if (favorite) AppColors.primary else AppColors.onBackground
                        )
                    }
                    IconButton(onClick = { shareWallpaper(context, item, scope) }) {
                        Icon(Icons.Rounded.Share, contentDescription = "Paylaş")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Preview
            Box(
                Modifier
                    .width(previewWidth)
                    .height(previewHeight)
                    .background(AppColors.onSurfaceVariant.copy(alpha = 0.15f), RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (item.isGeneratedEffect) {
                    // A generated effect has no static image: show the effect itself.
                    EffectCanvas(
                        kind = effectKindFor(item),
                        motion = liveConfig.motion,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    WallpaperAsyncImage(
                        uri = item.uri,
                        contentDescription = item.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (item.isLive) LiveBadge(Modifier.align(Alignment.TopStart).padding(12.dp))
            }

            Column(
                Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(item.title, style = MaterialTheme.typography.headlineMedium, color = AppColors.onBackground)
                Text(
                    "${item.contentType.label} · ${item.ownership.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.tertiary
                )
                MetadataRow(item = item)

                if (downloadNote != null) {
                    Text(downloadNote!!, color = AppColors.secondary, style = MaterialTheme.typography.bodyMedium)
                }

                if (item.isGeneratedEffect) {
                    // Live effect: no file exists, so no Download action is shown.
                    Button(
                        onClick = { showEffectPreview = true },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("Önizle")
                    }
                    Button(
                        onClick = {
                            installLiveWallpaper(
                                context,
                                liveConfig.copy(kind = effectKindFor(item))
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Canlı Duvar Kâğıdı Olarak Ayarla")
                    }
                    OutlinedButton(
                        onClick = { showSettings = true },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("Efekt Ayarları")
                    }
                    Text(
                        "Bu efekt telefonun içinde çizilir: indirilecek dosya yoktur. " +
                            "Kurulum Android'in canlı duvar kâğıdı önizlemesinde onaylanır.",
                        color = AppColors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    Button(
                        onClick = {
                            vm.download { _, note -> downloadNote = note }
                        },
                        enabled = item.canDownload,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text(if (item.canDownload) "İndir" else "İndirilecek dosya yok")
                    }

                    Button(
                        onClick = { showTargetDialog = true },
                        enabled = item.applyable,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("Duvar Kâğıdı Olarak Uygula")
                    }

                    OutlinedButton(
                        onClick = {
                            // Same image, lock screen only. Home stays untouched.
                            vm.apply(StaticWallpaperApplier.Target.LOCK) { result ->
                                Toast.makeText(
                                    context,
                                    when (result) {
                                        is ApplyResult.Success -> "Aynı görsel kilit ekranına eklendi"
                                        is ApplyResult.Fail -> "Kilit ekranına eklenemedi: ${result.message}"
                                    },
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        enabled = item.applyable,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Kilit Ekranına da Ekle")
                    }

                    if (appliedTarget != null) {
                        Text(
                            "Son uygulama: ${targetLabel(appliedTarget!!)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.secondary
                        )
                    }

                    OutlinedButton(
                        onClick = { showCollectionPicker = true },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("Koleksiyona Ekle")
                    }

                    if (!item.applyable) {
                        Text(
                            "Bu içerik için görsel kaynağı bulunamadı; uygulama şu an kapalı.",
                            color = AppColors.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }

    if (showTargetDialog) {
        ApplyTargetDialog(
            onDismiss = { showTargetDialog = false },
            onTarget = { target ->
                showTargetDialog = false
                vm.apply(target) { result ->
                    Toast.makeText(
                        context,
                        when (result) {
                            is ApplyResult.Success -> "Duvar kâğıdı uygulandı"
                            is ApplyResult.Fail -> "Uygulanamadı: ${result.message}"
                        },
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    if (showCollectionPicker) {
        CollectionPickerDialog(
            wallpaperId = item.id,
            onDismiss = { showCollectionPicker = false }
        )
    }

    if (showEffectPreview) {
        EffectPreviewDialog(
            config = liveConfig.copy(kind = effectKindFor(item)),
            onDismiss = { showEffectPreview = false },
            onInstall = {
                showEffectPreview = false
                installLiveWallpaper(
                    context,
                    liveConfig.copy(kind = effectKindFor(item))
                )
            }
        )
    }

    if (showSettings) {
        LiveSettingsDialog(
            config = liveConfig,
            onDismiss = { showSettings = false },
            onSave = { saved ->
                liveConfig = saved
                LiveConfigStore.write(context, saved)
                showSettings = false
            }
        )
    }
}

/** Maps a catalog item to the live engine's effect kind. */
internal fun effectKindFor(item: WallpaperItem): String =
    if (item.uri == "effect://gradient") LiveWallpaperService.KIND_GRADIENT
    else LiveWallpaperService.KIND_PARTICLE

@Composable
private fun BackPlaceholder(onBack: () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        Text("Duvar kâğıdı bulunamadı", Modifier.align(Alignment.Center))
        IconButton(onClick = onBack, Modifier.align(Alignment.TopStart)) {
            Icon(Icons.Rounded.ArrowBack, contentDescription = "Geri")
        }
    }
}

@Composable
private fun MetadataRow(item: com.wallpaperstudio.app.domain.model.WallpaperItem) {
    MetadataFlow {
        MetaChip("${item.width}×${item.height}")
        MetaChip(formatBytes(item.fileSizeBytes))
        MetaChip(item.mimeType.uppercase().removePrefix("IMAGE/"))
        MetaChip(item.category.label)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MetadataFlow(content: @Composable () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = { content() }
    )
}

@Composable
private fun MetaChip(text: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = AppColors.onBackground.copy(alpha = 0.08f)
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = AppColors.onBackground,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "—"
    val kb = bytes / 1024.0
    return if (kb >= 1024) "%.1f MB".format(kb / 1024) else "%.0f KB".format(kb)
}

@Composable
fun ApplyTargetDialog(
    onDismiss: () -> Unit,
    onTarget: (StaticWallpaperApplier.Target) -> Unit
) {
    val context = LocalContext.current
    com.wallpaperstudio.app.ui.components.Prompt(
        title = "Duvar kâğıdını nereye uygula?",
        confirmText = null,
        onDismiss = onDismiss
    ) {
        StaticWallpaperApplier.Target.entries.forEach { target ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onTarget(target) },
                shape = RoundedCornerShape(16.dp),
                color = AppColors.onBackground.copy(alpha = 0.06f)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        targetLabel(target),
                        style = MaterialTheme.typography.titleMedium,
                        color = AppColors.onBackground
                    )
                    Text(
                        when (target) {
                            StaticWallpaperApplier.Target.HOME -> "Yalnızca ana ekran değişir"
                            StaticWallpaperApplier.Target.LOCK ->
                                "Aynı görsel yalnızca kilit ekranına eklenir"
                            StaticWallpaperApplier.Target.BOTH ->
                                "Aynı görsel ana ekran ve kilit ekranında"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

private fun targetLabel(t: StaticWallpaperApplier.Target): String = when (t) {
    StaticWallpaperApplier.Target.HOME -> "Ana ekran"
    StaticWallpaperApplier.Target.LOCK -> "Kilit ekranı"
    StaticWallpaperApplier.Target.BOTH -> "Her ikisi"
}

/**
 * Collection picker: lists user collections with an add/remove toggle for the
 * given wallpaper. Backed by Room so membership persists.
 */
@Composable
fun CollectionPickerDialog(
    wallpaperId: Long,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val repo = remember { com.wallpaperstudio.app.data.FavoritesRepository(context) }
    val collections by repo.observeCollections().collectAsState(initial = emptyList())
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var memberships by remember { mutableStateOf<Map<Long, Boolean>>(emptyMap()) }

    androidx.compose.runtime.LaunchedEffect(collections) {
        val map = collections.associate { c ->
            c.id to repo.isInCollection(c.id, wallpaperId)
        }
        memberships = map
    }

    com.wallpaperstudio.app.ui.components.Prompt(
        title = "Koleksiyona ekle",
        confirmText = null,
        onDismiss = onDismiss
    ) {
        if (collections.isEmpty()) {
            Text("Henüz koleksiyon yok. Önce Profil > Koleksiyonlar'dan ekle.", color = AppColors.onSurfaceVariant)
            return@Prompt
        }
        collections.forEach { c ->
            val inCol = memberships[c.id] ?: false
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        scope.launch {
                            if (inCol) repo.removeFromCollection(c.id, wallpaperId)
                            else repo.addToCollection(c.id, wallpaperId)
                            // refresh membership
                            val already = repo.isInCollection(c.id, wallpaperId)
                            memberships = memberships + (c.id to already)
                        }
                    },
                shape = RoundedCornerShape(16.dp),
                color = AppColors.onBackground.copy(alpha = if (inCol) 0.12f else 0.06f)
            ) {
                Text(
                    if (inCol) "✓  ${c.name}" else "＋  ${c.name}",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (inCol) AppColors.primary else AppColors.onBackground,
                    modifier = Modifier.padding(16.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

/** Share the actual image bytes via a FileProvider; falls back to text-only. */
private fun shareWallpaper(context: Context, item: WallpaperItem, scope: CoroutineScope) {
    scope.launch {
        val uri = withContext(Dispatchers.IO) {
            val repo = DownloadRepository(context)
            val file = repo.fileFor(item.id) ?: repo.bitmapForDrop(item)?.let { repo.persistOffline(item, it) }
            file?.let {
                runCatching {
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", it)
                }.getOrNull()
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = if (uri != null) "image/png" else "text/plain"
            putExtra(Intent.EXTRA_TEXT, "Wallpaper Studio'da gördüm: ${item.title}")
            if (uri != null) {
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        context.startActivity(
            Intent.createChooser(intent, "Paylaş").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
