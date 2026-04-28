package com.ouroboros.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = Primary,
    secondary = Secondary,
    tertiary = PrimaryDim,
    background = SurfaceContainerLowest,
    surface = SurfaceContainerLow,
    error = Error,
    onPrimary = SurfaceContainerLowest,
    onSecondary = SurfaceContainerLowest,
    onBackground = OnSurface,
    onSurface = OnSurface,
    surfaceVariant = SurfaceContainerHigh,
    onSurfaceVariant = OnSurfaceVariant,
    outline = OutlineVariant
)

@Composable
fun MangaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography, // Bunu birazdan oluşturacağız
        content = content
    )
}
