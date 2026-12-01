package com.wallpaperstudio.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wallpaperstudio.app.domain.model.DownloadQuality
import com.wallpaperstudio.app.domain.model.ThemeMode
import com.wallpaperstudio.app.ui.navigation.ViewModels
import com.wallpaperstudio.app.ui.components.ScreenHeader
import com.wallpaperstudio.app.ui.theme.AppColors
import kotlinx.coroutines.launch

/**
 * Profile / settings. Every row here performs a real, persisted action:
 * auto-change, download quality, theme, cache management, collections and
 * battery-saver behavior. All data remains on-device.
 */
@Composable
fun ProfileScreen(
    onOpenRotation: () -> Unit,
    onOpenCollections: () -> Unit,
    onOpenApiProviders: () -> Unit,
    onOpenDailyLive: () -> Unit = {},
    onOpenSources: () -> Unit = {}
) {
    val context = LocalContext.current
    val vm = ViewModels.settings()
    val dailyVm = ViewModels.daily()
    val rotation by dailyVm.wallpaper.collectAsState()
    val quality by vm.downloadQuality.collectAsState()
    val themeMode by vm.theme.collectAsState()
    val scope = rememberCoroutineScope()

    var showAbout by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }
    var showQuality by remember { mutableStateOf(false) }
    var showTheme by remember { mutableStateOf(false) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 100.dp)
    ) {
        item {
            ScreenHeader("Profil", "Uygulamanı ve içeriklerini yönet")
        }

        item { SectionRow(title = "Duvar Kâğıdı") }
        item {
            SettingsRow(
                icon = Icons.Rounded.AutoAwesome,
                title = "Günlük Duvar Kâğıdı",
                subtitle = if (rotation.enabled) {
                    "Açık · ${rotation.frequency.label} · kaynak ve kategori ayarları"
                } else {
                    "Otomatik değişim kapalı · kaynak ve kategori ayarları"
                },
                onClick = onOpenRotation
            )
        }
        item {
            SettingsRow(
                icon = Icons.Rounded.Movie,
                title = "Günlük Canlı",
                subtitle = "Otomatik video ve efekt rotasyonu",
                onClick = onOpenDailyLive
            )
        }
        item {
            SettingsRow(
                icon = Icons.Rounded.Folder,
                title = "Koleksiyonlar",
                subtitle = "Koleksiyonlarını oluştur ve yönet",
                onClick = onOpenCollections
            )
        }
        item {
            SettingsRow(
                icon = Icons.Rounded.Download,
                title = "İndirme kalitesi",
                subtitle = quality.label,
                onClick = { showQuality = true }
            )
        }
        item { SectionRow(title = "Görünüm") }
        item {
            SettingsRow(
                icon = Icons.Rounded.Palette,
                title = "Tema",
                subtitle = "${themeMode.label} · 7 tema",
                onClick = { showTheme = true }
            )
        }

        item { SectionRow(title = "Hizmetler") }
        item {
            SettingsRow(
                icon = Icons.Rounded.TravelExplore,
                title = "Yeni Kaynaklar",
                subtitle = "İçerik evrenini keşfet",
                onClick = onOpenSources
            )
        }
        item {
            SettingsRow(
                icon = Icons.Rounded.Key,
                title = "API Sağlayıcıları",
                subtitle = "Müze ve görsel servisleri · anahtarlar şifreli saklanır",
                onClick = onOpenApiProviders
            )
        }

        item { SectionRow(title = "Depolama") }
        item {
            SettingsRow(
                icon = Icons.Rounded.Download,
                title = "Önbelleği temizle",
                subtitle = "İndirilen örnek duvar kâğıtları",
                onClick = {
                    vm.clearCache { bytes ->
                        Toast.makeText(
                            context,
                            if (bytes > 0) "Önbellek temizlendi (${bytes / 1024} KB)" else "Temizlenecek önbellek yok",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            )
        }

        item { SectionRow(title = "Pil") }
        item {
            SwitchRow(
                icon = Icons.Rounded.BatterySaver,
                title = "Pil tasarrufunda duraklat",
                subtitle = "Otomatik değiştirme ve canlı efektler durur",
                checked = rotation.pauseOnBatterySaver,
                onCheckedChange = { pause -> dailyVm.updateWallpaper { it.copy(pauseOnBatterySaver = pause) } }
            )
        }

        item { SectionRow(title = "Hakkında") }
        item { SettingsRow(icon = Icons.Rounded.PrivacyTip, title = "Gizlilik", subtitle = "Veriler cihazında kalır", onClick = { showPrivacy = true }) }
        item { SettingsRow(icon = Icons.Rounded.Info, title = "Hakkında", subtitle = "Sürüm 1.0.0", onClick = { showAbout = true }) }

        item {
            Text(
                "Tüm içerik ve kullanıcı verileri yalnızca cihazda saklanır; hesap/bulut yok.",
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
            )
        }
    }

    if (showQuality) {
        ChoiceDialog(
            title = "İndirme kalitesi",
            options = DownloadQuality.entries.map { it.name to it.label },
            selected = quality.name,
            onSelect = { name ->
                DownloadQuality.entries.firstOrNull { it.name == name }?.let { vm.setDownloadQuality(it) }
                showQuality = false
            },
            onDismiss = { showQuality = false }
        )
    }
    if (showTheme) {
        ThemeSelectorDialog(
            current = themeMode,
            onApply = { mode ->
                vm.setTheme(mode)
                showTheme = false
            },
            onDismiss = { showTheme = false }
        )
    }
    if (showPrivacy) InfoDialog("Gizlilik", "Wallpaper Studio hesap veya bulut senkronizasyonu kullanmaz. Favoriler, koleksiyonlar ve ayarlar yalnızca cihazında (Room + DataStore) saklanır. Ağ yokken favoriler ve indirilenler görüntülenebilir.", { showPrivacy = false })
    if (showAbout) InfoDialog("Hakkında", "Wallpaper Studio 1.0.0\nKlasik, Daily Art, Canlı ve 3D derinlik duvar kâğıtlarını tek çatıda toplayan bir uygulama.", { showAbout = false })
}

@Composable
private fun SectionRow(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.labelMedium,
        color = AppColors.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 20.dp, end = 16.dp, top = 18.dp, bottom = 4.dp)
    )
}

