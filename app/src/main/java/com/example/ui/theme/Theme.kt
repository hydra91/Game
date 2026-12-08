package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NeonPolyDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = ObsidianMidnight,
    primaryContainer = CyanMuted,
    onPrimaryContainer = ElectricCyan,
    secondary = HyperMagenta,
    onSecondary = ObsidianMidnight,
    secondaryContainer = ColorTokens.MagentaContainer,
    onSecondaryContainer = HyperMagenta,
    tertiary = SolarAmber,
    onTertiary = ObsidianMidnight,
    tertiaryContainer = ColorTokens.AmberContainer,
    onTertiaryContainer = SolarAmber,
    background = ObsidianMidnight,
    onBackground = TextPrimary,
    surface = SurfaceNavy,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorder,
    error = CrimsonDrop,
    onError = ObsidianMidnight
)

private object ColorTokens {
    val MagentaContainer = androidx.compose.ui.graphics.Color(0xFF4A1032)
    val AmberContainer = androidx.compose.ui.graphics.Color(0xFF453004)
}

val NeonPolyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NeonPolyTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NeonPolyDarkColorScheme,
        typography = NeonPolyTypography,
        shapes = NeonPolyShapes,
        content = content
    )
}
