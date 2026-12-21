package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ZeroEpochColorScheme = darkColorScheme(
    primary = SolarAmber,
    onPrimary = TextOnAccent,
    primaryContainer = SolarAmberDim,
    onPrimaryContainer = SolarAmberGlow,
    secondary = OrbitalCyan,
    onSecondary = TextOnAccent,
    secondaryContainer = ColorTokens.CyanContainer,
    onSecondaryContainer = OrbitalCyanSoft,
    tertiary = HydroTeal,
    onTertiary = TextOnAccent,
    tertiaryContainer = HydroTealDim,
    onTertiaryContainer = HydroTeal,
    background = CosmicBackground,
    onBackground = TextPrimary,
    surface = CosmicSurface,
    onSurface = TextPrimary,
    surfaceVariant = CosmicSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = CosmicVoid,
    surfaceContainerLow = CosmicBackground,
    surfaceContainer = CosmicSurface,
    surfaceContainerHigh = CosmicSurfaceHigh,
    surfaceContainerHighest = CosmicSurfaceHighest,
    outline = CosmicOutline,
    outlineVariant = CosmicOutlineSubtle,
    error = SolarCrimson,
    onError = TextOnAccent
)

private object ColorTokens {
    val CyanContainer = androidx.compose.ui.graphics.Color(0xFF0E334A)
}

val ZeroEpochShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ZeroEpochTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ZeroEpochColorScheme,
        typography = ZeroEpochTypography,
        shapes = ZeroEpochShapes,
        content = content
    )
}
