package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val HirayaDarkColorScheme = darkColorScheme(
    primary = HirayaViolet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF331B5C),
    onPrimaryContainer = HirayaVioletSoft,
    secondary = HirayaGold,
    onSecondary = Color(0xFF1A1200),
    secondaryContainer = Color(0xFF3B2D0E),
    onSecondaryContainer = HirayaGold,
    tertiary = HirayaMagenta,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF4C142B),
    onTertiaryContainer = Color(0xFFFFB2CE),
    background = HirayaVoid,
    onBackground = HirayaTextPrimary,
    surface = HirayaSurface,
    onSurface = HirayaTextPrimary,
    surfaceVariant = HirayaSurfaceElevated,
    onSurfaceVariant = HirayaTextSecondary,
    outline = HirayaBorder,
    outlineVariant = Color(0xFF211D37),
    error = HirayaCrimson,
    onError = Color.White
)

@Composable
fun HirayaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = HirayaDarkColorScheme,
        typography = HirayaTypography,
        shapes = HirayaShapes,
        content = content
    )
}
