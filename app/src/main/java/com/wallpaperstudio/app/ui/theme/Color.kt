package com.wallpaperstudio.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wallpaperstudio.app.domain.model.ThemeMode
import com.wallpaperstudio.app.domain.model.ThemePersonality

// Legacy tokens kept for compatibility with older code/tests. New screens
// should always read through AppColors / MaterialTheme so they follow the
// selected palette.
val Background = Color(0xFF0B0F1A)
val Surface = Color(0xFF151A2B)
val SurfaceVariant = Color(0xFF202842)
val Primary = Color(0xFF7C5CFF)
val Secondary = Color(0xFF00D4FF)
val Tertiary = Color(0xFFFFB86B)
val OnBackground = Color(0xFFF3F4FA)
val OnSurfaceVariant = Color(0xFFAAB4CC)
val Outline = Color(0xFF343D58)
val Error = Color(0xFFFF6B78)

val OnPrimary = Color(0xFFFFFFFF)
val OnTertiary = Color(0xFF3B2A00)
val PrimaryContainer = Color(0xFF4D3BB8)
val OnPrimaryContainer = Color(0xFFF1EDFF)
val SurfaceHigh = Color(0xFF1C2340)

/**
 * The single canonical token set for one of the seven themes. Every colour and
 * shape used by app chrome comes from here (MaterialTheme mirrors the colours).
 * Artwork and live-wallpaper previews intentionally keep their own colours.
 */
data class ThemePalette(
    val mode: ThemeMode,
    val isDark: Boolean,
    val personality: ThemePersonality,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    /** Elevated surface ("surfaceHigh" in older code). */
    val elevatedSurface: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val onBackground: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
    val error: Color,
    /** Semantic success/warning are distinct from the decorative accent colours. */
    val success: Color,
    val warning: Color,
    val statusBar: Color = background,
    val navigationBar: Color = background,
    val cardRadius: Dp = 20.dp,
    val controlRadius: Dp = 14.dp,
    val cardElevation: Dp = 0.dp,
    val borderAlpha: Float = 0.10f
) {
    /** Backwards-compatible alias used by older components. */
    val surfaceHigh: Color get() = elevatedSurface
}

/** Midnight Violet — the design-kit default: deep navy, violet + cyan. */
private val MidnightViolet = ThemePalette(
    mode = ThemeMode.MIDNIGHT_VIOLET,
    isDark = true,
    personality = ThemePersonality.STANDARD,
    background = Color(0xFF0B0F1A),
    surface = Color(0xFF151A2B),
    surfaceVariant = Color(0xFF202842),
    elevatedSurface = Color(0xFF1C2340),
    primary = Color(0xFF7C5CFF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF4D3BB8),
    onPrimaryContainer = Color(0xFFF1EDFF),
    secondary = Color(0xFF00D4FF),
    onSecondary = Color(0xFF00202A),
    secondaryContainer = Color(0xFF0B3B4A),
    onSecondaryContainer = Color(0xFFD6FAFF),
    tertiary = Color(0xFFFFB86B),
    onTertiary = Color(0xFF3B2A00),
    onBackground = Color(0xFFF3F4FA),
    onSurfaceVariant = Color(0xFFAAB4CC),
    outline = Color(0xFF343D58),
    error = Color(0xFFFF6B78),
    success = Color(0xFF4ADE80),
    warning = Color(0xFFFFB454)
)

/** Pure AMOLED Black — true #000000, high contrast, minimal decoration. */
private val PureAmoledBlack = ThemePalette(
    mode = ThemeMode.AMOLED_PURE_BLACK,
    isDark = true,
    personality = ThemePersonality.AMOLED,
    background = Color(0xFF000000),
    surface = Color(0xFF080808),
    surfaceVariant = Color(0xFF121212),
    elevatedSurface = Color(0xFF121212),
    primary = Color(0xFF8B5CFF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF2E1B5E),
    onPrimaryContainer = Color(0xFFF3E8FF),
    secondary = Color(0xFF00D4FF),
    onSecondary = Color(0xFF00202A),
    secondaryContainer = Color(0xFF06333B),
    onSecondaryContainer = Color(0xFFD0FBFF),
    tertiary = Color(0xFFB26CFF),
    onTertiary = Color(0xFFFFFFFF),
    onBackground = Color(0xFFFFFFFF),
    onSurfaceVariant = Color(0xFFA8A8B5),
    outline = Color(0xFF222222),
    error = Color(0xFFFF5A6E),
    success = Color(0xFF3DDC97),
    warning = Color(0xFFFFB454),
    cardRadius = 14.dp,
    controlRadius = 10.dp,
    borderAlpha = 0.55f
)

