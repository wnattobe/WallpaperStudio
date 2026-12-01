package com.wallpaperstudio.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wallpaperstudio.app.credentials.ApiConnectionStatus
import com.wallpaperstudio.app.credentials.ApiProviderId
import com.wallpaperstudio.app.credentials.ApiProviderState
import com.wallpaperstudio.app.credentials.ProviderGroup
import com.wallpaperstudio.app.museum.MuseumGraph
import com.wallpaperstudio.app.ui.components.AppSpacing
import com.wallpaperstudio.app.ui.components.AppTopBar
import com.wallpaperstudio.app.ui.components.BadgeTone
import com.wallpaperstudio.app.ui.components.PremiumCard
import com.wallpaperstudio.app.ui.components.SectionLabel
import com.wallpaperstudio.app.ui.components.StatusBadge
import com.wallpaperstudio.app.ui.theme.AppColors

/**
 * New Sources discovery. Providers are grouped by content type, and every card
 * states its real connection status and key requirement. No provider is shown
 * as connected merely because an adapter class exists.
 */
@Composable
fun SourcesScreen(
    onBack: () -> Unit,
    onOpenProvider: (ApiProviderId) -> Unit,
    onOpenProviders: () -> Unit
) {
    val credentials = remember { MuseumGraph.credentials }
    val states by credentials.states.collectAsState()
    val byId = states.associateBy { it.id }

    Scaffold(topBar = {
        AppTopBar(
            title = "Yeni Kaynaklar",
            subtitle = "İçerik evreni · görsel ve hareketli sağlayıcılar",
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
                Text(
                    "Kaynaklar içerik türüne göre düzenlenir. Anahtar gerektiren servisler " +
                        "API Sağlayıcıları ekranından yapılandırılır; anahtarsız kaynaklar hemen kullanılabilir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.onSurfaceVariant
                )
            }
            for (group in ProviderGroup.entries) {
                val providers = ApiProviderId.entries.filter { it.group == group }
                if (providers.isEmpty()) continue
                item {
                    SectionLabel(title = group.label)
                }
                items(providers, key = { it.key }) { provider ->
                    ProviderDiscoveryCard(
                        state = byId[provider],
                        onClick = { onOpenProvider(provider) }
                    )
                }
            }
            item {
                SectionLabel(title = "Hareket & Video")
            }
            item {
                PremiumCard(onClick = onOpenProviders) {
                    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)) {
                        Text("Wikimedia Motion", style = MaterialTheme.typography.titleMedium, color = AppColors.onBackground)
                        Text(
                            "Gerçek MP4/WebM kaynakları Canlı sekmesindeki Günlük Canlı akışında kullanılır. " +
                                "Kendi videoların Photo Picker ile eklenir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProviderDiscoveryCard(
    state: ApiProviderState?,
    onClick: () -> Unit
) {
    val provider = state?.id ?: return
    PremiumCard(onClick = onClick, modifier = Modifier.heightIn(min = 96.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    provider.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.onBackground,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val badge = when {
                    provider.isBlocked -> BadgeTone.DANGER to "BLOKE"
                    state.status == ApiConnectionStatus.CONNECTED ||
                        state.status == ApiConnectionStatus.READY -> BadgeTone.POSITIVE to state.status.label
                    provider.requiresKey && !state.hasKey -> BadgeTone.WARNING to "Anahtar gerekli"
                    else -> BadgeTone.NEUTRAL to state.status.label
                }
                StatusBadge(text = badge.second, tone = badge.first)
            }
            Text(
                provider.description,
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusBadge(
                    text = if (provider.requiresKey) "API anahtarı" else "Anahtarsız",
                    tone = if (provider.requiresKey) BadgeTone.WARNING else BadgeTone.NEUTRAL
                )
                provider.blockedReason?.let {
                    Text(
                        "  ·  $it",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                } ?: Text(
                    "  ·  ${provider.museumSource.homeUrl}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AppColors.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
