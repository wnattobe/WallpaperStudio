package com.wallpaperstudio.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Museum
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wallpaperstudio.app.credentials.ApiConnectionStatus
import com.wallpaperstudio.app.credentials.ApiProviderId
import com.wallpaperstudio.app.credentials.ApiProviderState
import com.wallpaperstudio.app.museum.MuseumGraph
import com.wallpaperstudio.app.ui.theme.AppColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Profile → Settings → API Providers.
 *
 * Lists every supported source with its real, derived status. Nothing is marked
 * connected until a live request has actually succeeded; a key-gated provider
 * without a key says so and offers no fake success state.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApiProvidersScreen(
    onBack: () -> Unit,
    onOpenProvider: (ApiProviderId) -> Unit
) {
    val credentials = remember { MuseumGraph.credentials }
    val states by credentials.states.collectAsState()
    val ready by credentials.ready.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("API Sağlayıcıları", style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    "Müze ve görsel servisleri. Anahtar gerektiren sağlayıcılar için anahtarını " +
                        "buradan girebilirsin; kayıtlı anahtarlar yalnızca maskeli gösterilir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.onSurfaceVariant
                )
            }

            if (!ready) {
                item {
                    Text(
                        "Anahtarlar okunuyor…",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.onSurfaceVariant
                    )
                }
            }

            items(states, key = { it.id.key }) { state ->
                ProviderCard(state = state, onClick = { onOpenProvider(state.id) })
            }

            item {
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AppColors.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Anahtarlar cihazda Android Keystore ile şifrelenmiş olarak saklanır ve " +
                            "yedeklemelere dahil edilmez. İstemci tarafındaki bir anahtar, cihaza " +
                            "fiziksel erişimi olan biri tarafından yine de elde edilebilir; bu yüzden " +
                            "anahtarlarını yalnızca kişisel kullanım için oluştur.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProviderCard(state: ApiProviderState, onClick: () -> Unit) {
    val provider = state.id
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = AppColors.surface,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(12.dp), color = AppColors.surfaceVariant) {
                    Icon(
                        providerIcon(provider),
                        contentDescription = null,
                        tint = AppColors.onBackground,
                        modifier = Modifier.size(40.dp).padding(9.dp)
                    )
                }
                Spacer(Modifier.size(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        provider.label,
                        style = MaterialTheme.typography.titleSmall,
                        color = AppColors.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    ProviderStatusChip(state.status)
                }
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = AppColors.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(10.dp))
            Text(
                provider.description,
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(8.dp))
            KeyLine(state)

            state.lastSuccessAt?.let { moment ->
                Text(
                    "Son başarılı bağlantı: ${formatMoment(moment)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AppColors.secondary
                )
            }
            state.lastError?.let { error ->
                Spacer(Modifier.height(4.dp))
                Text(
                    "Son hata: $error",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun KeyLine(state: ApiProviderState) {
    val text = when {
        state.maskedKey != null -> "Anahtar: ${state.maskedKey}"
        state.id.requiresKey -> "Anahtar gerekli · eklemek için dokun"
        else -> "API anahtarı gerekmez"
    }
    val color = if (state.maskedKey != null) AppColors.primary else AppColors.onSurfaceVariant
    Text(text, style = MaterialTheme.typography.labelMedium, color = color, fontWeight = FontWeight.Medium)
}

/** Status pill. Connected only ever comes from a real successful request. */
@Composable
fun ProviderStatusChip(status: ApiConnectionStatus) {
    val color = statusColor(status)
    Surface(shape = RoundedCornerShape(50), color = color.copy(alpha = 0.16f)) {
        Text(
            status.label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun statusColor(status: ApiConnectionStatus): Color = when (status) {
    ApiConnectionStatus.CONNECTED, ApiConnectionStatus.READY -> AppColors.secondary
    ApiConnectionStatus.KEY_REQUIRED, ApiConnectionStatus.NOT_CONFIGURED,
    ApiConnectionStatus.UNVERIFIED -> AppColors.tertiary
    ApiConnectionStatus.FAILED, ApiConnectionStatus.RATE_LIMITED -> MaterialTheme.colorScheme.error
    ApiConnectionStatus.UNAVAILABLE -> AppColors.tertiary
}

fun providerIcon(provider: ApiProviderId): ImageVector = when (provider) {
    ApiProviderId.SMITHSONIAN -> Icons.Rounded.AccountBalance
    ApiProviderId.EUROPEANA -> Icons.Rounded.Public
    ApiProviderId.HARVARD -> Icons.Rounded.School
    ApiProviderId.RIJKS -> Icons.Rounded.Museum
    ApiProviderId.NGA -> Icons.Rounded.Palette
    ApiProviderId.CLEVELAND -> Icons.Rounded.Brush
    ApiProviderId.LOC -> Icons.Rounded.LibraryBooks
    ApiProviderId.ARTIC -> Icons.Rounded.Image
    ApiProviderId.WIKIMEDIA -> Icons.Rounded.Language
    ApiProviderId.OPENVERSE -> Icons.Rounded.TravelExplore
    ApiProviderId.NPS -> Icons.Rounded.AccountBalance
    ApiProviderId.USGS -> Icons.Rounded.Language
    ApiProviderId.NOAA -> Icons.Rounded.Public
    ApiProviderId.FLICKR -> Icons.Rounded.Image
    ApiProviderId.WALLHAVEN -> Icons.Rounded.TravelExplore
}

fun formatMoment(millis: Long): String =
    SimpleDateFormat("d MMM yyyy, HH:mm", Locale("tr", "TR")).format(Date(millis))
