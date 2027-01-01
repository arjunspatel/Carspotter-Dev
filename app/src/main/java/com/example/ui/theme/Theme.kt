package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CarSpotterLightColorScheme = lightColorScheme(
    primary = CobaltAccent,
    onPrimary = CardSurface,
    primaryContainer = CobaltSoft,
    onPrimaryContainer = CobaltAccent,
    secondary = InkPrimary,
    onSecondary = CardSurface,
    secondaryContainer = PorcelainSurface,
    onSecondaryContainer = InkPrimary,
    tertiary = RacingRed,
    onTertiary = CardSurface,
    tertiaryContainer = RacingRedSoft,
    onTertiaryContainer = RacingRed,
    background = PureWhite,
    onBackground = InkPrimary,
    surface = CardSurface,
    onSurface = InkPrimary,
    surfaceVariant = PorcelainSurface,
    onSurfaceVariant = InkSecondary,
    outline = HairlineBorder,
    outlineVariant = HairlineStrong
)

// Crisp standardized rounded-md (6.dp) and rounded-lg (8.dp) shapes
private val CarSpotterShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(10.dp)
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
