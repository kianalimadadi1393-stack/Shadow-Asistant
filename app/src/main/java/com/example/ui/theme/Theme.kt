package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorContainerBlue = androidx.compose.ui.graphics.Color(0xFF10254D)
private val ColorContainerPurple = androidx.compose.ui.graphics.Color(0xFF28184D)

private val ShadowDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = TextPrimary,
    primaryContainer = ColorContainerBlue,
    onPrimaryContainer = ElectricCyan,
    secondary = NeonPurple,
    onSecondary = TextPrimary,
    secondaryContainer = ColorContainerPurple,
    onSecondaryContainer = NeonPurpleBright,
    tertiary = ElectricCyan,
    onTertiary = ShadowObsidian,
    background = ShadowObsidian,
    onBackground = TextPrimary,
    surface = ShadowGraphite,
    onSurface = TextPrimary,
    surfaceVariant = ShadowGraphiteElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ShadowObsidian,
    surfaceContainerLow = ShadowDeepNavy,
    surfaceContainer = ShadowGraphite,
    surfaceContainerHigh = ShadowGraphiteElevated,
    surfaceContainerHighest = ShadowSurfaceBorder,
    outline = ShadowSurfaceBorder,
    outlineVariant = ShadowSurfaceBorder,
    error = StatusError,
    onError = TextPrimary
)

val ShadowShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ShadowAssistantTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ShadowDarkColorScheme,
        typography = ShadowTypography,
        shapes = ShadowShapes,
        content = content
    )
}
