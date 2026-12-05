package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val HirayaDarkColorScheme = darkColorScheme(
    primary = HirayaChampagneGold,
    onPrimary = Color(0xFF14110A),
    primaryContainer = Color(0xFF2B2212),
    onPrimaryContainer = HirayaGoldLight,
    secondary = HirayaSkyBlue,
    onSecondary = Color(0xFF0E1422),
    secondaryContainer = Color(0xFF1A2230),
    onSecondaryContainer = Color(0xFFBFDBFE),
    tertiary = HirayaAmber,
    onTertiary = Color(0xFF19140A),
    tertiaryContainer = Color(0xFF282012),
    onTertiaryContainer = HirayaGoldPale,
    background = Color.Black,
    onBackground = HirayaTextPrimary,
    surface = Color(0xFF111114),
    onSurface = HirayaTextPrimary,
    surfaceVariant = Color(0xFF18181D),
    onSurfaceVariant = HirayaTextSecondary,
    outline = Color(0xFF2A2A32),
    outlineVariant = Color(0xFF1D1D24),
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
