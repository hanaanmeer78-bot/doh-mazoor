package com.kaushaliq.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val IndigoPrimary = Color(0xFF4F46E5)
private val CyanSecondary = Color(0xFF0891B2)
private val EmeraldTertiary = Color(0xFF059669)

private val LightColors = lightColorScheme(
    primary = IndigoPrimary,
    onPrimary = Color.White,
    secondary = CyanSecondary,
    onSecondary = Color.White,
    tertiary = EmeraldTertiary,
    background = Color(0xFFF4F6FB),
    onBackground = Color(0xFF0F172A),
    surface = Color.White,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE9EEF7),
    onSurfaceVariant = Color(0xFF475569)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF818CF8),
    onPrimary = Color(0xFF0B1021),
    secondary = Color(0xFF22D3EE),
    onSecondary = Color(0xFF0B1021),
    tertiary = Color(0xFF34D399),
    background = Color(0xFF0B1021),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF131A33),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1E2949),
    onSurfaceVariant = Color(0xFF94A3B8)
)

@Composable
fun KaushalIqTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