/** Ocean Blue — deep maritime navy with cyan and aqua highlights. */
private val OceanBlue = ThemePalette(
    mode = ThemeMode.OCEAN_BLUE,
    isDark = true,
    personality = ThemePersonality.STANDARD,
    background = Color(0xFF071A2B),
    surface = Color(0xFF0E2A44),
    surfaceVariant = Color(0xFF143A5C),
    elevatedSurface = Color(0xFF1B4A72),
    primary = Color(0xFF3DA9FC),
    onPrimary = Color(0xFF001B33),
    primaryContainer = Color(0xFF134A7A),
    onPrimaryContainer = Color(0xFFDCEFFF),
    secondary = Color(0xFF6EE7F2),
    onSecondary = Color(0xFF00262B),
    secondaryContainer = Color(0xFF0E4A55),
    onSecondaryContainer = Color(0xFFDAFBFF),
    tertiary = Color(0xFFFFC857),
    onTertiary = Color(0xFF3A2800),
    onBackground = Color(0xFFE8F6FF),
    onSurfaceVariant = Color(0xFFA9C8DE),
    outline = Color(0xFF2C5B7D),
    error = Color(0xFFFF7A7A),
    success = Color(0xFF34D399),
    warning = Color(0xFFFFC857)
)

/** Emerald Forest — botanical greens with a warm gold secondary accent. */
private val EmeraldForest = ThemePalette(
    mode = ThemeMode.EMERALD_FOREST,
    isDark = true,
    personality = ThemePersonality.STANDARD,
    background = Color(0xFF07170F),
    surface = Color(0xFF0F2A1C),
    surfaceVariant = Color(0xFF173D2A),
    elevatedSurface = Color(0xFF1E4E36),
    primary = Color(0xFF34D399),
    onPrimary = Color(0xFF00291B),
    primaryContainer = Color(0xFF15563D),
    onPrimaryContainer = Color(0xFFD8FFEC),
    secondary = Color(0xFFA7F3D0),
    onSecondary = Color(0xFF003024),
    secondaryContainer = Color(0xFF165540),
    onSecondaryContainer = Color(0xFFE0FFF2),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF3A2900),
    onBackground = Color(0xFFEAFBF1),
    onSurfaceVariant = Color(0xFFA7C9B5),
    outline = Color(0xFF2C6146),
    error = Color(0xFFFF7A7A),
    success = Color(0xFF6EE7B7),
    warning = Color(0xFFFFD166)
)

/** Sunset Amber — warm dusk browns with amber and coral accents. */
private val SunsetAmber = ThemePalette(
    mode = ThemeMode.SUNSET_AMBER,
    isDark = true,
    personality = ThemePersonality.STANDARD,
    background = Color(0xFF1F1208),
    surface = Color(0xFF2E1B0E),
    surfaceVariant = Color(0xFF3F2816),
    elevatedSurface = Color(0xFF53351C),
    primary = Color(0xFFFFB454),
    onPrimary = Color(0xFF3A2000),
    primaryContainer = Color(0xFF6B420E),
    onPrimaryContainer = Color(0xFFFFE9C2),
    secondary = Color(0xFFFF7A59),
    onSecondary = Color(0xFF3A0F06),
    secondaryContainer = Color(0xFF6B2A1A),
    onSecondaryContainer = Color(0xFFFFE0D6),
    tertiary = Color(0xFFFFD99A),
    onTertiary = Color(0xFF423000),
    onBackground = Color(0xFFFFF6EA),
    onSurfaceVariant = Color(0xFFD8BFA6),
    outline = Color(0xFF6B4A2E),
    error = Color(0xFFFF8A80),
    success = Color(0xFF7BE495),
    warning = Color(0xFFFFB454)
)

/** Light Gallery — neutral gallery-white with indigo accents. */
private val LightGallery = ThemePalette(
    mode = ThemeMode.LIGHT_GALLERY,
    isDark = false,
    personality = ThemePersonality.STANDARD,
    background = Color(0xFFF5F6FB),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE6E9F5),
    elevatedSurface = Color(0xFFF0F2FA),
    primary = Color(0xFF5B3FD6),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDDD6FF),
    onPrimaryContainer = Color(0xFF1B0F45),
    secondary = Color(0xFF006B87),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFC6EEFF),
    onSecondaryContainer = Color(0xFF003549),
    tertiary = Color(0xFF8A4A00),
    onTertiary = Color(0xFFFFFFFF),
    onBackground = Color(0xFF151A2B),
    onSurfaceVariant = Color(0xFF4A5470),
    outline = Color(0xFFB8C0D6),
    error = Color(0xFFB3261E),
    success = Color(0xFF2E7D32),
    warning = Color(0xFFB26A00)
)

