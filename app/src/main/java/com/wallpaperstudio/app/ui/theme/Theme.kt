package com.wallpaperstudio.app.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.wallpaperstudio.app.domain.model.ThemeMode

/** Single colour-scheme factory used by the app and by selector previews. */
fun colorSchemeFor(p: ThemePalette): ColorScheme = if (p.isDark) {
    darkColorScheme(
        primary = p.primary,
        onPrimary = p.onPrimary,
        primaryContainer = p.primaryContainer,
        onPrimaryContainer = p.onPrimaryContainer,
        secondary = p.secondary,
        onSecondary = p.onSecondary,
        secondaryContainer = p.secondaryContainer,
        onSecondaryContainer = p.onSecondaryContainer,
        tertiary = p.tertiary,
        onTertiary = p.onTertiary,
        background = p.background,
        surface = p.surface,
        surfaceVariant = p.surfaceVariant,
        onBackground = p.onBackground,
        onSurface = p.onBackground,
        onSurfaceVariant = p.onSurfaceVariant,
        outline = p.outline,
        error = p.error
    )
} else {
    lightColorScheme(
        primary = p.primary,
        onPrimary = p.onPrimary,
        primaryContainer = p.primaryContainer,
        onPrimaryContainer = p.onPrimaryContainer,
        secondary = p.secondary,
        onSecondary = p.onSecondary,
        secondaryContainer = p.secondaryContainer,
        onSecondaryContainer = p.onSecondaryContainer,
        tertiary = p.tertiary,
        onTertiary = p.onTertiary,
        background = p.background,
        surface = p.surface,
        surfaceVariant = p.surfaceVariant,
        onBackground = p.onBackground,
        onSurface = p.onBackground,
        onSurfaceVariant = p.onSurfaceVariant,
        outline = p.outline,
        error = p.error
    )
}

/** Shape personality: all current themes use rounded corners. */
fun shapesFor(p: ThemePalette): Shapes = Shapes(
    extraSmall = RoundedCornerShape(p.controlRadius / 2),
    small = RoundedCornerShape(p.controlRadius),
    medium = RoundedCornerShape(p.cardRadius),
    large = RoundedCornerShape(p.cardRadius + 4.dp)
)

/**
 * Applies one of the seven complete themes. Every screen and shared Compose
 * component reads MaterialTheme / AppColors, so a theme change recomposes the
 * whole app immediately, without an activity restart. The preference is
 * persisted in DataStore by the caller.
 */
@Composable
fun WallpaperStudioTheme(
    themeMode: ThemeMode = ThemeMode.MIDNIGHT_VIOLET,
    content: @Composable () -> Unit
) {
    val palette = paletteFor(themeMode)
    CompositionLocalProvider(LocalAppPalette provides palette) {
        val view = LocalView.current
        if (!view.isInEditMode) {
            SideEffect {
                // LocalView's context can be a ContextWrapper (ThemeOverlay,
                // Compose test host); a direct cast crashes there.
                val window = view.context.findActivity()?.window ?: return@SideEffect
                window.statusBarColor = palette.statusBar.toArgb()
                window.navigationBarColor = palette.navigationBar.toArgb()
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !palette.isDark
                    isAppearanceLightNavigationBars = !palette.isDark
                }
            }
        }

        MaterialTheme(
            colorScheme = colorSchemeFor(palette),
            typography = typographyFor(themeMode),
            shapes = shapesFor(palette),
            content = content
        )
    }
}

/** Walks ContextWrapper layers instead of assuming a bare Activity. */
private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Real Compose preview container for the theme selector: renders actual
 * MaterialTheme tokens from a candidate palette without touching the saved
 * preference or the Android window bars.
 */
@Composable
fun ThemePreviewContainer(
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val palette = paletteFor(themeMode)
    CompositionLocalProvider(LocalAppPalette provides palette) {
        MaterialTheme(
            colorScheme = colorSchemeFor(palette),
            typography = typographyFor(themeMode),
            shapes = shapesFor(palette),
            content = content
        )
    }
}
