package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BlockMasterColorScheme = darkColorScheme(
    primary = AccentCyan,
    onPrimary = CosmicVoid,
    primaryContainer = BoardFrameOuter,
    onPrimaryContainer = TextPrimary,
    secondary = AccentGold,
    onSecondary = CosmicVoid,
    secondaryContainer = CosmicRoyal,
    onSecondaryContainer = AccentGoldLight,
    tertiary = AccentMint,
    onTertiary = CosmicVoid,
    background = CosmicVoid,
    onBackground = TextPrimary,
    surface = CosmicIndigo,
    onSurface = TextPrimary,
    surfaceVariant = BoardCellEmpty,
    onSurfaceVariant = TextSecondary,
    error = AccentCoral,
    onError = TextPrimary,
    outline = GlassBorder
)

val BlockMasterShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun BlockMasterTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BlockMasterColorScheme,
        typography = BlockMasterTypography,
        shapes = BlockMasterShapes,
        content = content
    )
}
