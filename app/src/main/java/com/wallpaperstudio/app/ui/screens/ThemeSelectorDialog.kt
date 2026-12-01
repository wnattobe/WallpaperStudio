package com.wallpaperstudio.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wallpaperstudio.app.domain.model.ThemeGroup
import com.wallpaperstudio.app.domain.model.ThemeMode
import com.wallpaperstudio.app.domain.model.ThemePersonality
import com.wallpaperstudio.app.ui.components.AppSpacing
import com.wallpaperstudio.app.ui.theme.AppColors
import com.wallpaperstudio.app.ui.theme.ThemePreviewContainer
import com.wallpaperstudio.app.ui.theme.paletteFor

/**
 * Unified theme selector. Every preview is rendered by [ThemePreviewContainer]
 * from the same tokens the real screens consume — no generated screenshots.
 * Selecting a card previews it; "Uygula" commits the choice immediately.
 */
@Composable
fun ThemeSelectorDialog(
    current: ThemeMode,
    onApply: (ThemeMode) -> Unit,
    onDismiss: () -> Unit
) {
    var preview by remember { mutableStateOf(current) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Tema", style = MaterialTheme.typography.headlineSmall, color = AppColors.onBackground)
                Text(
                    "Bir temayı seçerek önizle, sonra uygula.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.onSurfaceVariant
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
            ) {
                // Required final order: the seven themes are listed 1..7, so the
                // cyber group (Neon Cyber) comes last.
                for (group in listOf(
                    ThemeGroup.DARK_MINIMAL,
                    ThemeGroup.NATURE_WARM,
                    ThemeGroup.LIGHT,
                    ThemeGroup.CYBER_HACKER
                )) {
                    val modes = ThemeMode.entries.filter { it.group == group }
                    if (modes.isEmpty()) continue
                    item {
                        Text(
                            group.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = AppColors.secondary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = AppSpacing.sm, bottom = AppSpacing.xs)
                        )
                    }
                    items(modes.size) { index ->
                        val mode = modes[index]
                        ThemeChoiceCard(
                            mode = mode,
                            selected = mode == preview,
                            applied = mode == current,
                            onClick = { preview = mode }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(preview) }) {
                Text("Uygula", color = AppColors.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        }
    )
}

@Composable
private fun ThemeChoiceCard(
    mode: ThemeMode,
    selected: Boolean,
    applied: Boolean,
    onClick: () -> Unit
) {
    val palette = paletteFor(mode)
    val borderColor = if (selected) palette.primary else palette.outline.copy(alpha = 0.5f)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 108.dp)
            .clickable(onClick = onClick)
            .border(if (selected) 2.dp else 1.dp, borderColor, RoundedCornerShape(palette.cardRadius)),
        shape = RoundedCornerShape(palette.cardRadius),
        color = AppColors.surfaceVariant
    ) {
        Row(
            Modifier.padding(AppSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            ThemePreview(mode)
            Column(Modifier.weight(1f)) {
                Text(
                    mode.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = AppColors.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    mode.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (applied) {
                    Text(
                        "Şu an uygulanan",
                        style = MaterialTheme.typography.labelSmall,
                        color = AppColors.success
                    )
                }
            }
            if (selected) {
                Surface(
                    modifier = Modifier.size(26.dp).clickable(onClick = onClick),
                    shape = CircleShape,
                    color = AppColors.primary
                ) {
                    Box(Modifier.size(26.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = "Seçili tema",
                            tint = AppColors.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemePreview(mode: ThemeMode) {
    val p = paletteFor(mode)
    ThemePreviewContainer(mode) {
        Column(
            Modifier
                .width(92.dp)
                .clip(RoundedCornerShape(p.cardRadius))
                .background(p.background)
                .padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Top bar strip with its theme accent.
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(if (p.personality == ThemePersonality.NEON) 3.dp else 2.dp)
                    .background(p.primary)
            )
            Text(
                "Aa 12",
                style = MaterialTheme.typography.labelSmall,
                color = p.onBackground,
                maxLines = 1
            )
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(p.cardRadius))
                    .background(p.surface)
                    .border(1.dp, p.outline.copy(alpha = 0.6f), RoundedCornerShape(p.cardRadius))
                    .padding(5.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    Modifier
                        .width(48.dp)
                        .height(4.dp)
                        .background(p.primary.copy(alpha = 0.85f))
                )
                Box(
                    Modifier
                        .width(76.dp)
                        .height(3.dp)
                        .background(p.onSurfaceVariant.copy(alpha = 0.5f))
                )
            }
            // Sample button.
            Box(
                Modifier
                    .clip(RoundedCornerShape(p.controlRadius))
                    .background(p.primary)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text("Buton", style = MaterialTheme.typography.labelSmall, color = p.onPrimary)
            }
            // Sample navigation bar colours.
            Row(Modifier.fillMaxWidth().background(p.surfaceVariant).padding(3.dp)) {
                repeat(3) { index ->
                    val c = listOf(p.primary, p.secondary, p.tertiary)[index]
                    Spacer(
                        Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (index == 0) c else c.copy(alpha = 0.45f))
                    )
                    if (index < 2) Spacer(Modifier.size(10.dp))
                }
            }
        }
    }
}
