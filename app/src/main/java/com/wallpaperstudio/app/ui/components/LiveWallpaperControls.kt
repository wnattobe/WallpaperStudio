package com.wallpaperstudio.app.ui.components

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.wallpaperstudio.app.live.LiveConfig
import com.wallpaperstudio.app.live.LiveConfigStore
import com.wallpaperstudio.app.live.LiveWallpaperService
import com.wallpaperstudio.app.ui.theme.AppColors
import kotlinx.coroutines.delay

/**
 * Animated in-app preview of an app-generated effect. Uses the same colours and
 * drift maths as [LiveWallpaperService.ParticleEffectRenderer], so the preview
 * and the installed wallpaper depict the same thing. The frame loop runs only
 * while the composable is on screen.
 */
@Composable
fun EffectCanvas(
    kind: String,
    motion: Float = 1f,
    modifier: Modifier = Modifier
) {
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(kind) {
        while (true) {
            tick++
            delay(33)
        }
    }
    Canvas(modifier.clip(RoundedCornerShape(18.dp))) {
        val t = tick * 0.033f
        val speed = 1f + motion.coerceIn(0.2f, 2.5f)
        if (kind == LiveWallpaperService.KIND_GRADIENT) {
            drawRect(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF7C5CFF).copy(alpha = 0.85f),
                        Color(0xFF9B4DFF).copy(alpha = 0.45f),
                        Color(0xFF091226)
                    ),
                    center = Offset(
                        size.width / 2f + kotlin.math.sin(t * 0.6f) * size.width * 0.12f,
                        size.height / 2f + kotlin.math.cos(t * 0.5f) * size.height * 0.08f
                    ),
                    radius = size.maxDimension * (0.55f + 0.12f * kotlin.math.sin(t * 1.4f))
                )
            )
            repeat(5) { i ->
                val pulse = ((t * 0.45f * speed + i * 0.2f) % 1f)
                drawCircle(
                    color = Color(0xFFB388FF).copy(alpha = (1f - pulse) * 0.35f),
                    radius = size.minDimension * (0.08f + pulse * 0.45f),
                    center = Offset(size.width / 2f, size.height / 2f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f)
                )
            }
        } else {
            drawRect(
                Brush.verticalGradient(
                    listOf(Color(0xFF071019), Color(0xFF0B1B2B), Color(0xFF050A12))
                )
            )
            repeat(38) { i ->
                val seed = (i * 97 + 13).toFloat()
                val drift = t * speed * (0.15f + (i % 4) * 0.08f)
                val x = ((seed * 0.31f + drift * 0.12f) % 1f) * size.width
                val y = ((seed * 0.17f - drift * 0.07f + 1f) % 1f) * size.height
                val glow = if (i % 3 == 0) Color(0xFF00E5C0) else Color(0xFF7C5CFF)
                drawCircle(
                    color = glow.copy(alpha = 0.28f),
                    radius = 9f + (i % 4) * 5f,
                    center = Offset(x, y)
                )
                drawCircle(
                    color = glow.copy(alpha = 0.95f),
                    radius = 2.5f + (i % 3) * 1.8f,
                    center = Offset(x, y)
                )
            }
        }
    }
}

/** Full-screen preview of an effect with an install action. */
@Composable
fun EffectPreviewDialog(
    config: LiveConfig,
    onDismiss: () -> Unit,
    onInstall: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            shape = RoundedCornerShape(22.dp),
            color = AppColors.surface
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    "Önizleme · ${config.label}",
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.onBackground,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "Bu, sistem duvar kâğıdı servisinde çalışan efektin aynı çizim mantığıdır.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
                EffectCanvas(
                    kind = config.kind,
                    motion = config.motion,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .padding(top = 12.dp)
                )
                Spacer(Modifier.height(12.dp))
                Button(onClick = onInstall, modifier = Modifier.fillMaxWidth()) {
                    Text("Canlı Duvar Kâğıdı Olarak Ayarla")
                }
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                ) {
                    Text("Kapat")
                }
            }
        }
    }
}

/**
 * Effect / video settings. Every change is written through [onSave], which
 * persists the config; a running wallpaper picks it up without being reinstalled.
 */
@Composable
fun LiveSettingsDialog(
    config: LiveConfig,
    onDismiss: () -> Unit,
    onSave: (LiveConfig) -> Unit
) {
    var motion by remember(config) { mutableFloatStateOf(config.motion) }
    var loop by remember(config) { mutableStateOf(config.loop) }
    var mute by remember(config) { mutableStateOf(config.mute) }
    var pauseOnBattery by remember(config) { mutableStateOf(config.pauseOnBattery) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = AppColors.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(18.dp)) {
                Text(
                    "Efekt Ayarları",
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.onBackground,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "Bu ayarlar hem önizlemeyi hem de kurulu canlı duvar kâğıdını etkiler.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Spacer(Modifier.height(16.dp))
                Text(
                    "Hareket yoğunluğu · ${(motion * 100).toInt()}%",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppColors.onBackground
                )
                Slider(
                    value = motion,
                    onValueChange = { motion = it },
                    valueRange = 0.2f..2f
                )

                SettingRow(
                    title = "Döngü",
                    subtitle = "Video bitince baştan oynat",
                    checked = loop,
                    onCheckedChange = { loop = it }
                )
                SettingRow(
                    title = "Sessiz",
                    subtitle = "Videolar varsayılan olarak sessiz oynar",
                    checked = mute,
                    onCheckedChange = { mute = it }
                )
                SettingRow(
                    title = "Pil tasarrufunda duraklat",
                    subtitle = "Cihaz güç tasarrufuna geçince animasyon durur",
                    checked = pauseOnBattery,
                    onCheckedChange = { pauseOnBattery = it }
                )

                Row(
                    Modifier.fillMaxWidth().padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Vazgeç")
                    }
                    Button(
                        onClick = {
                            onSave(
                                config.copy(
                                    motion = motion,
                                    loop = loop,
                                    mute = mute,
                                    pauseOnBattery = pauseOnBattery
                                )
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Kaydet")
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(top = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = AppColors.onBackground)
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = AppColors.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/**
 * Muted, looping in-app preview of the user's chosen video, using the same
 * Media3/ExoPlayer engine the wallpaper service uses.
 */
@Composable
fun VideoPreview(
    uri: String,
    muted: Boolean,
    loop: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val player = remember(uri) { ExoPlayer.Builder(context).build() }
    DisposableEffect(player) {
        onDispose {
            player.pause()
            player.release()
        }
    }
    LaunchedEffect(player, uri) {
        runCatching {
            player.setMediaItem(MediaItem.fromUri(Uri.parse(uri)))
            player.repeatMode = if (loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            player.volume = if (muted) 0f else 1f
            player.prepare()
            player.playWhenReady = true
        }
    }
    LaunchedEffect(muted) { player.volume = if (muted) 0f else 1f }
    LaunchedEffect(loop) {
        player.repeatMode = if (loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }

    Box(modifier.clip(RoundedCornerShape(16.dp)).background(Color.Black)) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    useController = true
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}

/** Persists [config] and opens Android's live-wallpaper preview for confirmation. */
fun installLiveWallpaper(context: Context, config: LiveConfig) {
    LiveConfigStore.write(context, config)
    val component = ComponentName(context, LiveWallpaperService::class.java)
    val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
        putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, component)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (e: android.content.ActivityNotFoundException) {
        context.startActivity(
            Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
