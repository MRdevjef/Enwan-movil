package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val EnWanColorScheme = darkColorScheme(
    primary = VoltYellow,
    onPrimary = VoltCarbonBlack,
    primaryContainer = VoltYellowTint,
    onPrimaryContainer = VoltYellow,
    secondary = VoltNeonGreen,
    onSecondary = VoltCarbonBlack,
    secondaryContainer = VoltNeonGreenTint,
    onSecondaryContainer = VoltNeonGreen,
    tertiary = VoltAmber,
    onTertiary = VoltCarbonBlack,
    tertiaryContainer = VoltAmberTint,
    onTertiaryContainer = VoltAmber,
    background = VoltCarbonBlack,
    onBackground = VoltPureWhite,
    surface = VoltGraphite,
    onSurface = VoltPureWhite,
    surfaceVariant = VoltGraphiteElevated,
    onSurfaceVariant = VoltSecondaryText,
    surfaceContainer = VoltGraphite,
    surfaceContainerHigh = VoltGraphiteElevated,
    outline = VoltBorder,
    outlineVariant = VoltBorder,
    error = VoltElectricRed,
    onError = VoltPureWhite,
    errorContainer = VoltElectricRedTint,
    onErrorContainer = VoltElectricRed
)

val EnWanShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun EnWanTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = EnWanColorScheme,
        typography = EnWanTypography,
        shapes = EnWanShapes,
        content = content
    )
}
