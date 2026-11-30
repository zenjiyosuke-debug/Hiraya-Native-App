package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val HirayaDarkColorScheme = darkColorScheme(
    primary = HirayaViolet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF2B2444),
    onPrimaryContainer = HirayaVioletSoft,
    secondary = HirayaGold,
    onSecondary = Color(0xFF161423),
    secondaryContainer = Color(0xFF382912),
    onSecondaryContainer = HirayaGoldLight,
    tertiary = HirayaMagenta,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF4B1535),
    onTertiaryContainer = Color(0xFFFBCFE8),
    background = HirayaVoid,
    onBackground = HirayaTextPrimary,
    surface = HirayaSurface,
    onSurface = HirayaTextPrimary,
    surfaceVariant = HirayaSurfaceElevated,
    onSurfaceVariant = HirayaTextSecondary,
    outline = HirayaBorder,
    outlineVariant = Color(0xFF29243D),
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
