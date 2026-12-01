package com.wallpaperstudio.app.ui.components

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wallpaperstudio.app.ui.theme.AppColors
import com.wallpaperstudio.app.ui.theme.AppThemeEffects
import com.wallpaperstudio.app.ui.theme.LocalAppPalette

/** 4/8dp spacing rhythm and shared radii, per UI/UX Pro layout rules. */
object AppSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp
    val cardRadius = 20.dp
    val pillRadius = 14.dp
    val minTouch = 48.dp
}

enum class BadgeTone { POSITIVE, WARNING, NEUTRAL, DANGER }

/**
 * Restrained premium card: midnight surface, subtle outline, no glow. Images
 * remain the visual focus, so cards never use gradients or large shadows.
 */
@Composable
fun PremiumCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(LocalAppPalette.current.cardRadius)
    Surface(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = AppColors.surface,
        tonalElevation = LocalAppPalette.current.cardElevation
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .border(1.dp, AppThemeEffects.cardBorderColor, shape)
                .padding(AppSpacing.md)
        ) { content() }
    }
}

@Composable
fun StatusBadge(
    text: String,
    tone: BadgeTone,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (tone) {
        BadgeTone.POSITIVE -> AppColors.success.copy(alpha = 0.16f) to AppColors.success
        BadgeTone.WARNING -> AppColors.warning.copy(alpha = 0.18f) to AppColors.warning
        BadgeTone.NEUTRAL -> AppColors.surfaceVariant to AppColors.onSurfaceVariant
        BadgeTone.DANGER -> AppColors.error.copy(alpha = 0.18f) to AppColors.error
    }
    Surface(
        modifier = modifier.heightIn(min = 28.dp),
        shape = RoundedCornerShape(LocalAppPalette.current.controlRadius),
        color = bg
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs),
            modifier = Modifier.padding(horizontal = AppSpacing.sm, vertical = AppSpacing.xs)
        ) {
            if (icon != null) Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
            Text(text, style = MaterialTheme.typography.labelSmall, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiSelectChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true
) {
    val palette = LocalAppPalette.current
    val accentSelected = selected && !AppThemeEffects.isPureBlack
    val selectedFill = palette.primary.copy(alpha = 0.20f)
    FilterChip(
        selected = selected,
        enabled = enabled,
        onClick = onClick,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = if (selected) {
            { Icon(Icons.Rounded.Check, contentDescription = "Seçili", modifier = Modifier.size(16.dp)) }
        } else null,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = palette.surfaceVariant,
            labelColor = palette.onBackground,
            selectedContainerColor = selectedFill,
            selectedLabelColor = palette.primary,
            selectedLeadingIconColor = palette.primary
        ),
        modifier = Modifier
            .heightIn(min = AppSpacing.minTouch)
            .then(
                if (accentSelected) Modifier.border(
                    1.dp,
                    palette.primary.copy(alpha = if (AppThemeEffects.isNeon) 0.55f else 0.42f),
                    RoundedCornerShape(palette.controlRadius)
                ) else Modifier
            )
    )
}

/** A full-width, minimum-48dp settings row with a real switch and clear labels. */
@Composable
fun SwitchSettingRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = AppSpacing.minTouch)
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(vertical = AppSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = AppColors.primary, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = AppColors.onBackground)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

@Composable
fun SectionLabel(
    title: String,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(top = AppSpacing.md, bottom = AppSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = AppColors.onBackground,
            modifier = Modifier.weight(1f)
        )
        if (action != null && onAction != null) {
            Text(
                action,
                style = MaterialTheme.typography.labelLarge,
                color = AppColors.primary,
                modifier = Modifier
                    .heightIn(min = AppSpacing.minTouch)
                    .clip(RoundedCornerShape(AppSpacing.sm))
                    .clickable(onClick = onAction)
                    .padding(horizontal = AppSpacing.sm),
                maxLines = 1
            )
        }
    }
}

/** Shared page introduction for primary destinations and utility screens. */
@Composable
fun ScreenHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = AppColors.onBackground,
            fontWeight = FontWeight.SemiBold
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = AppColors.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {}
) {
    Column {
        TopAppBar(
            title = {
                Column {
                    Text(title, style = MaterialTheme.typography.titleLarge, color = AppColors.onBackground)
                    if (subtitle != null) {
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            },
            navigationIcon = {
                if (onBack != null) {
                    IconButton(onClick = onBack, modifier = Modifier.size(AppSpacing.minTouch)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                }
            },
            actions = actions,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = AppColors.background,
                titleContentColor = AppColors.onBackground
            )
        )
        // A restrained accent line, never a background gradient. Neon Cyber gets
        // a 2dp cyan→magenta→purple sweep; other themes get a 1dp rule and
        // Pure AMOLED deliberately gets none.
        val accentPalette = LocalAppPalette.current
        if (!AppThemeEffects.isPureBlack) {
            val sweep = AppThemeEffects.isNeon
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(if (sweep) 2.dp else 1.dp)
                    .background(
                        if (sweep) {
                            Brush.horizontalGradient(
                                listOf(accentPalette.primary, accentPalette.secondary, accentPalette.tertiary)
                            )
                        } else {
                            SolidColor(accentPalette.primary.copy(alpha = 0.70f))
                        }
                    )
            )
        }
    }
}

/** Unified empty/error/loading state so no screen shows an unexplained blank area. */
@Composable
fun StateMessage(
    title: String,
    message: String,
    isError: Boolean = false,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(AppSpacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
    ) {
        Icon(
            imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.Refresh,
            contentDescription = null,
            tint = if (isError) MaterialTheme.colorScheme.error else AppColors.primary,
            modifier = Modifier.size(36.dp)
        )
        Text(title, style = MaterialTheme.typography.titleMedium, color = AppColors.onBackground)
        Text(
            message,
            style = MaterialTheme.typography.bodySmall,
            color = AppColors.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(AppSpacing.xs))
            androidx.compose.material3.Button(
                onClick = onAction,
                modifier = Modifier.heightIn(min = AppSpacing.minTouch)
            ) { Text(actionLabel) }
        }
    }
}

@Composable
fun InlineLoading(label: String = "Yükleniyor…") {
    Row(
        modifier = Modifier.fillMaxWidth().padding(AppSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
        Text(label, style = MaterialTheme.typography.bodySmall, color = AppColors.onSurfaceVariant)
    }
}

@Composable
fun AccentDivider(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.10f))
    )
}
