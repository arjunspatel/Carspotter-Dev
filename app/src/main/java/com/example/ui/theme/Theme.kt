package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CarSpotterLightColorScheme = lightColorScheme(
    primary = InkPrimary,
    onPrimary = PureWhite,
    primaryContainer = MistSurface,
    onPrimaryContainer = InkPrimary,
    secondary = CobaltAccent,
    onSecondary = PureWhite,
    secondaryContainer = CobaltSoft,
    onSecondaryContainer = CobaltAccent,
    tertiary = RacingRed,
    onTertiary = PureWhite,
    tertiaryContainer = RacingRedSoft,
    onTertiaryContainer = RacingRed,
    background = PureWhite,
    onBackground = InkPrimary,
    surface = PureWhite,
    onSurface = InkPrimary,
    surfaceVariant = PorcelainSurface,
    onSurfaceVariant = InkSecondary,
    outline = HairlineBorder,
    outlineVariant = MistSurface
)

private val CarSpotterShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CarSpotterTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CarSpotterLightColorScheme,
        typography = Typography,
        shapes = CarSpotterShapes,
        content = content
    )
}