@Composable
private fun SettingsRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ListItem(
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick),
        headlineContent = { Text(title, color = AppColors.onBackground) },
        supportingContent = { Text(subtitle, color = AppColors.onSurfaceVariant) },
        leadingContent = {
            Surface(shape = RoundedCornerShape(12.dp), color = AppColors.surfaceVariant, modifier = Modifier.size(44.dp)) {
                Icon(icon, contentDescription = null, tint = AppColors.primary, modifier = Modifier.padding(10.dp))
            }
        },
        trailingContent = {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = AppColors.onSurfaceVariant)
        }
    )
}

@Composable
private fun SwitchRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(shape = RoundedCornerShape(12.dp), color = AppColors.surfaceVariant, modifier = Modifier.size(44.dp)) {
            Icon(icon, contentDescription = null, tint = AppColors.primary, modifier = Modifier.padding(10.dp))
        }
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = AppColors.onBackground, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, color = AppColors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ChoiceDialog(
    title: String,
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
    swatch: ((String) -> Color)? = null
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { (value, label) ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onSelect(value) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (swatch != null) {
                            Surface(shape = CircleShape, color = swatch(value)) {
                                Spacer(Modifier.size(18.dp))
                            }
                            Spacer(Modifier.size(12.dp))
                        }
                        RadioButton(selected = value == selected, onClick = { onSelect(value) })
                        Text(label, color = AppColors.onBackground, modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Kapat") } }
    )
}

@Composable
private fun InfoDialog(title: String, body: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tamam", color = AppColors.primary) }
        }
    )
}
