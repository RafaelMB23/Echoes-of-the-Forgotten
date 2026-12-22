package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val EchoesColorScheme = darkColorScheme(
    primary = EchoCyan,
    onPrimary = AbyssBlack,
    primaryContainer = EchoCyanDeep,
    onPrimaryContainer = MoonIvory,
    secondary = EmberGold,
    onSecondary = AbyssBlack,
    secondaryContainer = AncientBronze,
    onSecondaryContainer = MoonIvory,
    tertiary = MossSage,
    onTertiary = MoonIvory,
    background = AbyssBlack,
    onBackground = MoonIvory,
    surface = CryptSlate,
    onSurface = MoonIvory,
    surfaceVariant = RuinStone,
    onSurfaceVariant = CrackedBone,
    outline = WeatheredStone,
    error = CrimsonVital,
    onError = AbyssBlack,
)

private val EchoesShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(16.dp),
)

@Composable
fun EchoesTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EchoesColorScheme,
        typography = EchoesTypography,
        shapes = EchoesShapes,
        content = content,
    )
}
