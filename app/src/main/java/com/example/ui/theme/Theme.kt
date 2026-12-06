package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AppColorScheme = darkColorScheme(
    primary = StarGold,
    onPrimary = StarSeaVoid,
    primaryContainer = StarGoldContainer,
    onPrimaryContainer = StarGold,
    secondary = NeonCyan,
    onSecondary = StarSeaVoid,
    secondaryContainer = NeonCyanContainer,
    onSecondaryContainer = NeonCyan,
    tertiary = BerryRose,
    onTertiary = StarSeaVoid,
    tertiaryContainer = BerryRoseContainer,
    onTertiaryContainer = BerryRose,
    background = StarSeaVoid,
    onBackground = TextPrimary,
    surface = StarSeaSurface,
    onSurface = TextPrimary,
    surfaceVariant = StarSeaSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLow = StarSeaSurface,
    surfaceContainer = StarSeaSurfaceElevated,
    surfaceContainerHigh = StarSeaCard,
    outline = StarSeaOutline,
    outlineVariant = StarSeaOutline.copy(alpha = 0.45f),
    error = BerryRose,
    onError = StarSeaVoid,
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun Family218Theme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AppColorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
