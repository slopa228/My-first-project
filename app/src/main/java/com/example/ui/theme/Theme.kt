package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MaritimeColorScheme = darkColorScheme(
    primary = SeafoamPrimary,
    onPrimary = SeafoamOnPrimary,
    primaryContainer = SeafoamContainer,
    onPrimaryContainer = SeafoamOnContainer,
    secondary = BeaconAmber,
    onSecondary = BeaconOnAmber,
    secondaryContainer = BeaconContainer,
    onSecondaryContainer = BeaconOnContainer,
    tertiary = SonarSky,
    onTertiary = OceanDeep,
    tertiaryContainer = SonarContainer,
    onTertiaryContainer = SonarOnContainer,
    background = OceanDeep,
    onBackground = HullWhite,
    surface = OceanSurface,
    onSurface = HullWhite,
    surfaceVariant = OceanSurfaceElevated,
    onSurfaceVariant = MistMuted,
    outline = HullOutline,
    outlineVariant = OceanSurfaceBorder,
    error = SignalRed,
    onError = HullWhite,
    errorContainer = SignalRedContainer,
)

private val MaritimeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SeaSandboxTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MaritimeColorScheme,
        typography = AppTypography,
        shapes = MaritimeShapes,
        content = content,
    )
}