/**
 * Neon Cyber — deep black/graphite with electric cyan, neon magenta and
 * electric purple. Distinct from Midnight Violet: near-black surfaces, high
 * chromatic accents and only controlled luminous borders (no full-page glow).
 */
private val NeonCyberpunk = ThemePalette(
    mode = ThemeMode.NEON_CYBER,
    isDark = true,
    personality = ThemePersonality.NEON,
    background = Color(0xFF050508),
    surface = Color(0xFF0C0C12),
    surfaceVariant = Color(0xFF141420),
    elevatedSurface = Color(0xFF141420),
    primary = Color(0xFF00E5FF),
    onPrimary = Color(0xFF001014),
    primaryContainer = Color(0xFF07343A),
    onPrimaryContainer = Color(0xFFCFFFFF),
    secondary = Color(0xFFFF35B8),
    onSecondary = Color(0xFF2B0024),
    secondaryContainer = Color(0xFF3A0B2A),
    onSecondaryContainer = Color(0xFFFFD9F7),
    tertiary = Color(0xFF9B5CFF),
    onTertiary = Color(0xFF1E0038),
    onBackground = Color(0xFFF5F1FF),
    onSurfaceVariant = Color(0xFFB9AFCF),
    outline = Color(0xFF2A2A3A),
    error = Color(0xFFFF4D6D),
    success = Color(0xFF00FFA3),
    warning = Color(0xFFFFC247),
    cardRadius = 18.dp,
    controlRadius = 14.dp,
    borderAlpha = 0.38f
)

/** One canonical registry — all seven themes, no duplicates. */
fun paletteFor(mode: ThemeMode): ThemePalette = when (mode) {
    ThemeMode.MIDNIGHT_VIOLET -> MidnightViolet
    ThemeMode.AMOLED_PURE_BLACK -> PureAmoledBlack
    ThemeMode.OCEAN_BLUE -> OceanBlue
    ThemeMode.EMERALD_FOREST -> EmeraldForest
    ThemeMode.SUNSET_AMBER -> SunsetAmber
    ThemeMode.LIGHT_GALLERY -> LightGallery
    ThemeMode.NEON_CYBER -> NeonCyberpunk
}

/** Exposes the active palette to shared components that need theme-specific effects. */
val LocalAppPalette = compositionLocalOf { MidnightViolet }

object AppThemeEffects {
    val personality: ThemePersonality @Composable get() = LocalAppPalette.current.personality
    val isNeon: Boolean @Composable get() = personality == ThemePersonality.NEON
    val isPureBlack: Boolean @Composable get() = personality == ThemePersonality.AMOLED

    val cardBorderColor: Color @Composable get() {
        val p = LocalAppPalette.current
        // Only Neon gets a luminous border; all other themes use a restrained outline.
        return if (p.personality == ThemePersonality.NEON) {
            p.primary.copy(alpha = p.borderAlpha)
        } else {
            p.outline.copy(alpha = p.borderAlpha)
        }
    }
}

/**
 * Theme-aware aliases. Screens use these so the same layout renders correctly
 * in all seven themes.
 */
object AppColors {
    val background: Color @Composable get() = MaterialTheme.colorScheme.background
    val surface: Color @Composable get() = MaterialTheme.colorScheme.surface
    val surfaceVariant: Color @Composable get() = MaterialTheme.colorScheme.surfaceVariant
    val elevatedSurface: Color @Composable get() = LocalAppPalette.current.elevatedSurface
    val surfaceHigh: Color @Composable get() = elevatedSurface
    val primary: Color @Composable get() = MaterialTheme.colorScheme.primary
    val secondary: Color @Composable get() = MaterialTheme.colorScheme.secondary
    val tertiary: Color @Composable get() = MaterialTheme.colorScheme.tertiary
    val onBackground: Color @Composable get() = MaterialTheme.colorScheme.onBackground
    val onSurface: Color @Composable get() = MaterialTheme.colorScheme.onSurface
    val onPrimary: Color @Composable get() = MaterialTheme.colorScheme.onPrimary
    val onSurfaceVariant: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
    val outline: Color @Composable get() = MaterialTheme.colorScheme.outline
    val error: Color @Composable get() = MaterialTheme.colorScheme.error
    val success: Color @Composable get() = LocalAppPalette.current.success
    val warning: Color @Composable get() = LocalAppPalette.current.warning
}
