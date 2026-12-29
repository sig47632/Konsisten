package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val KonsistenDarkColorScheme = darkColorScheme(
    primary = AmberPrimary,
    onPrimary = ObsidianBg,
    primaryContainer = AmberDim,
    onPrimaryContainer = AmberSoft,
    secondary = SageAccent,
    onSecondary = ObsidianBg,
    secondaryContainer = SageDim,
    onSecondaryContainer = SageAccent,
    tertiary = SkyInfo,
    onTertiary = ObsidianBg,
    tertiaryContainer = SkyDim,
    onTertiaryContainer = SkyInfo,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = SurfaceCard,
    surfaceContainer = SurfaceCard,
    surfaceContainerHigh = SurfaceElevated,
    surfaceContainerHighest = SurfaceElevated,
    outline = SurfaceBorder,
    outlineVariant = SurfaceBorder,
    error = CoralAlert,
    onError = ObsidianBg,
    errorContainer = CoralDim,
    onErrorContainer = CoralAlert
)

val KonsistenShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KonsistenTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = KonsistenDarkColorScheme,
        typography = KonsistenTypography,
        shapes = KonsistenShapes,
        content = content
    )
}
