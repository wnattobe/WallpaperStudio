package com.wallpaperstudio.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wallpaperstudio.app.credentials.ApiConnectionStatus
import com.wallpaperstudio.app.domain.model.ArtCategory
import com.wallpaperstudio.app.domain.model.LocalRotationSource
import com.wallpaperstudio.app.domain.model.RotationFrequency
import com.wallpaperstudio.app.domain.model.RotationStage
import com.wallpaperstudio.app.domain.model.RotationStrategy
import com.wallpaperstudio.app.ui.components.AppSpacing
import com.wallpaperstudio.app.ui.components.AppTopBar
import com.wallpaperstudio.app.ui.components.BadgeTone
import com.wallpaperstudio.app.ui.components.InlineLoading
import com.wallpaperstudio.app.ui.components.MultiSelectChip
import com.wallpaperstudio.app.ui.components.PremiumCard
import com.wallpaperstudio.app.ui.components.SectionLabel
import com.wallpaperstudio.app.ui.components.StateMessage
import com.wallpaperstudio.app.ui.components.StatusBadge
import com.wallpaperstudio.app.ui.components.SwitchSettingRow
import com.wallpaperstudio.app.ui.navigation.ViewModels
import com.wallpaperstudio.app.ui.theme.AppColors

/** Polished Daily Wallpaper setup workflow with multi-select source pools. */
@Composable
fun DailyWallpaperScreen(
    onBack: () -> Unit,
    onOpenSources: () -> Unit
) {
    val vm = ViewModels.daily()
    val config by vm.wallpaper.collectAsState()
    val states by vm.providerStates.collectAsState()
    val rotation by vm.rotationStatus.collectAsState()
    val migrationNotes by vm.migrationNotes.collectAsState()
    val collections by vm.collections.collectAsState(initial = emptyList())
    val saveMessage = vm.saveMessage
    val testResult = vm.lastTest

    val available = states.filter { state ->
        !state.id.isBlocked &&
            (state.status == ApiConnectionStatus.READY || state.status == ApiConnectionStatus.CONNECTED)
    }
    val categories = listOf(
        ArtCategory.MUSEUM_ART, ArtCategory.NATURE, ArtCategory.LANDSCAPE, ArtCategory.OCEAN,
        ArtCategory.WILDLIFE, ArtCategory.BIRDS, ArtCategory.FLOWERS,
        ArtCategory.SPACE, ArtCategory.PLANETS, ArtCategory.ARCHITECTURE,
        ArtCategory.CITIES, ArtCategory.AUTOMOTIVE, ArtCategory.AMOLED,
        ArtCategory.ABSTRACT, ArtCategory.MINIMAL, ArtCategory.ANIME,
        ArtCategory.PORTRAIT, ArtCategory.PHOTOGRAPHY, ArtCategory.MACRO,
        ArtCategory.THREE_D
    )
    val staticHistory = vm.history.filter { it.contentType == "static" }

    Scaffold(topBar = {
        AppTopBar(
            title = "Günlük Duvar Kâğıdı",
            subtitle = "Çok kaynaklı otomatik rotasyon",
            onBack = onBack,
            actions = {
                Text(
                    "Kaynaklar",
                    color = AppColors.primary,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier
                        .heightIn(min = AppSpacing.minTouch)
                        .padding(horizontal = AppSpacing.sm)
                        .clickable(onClick = onOpenSources)
                )
            }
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
                            subtitle = "Seçili kaynak ve kategorilerden yeni bir görsel uygular.",
                            icon = Icons.Rounded.AutoAwesome,
                            checked = config.enabled,
                            onCheckedChange = { enabled ->
                                vm.updateWallpaper { it.copy(enabled = enabled) }
                            }
                        )
                        StatusBadge(
                            text = if (config.enabled) config.frequency.label else "Devre dışı",
                            tone = if (config.enabled) BadgeTone.POSITIVE else BadgeTone.NEUTRAL
                        )
                    }
                }
            }

            item { SectionLabel("Kaynak havuzu", action = "Yapılandır", onAction = onOpenSources) }
            item {
                if (available.isEmpty()) {
                    StateMessage(
                        title = "Kaynak yok",
                        message = "Bağlı bir sağlayıcı bulunamadı. API Sağlayıcıları ekranından bir anahtar kaydet.",
                        actionLabel = "Kaynaklara git",
                        onAction = onOpenSources
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                        Text(
                            "En az bir kaynak seç. Seçimler uygulama yeniden başladığında korunur.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.onSurfaceVariant
                        )
                        ChipsWrap {
                            available.forEach { state ->
                                val key = state.id.key
                                MultiSelectChip(
                                    label = state.id.label,
                                    selected = key in config.sourceKeys,
                                    onClick = {
                                        vm.updateWallpaper { current ->
                                            val next = if (key in current.sourceKeys) {
                                                current.sourceKeys - key
                                            } else current.sourceKeys + key
                                            current.copy(sourceKeys = next)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            item { SectionLabel("Yerel kaynaklar") }
            item {
                PremiumCard {
                    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                        Text(
                            "Favoriler, koleksiyonlar ve indirilenler çevrimdışı da aynı rotasyona katılır.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.onSurfaceVariant
                        )
                        ChipsWrap {
                            listOf(
                                LocalRotationSource.FAVORITES to "Favorilerim",
                                LocalRotationSource.DOWNLOADS to "İndirilenler",
                                LocalRotationSource.DAILY_ART to "Yerleşik Daily Art"
                            ).forEach { (key, label) ->
                                MultiSelectChip(
                                    label = label,
                                    selected = key in config.localSourceKeys,
                                    onClick = {
                                        vm.updateWallpaper { c ->
                                            c.copy(
                                                localSourceKeys = if (key in c.localSourceKeys) {
                                                    c.localSourceKeys - key
                                                } else c.localSourceKeys + key
                                            )
                                        }
                                    }
                                )
                            }
                        }
                        if (collections.isNotEmpty()) {
                            Text(
                                "Koleksiyonlar",
                                style = MaterialTheme.typography.labelMedium,
                                color = AppColors.secondary
                            )
                            ChipsWrap {
                                collections.forEach { collection ->
                                    val key = LocalRotationSource.collection(collection.id)
                                    MultiSelectChip(
                                        label = collection.name,
                                        selected = key in config.localSourceKeys,
                                        onClick = {
                                            vm.updateWallpaper { c ->
                                                c.copy(
                                                    localSourceKeys = if (key in c.localSourceKeys) {
                                                        c.localSourceKeys - key
                                                    } else c.localSourceKeys + key
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { SectionLabel("Kategoriler") }
            item {
                ChipsWrap {
                    categories.forEach { category ->
                        MultiSelectChip(
                            label = category.label,
                            selected = category.name in config.categoryNames,
                            onClick = {
                                vm.updateWallpaper { current ->
                                    val next = if (category.name in current.categoryNames) {
                                        current.categoryNames - category.name
                                    } else current.categoryNames + category.name
                                    current.copy(categoryNames = next)
                                }
                            }
                        )
                    }
                }
            }

            item { SectionLabel("Sıklık") }
            item {
                ChipsWrap {
                    RotationFrequency.entries.forEach { frequency ->
                        MultiSelectChip(
                            label = frequency.label,
                            selected = config.frequency == frequency,
                            onClick = { vm.updateWallpaper { it.copy(frequency = frequency) } }
                        )
                    }
                }
            }

            item { SectionLabel("Seçim stratejisi") }
            item {
                ChipsWrap {
                    RotationStrategy.entries.forEach { strategy ->
                        MultiSelectChip(
                            label = strategy.label,
                            selected = config.strategy == strategy,
                            onClick = { vm.updateWallpaper { it.copy(strategy = strategy) } }
                        )
                    }
                }
            }

            item { SectionLabel("Bağlantı ve indirme") }
            item {
                PremiumCard {
                    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)) {
                        SwitchSettingRow(
                            title = "Yalnızca Wi-Fi",
                            subtitle = "Mobil veride indirme yapmaz.",
                            icon = Icons.Rounded.Wifi,
                            checked = config.wifiOnly,
                            onCheckedChange = { vm.updateWallpaper { c -> c.copy(wifiOnly = it, mobileDataAllowed = !it) } }
                        )
                        SwitchSettingRow(
                            title = "Mobil veriye izin ver",
                            subtitle = "Wi-Fi yoksa mobil veri kullanılabilir.",
                            icon = Icons.Rounded.SignalCellularAlt,
                            checked = config.mobileDataAllowed,
                            enabled = !config.wifiOnly,
                            onCheckedChange = { vm.updateWallpaper { c -> c.copy(mobileDataAllowed = it) } }
                        )
                        SwitchSettingRow(
                            title = "Pil tasarrufunda duraklat",
                            checked = config.pauseOnBatterySaver,
                            onCheckedChange = { vm.updateWallpaper { c -> c.copy(pauseOnBatterySaver = it) } }
                        )
                    }
                }
            }

            item { SectionLabel("İndirme sınırı") }
            item {
                ChipsWrap {
                    listOf(10L, 25L, 50L).forEach { mb ->
                        MultiSelectChip(
                            label = "$mb MB",
                            selected = config.maxDownloadBytes == mb * 1024 * 1024,
                            onClick = { vm.updateWallpaper { it.copy(maxDownloadBytes = mb * 1024 * 1024) } }
                        )
                    }
                    listOf(1920, 2560, 3840).forEach { res ->
                        MultiSelectChip(
                            label = "$res px",
                            selected = config.maxResolution == res,
                            onClick = { vm.updateWallpaper { it.copy(maxResolution = res) } }
                        )
                    }
                }
            }

            item { SectionLabel("Duvar kâğıdı hedefi") }
            item {
                PremiumCard {
                    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)) {
                        SwitchSettingRow(
                            title = "Ana ekran",
                            subtitle = "Sistem ana ekran duvar kâğıdı (FLAG_SYSTEM).",
                            checked = config.targetHome,
                            onCheckedChange = { checked ->
                                vm.updateWallpaper { c ->
                                    if (!checked && !c.targetLock) c else c.copy(targetHome = checked)
                                }
                            }
                        )
                        SwitchSettingRow(
                            title = "Kilit ekranı",
                            subtitle = "Kilit ekranı duvar kâğıdı (FLAG_LOCK).",
                            checked = config.targetLock,
                            onCheckedChange = { checked ->
                                vm.updateWallpaper { c ->
                                    if (!checked && !c.targetHome) c else c.copy(targetLock = checked)
                                }
                            }
                        )
                        Text(
                            "İkisi birlikte açıksa her iki ekran güncellenir. Migrasyon sırasında hedef değiştirilmez.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.onSurfaceVariant
                        )
                    }
                }
            }

            item { SectionLabel("Teşhis ve son çalışma") }
            item {
                PremiumCard {
                    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                        StatusBadge(
                            text = "Otomatik değişim: ${if (config.enabled) "AÇIK" else "KAPALI"}",
                            tone = if (config.enabled) BadgeTone.POSITIVE else BadgeTone.NEUTRAL
                        )
                        DiagnosticsRow(
                            "Seçili kaynaklar",
                            (config.sourceKeys + config.localSourceKeys).joinToString(", ").ifBlank { "Yok" }
                        )
                        DiagnosticsRow(
                            "Seçili kategoriler",
                            config.categoryNames.joinToString(", ").ifBlank { "Tümü" }
                        )
                        DiagnosticsRow("Sıklık / strateji", "${config.frequency.label} · ${config.strategy.label}")
                        DiagnosticsRow(
                            "Hedef",
                            when {
                                config.targetHome && config.targetLock -> "Ana + kilit ekranı"
                                config.targetLock -> "Kilit ekranı"
                                else -> "Ana ekran"
                            }
                        )
                        DiagnosticsRow(
                            "Son başarılı değişim",
                            staticHistory.firstOrNull { it.appliedAt != null }?.let {
                                "${it.providerId} · ${formatTime(it.appliedAt ?: 0L)}"
                            } ?: "Henüz yok"
                        )
                        DiagnosticsRow(
                            "Son çalışma",
                            "${rotation.stage.label} · ${formatTime(rotation.at)}" +
                                if (rotation.providerId.isNotBlank()) " · ${rotation.providerId}" else ""
                        )
                        DiagnosticsRow(
                            "Son sonuç",
                            if (rotation.at == 0L) "Çalışma yok" else if (rotation.ok) "Başarılı" else "Başarısız / atlandı"
                        )
                        DiagnosticsRow("Son mesaj", rotation.message)
                        if (!rotation.ok && rotation.at != 0L && rotation.stage == RotationStage.FAILED) {
                            DiagnosticsRow("Son hata", rotation.message)
                        }
                        DiagnosticsRow("WorkManager", vm.workSummary)
                        DiagnosticsRow(
                            "Sonraki çalışma",
                            if (!config.enabled || config.frequency.hours == 0) "Zamanlanmadı"
                            else "Yaklaşık ${config.frequency.label} · WorkManager kesin saat garanti etmez"
                        )
                        DiagnosticsRow("İndirme sınırı", "${config.maxDownloadBytes / 1024 / 1024} MB · ${config.maxResolution} px")
                        if (migrationNotes.isNotBlank()) {
                            DiagnosticsRow("Tek seferlik migrasyon", migrationNotes.replace('\n', ' '))
                        }
                        if (saveMessage.isNotBlank()) DiagnosticsRow("Kaydetme", saveMessage)
                        testResult?.let { r ->
                            DiagnosticsRow(
                                "Test sonucu",
                                "${r.stage.label}: ${r.message}"
                            )
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        vm.commitSettings()
                    },
                    enabled = !vm.isSaving,
                    modifier = Modifier.fillMaxWidth().heightIn(min = AppSpacing.minTouch)
                ) {
                    Text("Ayarları Kaydet")
                }
            }

            item {
                Button(
                    onClick = { vm.testRotationNow() },
                    enabled = !vm.isRotating,
                    modifier = Modifier.fillMaxWidth().heightIn(min = AppSpacing.minTouch)
                ) {
                    androidx.compose.material3.Icon(Icons.Rounded.Refresh, contentDescription = null)
                    androidx.compose.foundation.layout.Spacer(Modifier.padding(AppSpacing.xs))
                    Text(if (vm.isRotating) "Değiştiriliyor…" else "Şimdi Test Et")
                }
            }

            item {
                Button(
                    onClick = {
                        vm.changeWallpaperNow()
                    },
                    enabled = !vm.isRotating,
                    modifier = Modifier.fillMaxWidth().heightIn(min = AppSpacing.minTouch)
                ) {
                    androidx.compose.material3.Icon(Icons.Rounded.Refresh, contentDescription = null)
                    androidx.compose.foundation.layout.Spacer(Modifier.padding(AppSpacing.xs))
                    Text("Şimdi Değiştir")
                }
            }

            item { SectionLabel("Son 30 günün geçmişi") }
            if (staticHistory.isEmpty()) {
                item {
                    StateMessage(
                        title = "Geçmiş boş",
                        message = "İlk otomatik değişimden sonra kayıtlar burada görünür."
                    )
                }
            } else {
                items(staticHistory.take(8), key = { it.id }) { entry ->
                    PremiumCard {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "${entry.providerId} · ${entry.remoteItemId}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AppColors.onBackground,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            StatusBadge(
                                text = if (entry.appliedAt != null) "Uygulandı" else "Seçildi",
                                tone = BadgeTone.POSITIVE
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticsRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = AppColors.onSurfaceVariant,
            modifier = Modifier.weight(0.9f)
        )
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            color = AppColors.onBackground,
            modifier = Modifier.weight(1.4f),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatTime(millis: Long): String = if (millis <= 0L) {
    "—"
} else {
    java.text.SimpleDateFormat("d MMM, HH:mm", java.util.Locale("tr", "TR"))
        .format(java.util.Date(millis))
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
