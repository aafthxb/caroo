package com.caroo.vehiclestudio.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

// Strictly dark-mode only. Material You Dynamic Color is completely disabled.
private val CarooDarkColorScheme = darkColorScheme(
    primary = AccentPrimary,
    onPrimary = OnAccent,
    primaryContainer = SurfaceElevated,
    onPrimaryContainer = TextPrimary,
    secondary = SurfaceElevated,
    onSecondary = TextPrimary,
    secondaryContainer = SurfaceElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = StatusReady,
    onTertiary = OnAccent,
    background = CanvasBg,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = CanvasBg,
    surfaceContainerLow = SurfaceCard,
    surfaceContainer = SurfaceCard,
    surfaceContainerHigh = SurfaceElevated,
    surfaceContainerHighest = SurfaceElevated,
    outline = BorderStrong,
    outlineVariant = BorderSubtle,
    error = StatusError,
    onError = TextPrimary
)

// Architectural geometry: 6–8dp corners (no bubbly shapes)
private val CarooShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(10.dp)
)

@Composable
fun CarooTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CarooDarkColorScheme,
        typography = CarooTypography,
        shapes = CarooShapes,
        content = content
    )
}
