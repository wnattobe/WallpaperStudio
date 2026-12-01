package com.wallpaperstudio.app.ui.screens

import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.wallpaperstudio.app.domain.model.RotationFrequency
import com.wallpaperstudio.app.live.LiveConfigStore
import com.wallpaperstudio.app.live.LiveWallpaperService
import com.wallpaperstudio.app.motion.MotionSourceId
import com.wallpaperstudio.app.ui.components.AppSpacing
import com.wallpaperstudio.app.ui.components.AppTopBar
import com.wallpaperstudio.app.ui.components.BadgeTone
import com.wallpaperstudio.app.ui.components.MultiSelectChip
import com.wallpaperstudio.app.ui.components.PremiumCard
import com.wallpaperstudio.app.ui.components.SectionLabel
import com.wallpaperstudio.app.ui.components.StatusBadge
import com.wallpaperstudio.app.ui.components.SwitchSettingRow
import com.wallpaperstudio.app.ui.navigation.ViewModels
import com.wallpaperstudio.app.ui.theme.AppColors

/** Dedicated automatic motion experience; reuses the existing live engine. */
@Composable
fun DailyLiveScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val vm = ViewModels.daily()
    val config by vm.live.collectAsState()
    val current = LiveConfigStore.read(context)
    val active = isStudioLiveActive(context)

    Scaffold(topBar = {
        AppTopBar(
            title = "Günlük Canlı",
            subtitle = "Otomatik hareketli duvar kâğıdı",
            onBack = onBack
        )
    }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(
                start = AppSpacing.md, end = AppSpacing.md,
                top = AppSpacing.sm, bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            item {
                PremiumCard {
                    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                        SwitchSettingRow(
                            title = "Otomatik değiştirme",
                            subtitle = "Yalnızca Wallpaper Studio Canlı zaten etkinse çalışır.",
                            icon = Icons.Rounded.AutoAwesome,
                            checked = config.enabled,
                            onCheckedChange = { enabled -> vm.updateLive { it.copy(enabled = enabled) } }
                        )
                        StatusBadge(
                            text = if (active) "Wallpaper Studio Canlı etkin" else "Sistem başka canlı kullanıyor",
                            tone = if (active) BadgeTone.POSITIVE else BadgeTone.WARNING
                        )
                    }
                }
            }

            item { SectionLabel("Hareket türleri") }
            item {
                PremiumCard {
                    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                        MotionTypeRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "Uygulama içi parçacık efektleri",
                            description = "Canvas ile çizilir; indirilecek dosya veya lisans yoktur."
                        )
                        MotionTypeRow(
                            icon = Icons.Rounded.VideoLibrary,
                            title = "Kullanıcı videoları",
                            description = "Photo Picker ile seçtiğin videolar; erişim izni korunur."
                        )
                        MotionTypeRow(
                            icon = Icons.Rounded.Movie,
                            title = "İndirilen çevrimiçi video",
                            description = "Wikimedia'dan doğrulanmış MP4/WebM kaynakları."
                        )
                    }
                }
            }

            item { SectionLabel("Video kaynak havuzu") }
            item {
                ChipsWrap {
                    MotionSourceId.entries.filter { it != MotionSourceId.USER }.forEach { source ->
                        MultiSelectChip(
                            label = source.label,
                            selected = source.key in config.sourceKeys,
                            onClick = {
                                vm.updateLive { current ->
                                    val next = if (source.key in current.sourceKeys) {
                                        current.sourceKeys - source.key
                                    } else current.sourceKeys + source.key
                                    current.copy(sourceKeys = next)
                                }
                            }
                        )
                    }
                }
            }

            item { SectionLabel("Sıklık") }
            item {
                ChipsWrap {
                    RotationFrequency.entries.filter { it.hours != 0 }.forEach { frequency ->
                        MultiSelectChip(
                            label = frequency.label,
                            selected = config.frequency == frequency,
                            onClick = { vm.updateLive { it.copy(frequency = frequency) } }
                        )
                    }
                }
            }

            item { SectionLabel("Oynatma") }
            item {
                PremiumCard {
                    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)) {
                        SwitchSettingRow(
                            title = "Efektleri de dahil et",
                            subtitle = "Parçacık efektleri video kaynaklarıyla karıştırılır.",
                            checked = config.includeEffects,
                            onCheckedChange = { vm.updateLive { c -> c.copy(includeEffects = it) } }
                        )
                        SwitchSettingRow(
                            title = "Kullanıcı videolarını dahil et",
                            checked = config.includeUserVideos,
                            onCheckedChange = { vm.updateLive { c -> c.copy(includeUserVideos = it) } }
                        )
                        SwitchSettingRow(
                            title = "Sessiz oynat",
                            subtitle = "Duvar kâğıtları varsayılan olarak sessizdir.",
                            icon = Icons.Rounded.PlayCircle,
                            checked = config.mute,
                            onCheckedChange = { vm.updateLive { c -> c.copy(mute = it) } }
                        )
                        SwitchSettingRow(
                            title = "Pil tasarrufunda duraklat",
                            checked = config.pauseOnBatterySaver,
                            onCheckedChange = { vm.updateLive { c -> c.copy(pauseOnBatterySaver = it) } }
                        )
                    }
                }
            }

            item { SectionLabel("Önizleme ve durum") }
            item {
                PremiumCard {
                    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)) {
                        Text(
                            "Etkin içerik: ${current.label}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppColors.onBackground
                        )
                        Text(
                            "Mevcut ayar: ${config.frequency.label} · sonraki değişim tam zamanlı garanti edilmez.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = { vm.changeLiveNow() },
                    modifier = Modifier.fillMaxWidth().heightIn(min = AppSpacing.minTouch),
                    enabled = config.enabled && active
                ) {
                    androidx.compose.material3.Icon(Icons.Rounded.Refresh, contentDescription = null)
                    androidx.compose.foundation.layout.Spacer(Modifier.padding(AppSpacing.xs))
                    Text("Şimdi Değiştir")
                }
            }

            item {
                Button(
                    onClick = { openSystemLiveWallpaper(context) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = AppSpacing.minTouch)
                ) {
                    Text("Sistem Canlı Duvar Kâğıdı Ayarlarını Aç")
                }
            }

            item {
                Text(
                    "Wallpaper Studio etkin değilse uygulama mevcut canlı duvar kâğıdını sessizce değiştirmez. " +
                        "Normal Android yükleme/onay akışı yukarıdaki düğmeyle başlatılır.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MotionTypeRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String
) {
    androidx.compose.foundation.layout.Row(
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
    ) {
        androidx.compose.material3.Icon(icon, contentDescription = null, tint = AppColors.primary)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = AppColors.onBackground)
            Text(description, style = MaterialTheme.typography.bodySmall, color = AppColors.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipsWrap(content: @Composable () -> Unit) {
    androidx.compose.foundation.layout.FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
    ) { content() }
}

private fun isStudioLiveActive(context: Context): Boolean =
    WallpaperManager.getInstance(context).wallpaperInfo?.component?.className ==
        LiveWallpaperService::class.java.name

private fun openSystemLiveWallpaper(context: Context) {
    val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
        putExtra(
            WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
            android.content.ComponentName(context, LiveWallpaperService::class.java)
        )
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}
