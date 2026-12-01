package com.wallpaperstudio.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.wallpaperstudio.app.domain.model.ThemeMode
import com.wallpaperstudio.app.domain.model.ThemePersonality

private fun typography(
    family: FontFamily,
    accentFamily: FontFamily = FontFamily.Default,
    compact: Boolean = false,
    technical: Boolean = false
): Typography {
    val baseBody = if (compact) 15.sp else 16.sp
    val baseLine = if (compact) 21.sp else 24.sp
    // Start from the full Material 3 typography so unspecified styles keep
    // their platform defaults (bottom-nav labels, dialogs, tooltips, etc.).
    return Typography().copy(
        displaySmall = TextStyle(
            fontFamily = family,
            fontWeight = if (technical) FontWeight.Medium else FontWeight.Bold,
            fontSize = 30.sp,
            lineHeight = 36.sp,
            letterSpacing = if (technical) (-0.5).sp else 0.sp
        ),
        headlineMedium = TextStyle(
            fontFamily = family,
            fontWeight = if (technical) FontWeight.Medium else FontWeight.Bold,
            fontSize = 26.sp,
            lineHeight = 32.sp
        ),
        headlineSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 22.sp,
            lineHeight = 28.sp
        ),
        titleMedium = TextStyle(
            fontFamily = accentFamily,
            fontWeight = if (technical) FontWeight.Medium else FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            letterSpacing = if (technical) 0.8.sp else 0.15.sp
        ),
        titleSmall = TextStyle(
            fontFamily = accentFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            letterSpacing = if (technical) 0.6.sp else 0.1.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = baseBody,
            lineHeight = baseLine,
            letterSpacing = 0.5.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = if (compact) 19.sp else 20.sp,
            letterSpacing = 0.25.sp
        ),
        bodySmall = TextStyle(
            fontFamily = accentFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = if (technical) 0.7.sp else 0.4.sp
        ),
        // Navigation-bar labels use labelMedium on narrow 72dp tabs: keep this
        // style compact and system-sans so no tab label wraps in any theme.
        labelMedium = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.15.sp
        ),
        labelSmall = TextStyle(
            fontFamily = accentFamily,
            fontWeight = if (technical) FontWeight.Bold else FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            letterSpacing = if (technical) 1.2.sp else 0.4.sp
        )
    )
}

/** Default system sans (Roboto on Android) — Turkish characters supported. */
val AppTypography: Typography = typography(FontFamily.Default)

private val CompactTypography = typography(FontFamily.Default, compact = true)
private val CyberTypography = typography(FontFamily.Default, technical = true)
/** One typography registry driven by the same theme model as the palettes. */
fun typographyFor(mode: ThemeMode): Typography = when (paletteFor(mode).personality) {
    ThemePersonality.STANDARD -> AppTypography
    ThemePersonality.AMOLED -> CompactTypography
    ThemePersonality.NEON -> CyberTypography
}
