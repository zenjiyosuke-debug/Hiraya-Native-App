package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val HirayaDarkColorScheme = darkColorScheme(
    primary = HirayaPink,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF2D2540),
    onPrimaryContainer = HirayaPinkSoft,
    secondary = HirayaSkyBlue,
    onSecondary = Color(0xFF0E1422),
    secondaryContainer = Color(0xFF1F2D45),
    onSecondaryContainer = Color(0xFFBFDBFE),
    tertiary = HirayaChampagneGold,
    onTertiary = Color(0xFF19140A),
    tertiaryContainer = Color(0xFF332B1D),
    onTertiaryContainer = HirayaGoldPale,
    background = HirayaVoid,
    onBackground = HirayaTextPrimary,
    surface = HirayaSurface,
    onSurface = HirayaTextPrimary,
    surfaceVariant = HirayaSurfaceElevated,
    onSurfaceVariant = HirayaTextSecondary,
    outline = HirayaBorder,
    outlineVariant = Color(0xFF252B42),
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
