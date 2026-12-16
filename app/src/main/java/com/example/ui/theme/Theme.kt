package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val KaosLightColorScheme = lightColorScheme(
    primary = KaosElectricBlue,
    onPrimary = KaosPureWhite,
    primaryContainer = KaosFrostSurface,
    onPrimaryContainer = KaosDeepNavy,
    secondary = KaosRoyalBlue,
    onSecondary = KaosPureWhite,
    secondaryContainer = ColorTokens.SoftBlueContainer,
    onSecondaryContainer = KaosDeepNavy,
    tertiary = KaosGold,
    onTertiary = KaosDeepNavy,
    tertiaryContainer = ColorTokens.SoftGoldContainer,
    onTertiaryContainer = KaosGoldDark,
    background = KaosIceWhite,
    onBackground = KaosSlateText,
    surface = KaosPureWhite,
    onSurface = KaosSlateText,
    surfaceVariant = KaosFrostSurface,
    onSurfaceVariant = KaosMutedText,
    outline = ColorTokens.SubtleBlueOutline,
    error = KaosDanger,
    onError = KaosPureWhite
)

private object ColorTokens {
    val SoftBlueContainer = androidx.compose.ui.graphics.Color(0xFFD8E8FF)
    val SoftGoldContainer = androidx.compose.ui.graphics.Color(0xFFFFF3C4)
    val SubtleBlueOutline = androidx.compose.ui.graphics.Color(0xFFBFD6F6)
}

val KaosShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun KaosTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = KaosLightColorScheme,
        typography = Typography,
        shapes = KaosShapes,
        content = content
    )
}
