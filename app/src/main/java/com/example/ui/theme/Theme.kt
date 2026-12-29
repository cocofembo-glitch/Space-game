package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PulseDarkColorScheme = darkColorScheme(
    primary = PulseCyan,
    onPrimary = VoidBlack,
    primaryContainer = VoidSurfaceElevated,
    onPrimaryContainer = PulseCyanGlow,
    secondary = SolarAmber,
    onSecondary = VoidBlack,
    secondaryContainer = VoidSurfaceElevated,
    onSecondaryContainer = SolarGoldLight,
    tertiary = PulseMint,
    onTertiary = VoidBlack,
    background = VoidIndigo,
    onBackground = FrostWhite,
    surface = VoidSurface,
    onSurface = FrostWhite,
    surfaceVariant = VoidSurfaceElevated,
    onSurfaceVariant = SlateMist,
    outline = VoidOutline,
    outlineVariant = VoidSurfaceElevated,
    error = CoralCrimson,
    onError = FrostWhite
)

private val PulseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun PulseTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = PulseDarkColorScheme,
        typography = Typography,
        shapes = PulseShapes,
        content = content
    )
}
