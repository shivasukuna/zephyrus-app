package com.helios.zephyrus.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(

    // Backgrounds
    background = DarkBg,
    onBackground = TextPrimary,

    surface = Surface,
    onSurface = TextPrimary,

    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = TextPrimary,

    // Primary (used by buttons, ripple fallback, etc.)
    primary = TextPrimary,
    onPrimary = DarkBg,

    primaryContainer = SurfaceVariant,
    onPrimaryContainer = TextPrimary,

    // Secondary
    secondary = TextPrimary,
    onSecondary = DarkBg,

    secondaryContainer = SurfaceVariant,
    onSecondaryContainer = TextPrimary,

    // Tertiary
    tertiary = TextPrimary,
    onTertiary = DarkBg,

    // Borders / outlines
    outline = Outline,

    // 🔥 CRITICAL (removes purple tint)
    surfaceTint = Color.Unspecified
)

@Composable
fun ZephyrusTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        content = content
    )
}