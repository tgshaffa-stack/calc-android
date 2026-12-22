package com.example.calc.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.calc.Accent

val AccentRed = Color(0xFFFF5C6C)
val AccentGreen = Color(0xFF4ADE80)

/** Accent used by buttons, highlights and the background glow. */
val LocalAccent = staticCompositionLocalOf { AccentRed }

fun accentColor(accent: Accent): Color = when (accent) {
    Accent.RED -> AccentRed
    Accent.GREEN -> AccentGreen
}

/** Three soft colors for the liquid-glass background blobs. */
fun glowColors(accent: Accent): List<Color> = when (accent) {
    Accent.RED -> listOf(AccentRed, Color(0xFF8B5CF6), Color(0xFFF97316))
    Accent.GREEN -> listOf(AccentGreen, Color(0xFF0EA5E9), Color(0xFF14B8A6))
}

private val DarkColors = darkColorScheme(
    primary = AccentRed,
    onPrimary = Color.Black,
    background = Color(0xFF07070C),
    onBackground = Color.White,
    surface = Color(0xFF101018),
    onSurface = Color.White,
)

/** Dark-only theme. Light theme is intentionally not supported. */
@Composable
fun CalcTheme(accent: Accent, content: @Composable () -> Unit) {
    val color = accentColor(accent)
    val scheme = DarkColors.copy(primary = color, secondary = color)
    CompositionLocalProvider(LocalAccent provides color) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
