package com.readread.app.ui

import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class AppColors(
    val bg: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val text: Color,
    val textMuted: Color,
    val accent: Color,
    val danger: Color,
    val success: Color,
    val chartBar: Color,
    val overlay: Color
)

val LocalAppColors = staticCompositionLocalOf { lightPalette() }
val LocalIsDark = staticCompositionLocalOf { false }

@Composable
fun appColors(): AppColors = LocalAppColors.current

fun lightPalette() = AppColors(
    bg = Color(0xFFF4F4F6),
    surface = Color.White,
    surfaceAlt = Color(0xFFEBEBEE),
    text = Color(0xFF1D1D1F),
    textMuted = Color(0xFF86868B),
    accent = Color(0xFF007AFF),
    danger = Color(0xFFFF3B30),
    success = Color(0xFF34C759),
    chartBar = Color(0xFFDCDCE1),
    overlay = Color(0xF5FFFFFF)
)

fun darkPalette() = AppColors(
    bg = Color(0xFF101013),
    surface = Color(0xFF1B1B1F),
    surfaceAlt = Color(0xFF2A2A30),
    text = Color(0xFFF2F2F6),
    textMuted = Color(0xFF98989E),
    accent = Color(0xFF0A84FF),
    danger = Color(0xFFFF453A),
    success = Color(0xFF30D158),
    chartBar = Color(0xFF333339),
    overlay = Color(0xF51C1C21)
)

@Composable
fun ReadReadTheme(dark: Boolean, content: @Composable () -> Unit) {
    val p = if (dark) darkPalette() else lightPalette()
    CompositionLocalProvider(LocalAppColors provides p, LocalIsDark provides dark) {
        MaterialTheme(
            colorScheme = if (dark) darkColorScheme(
                primary = p.accent, background = p.bg, surface = p.surface,
                onBackground = p.text, onSurface = p.text, error = p.danger,
                secondaryContainer = p.surfaceAlt, onSecondaryContainer = p.text
            ) else lightColorScheme(
                primary = p.accent, background = p.bg, surface = p.surface,
                onBackground = p.text, onSurface = p.text, error = p.danger,
                secondaryContainer = p.surfaceAlt, onSecondaryContainer = p.text
            ),
            content = content
        )
    }
}
