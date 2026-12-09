package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkStudioColorScheme = darkColorScheme(
    primary = CyanPrimary,
    onPrimary = OnCyanPrimary,
    primaryContainer = CyanPrimaryContainer,
    onPrimaryContainer = OnCyanContainer,
    secondary = CoralSecondary,
    onSecondary = OnCoralSecondary,
    secondaryContainer = CoralSecondaryContainer,
    onSecondaryContainer = OnCoralContainer,
    tertiary = MintTertiary,
    onTertiary = OnMintTertiary,
    tertiaryContainer = MintTertiaryContainer,
    onTertiaryContainer = OnMintContainer,
    background = StudioCanvasDark,
    onBackground = StudioTextPrimary,
    surface = StudioSurfaceDark,
    onSurface = StudioTextPrimary,
    surfaceVariant = StudioSurfaceContainer,
    onSurfaceVariant = StudioTextSecondary,
    surfaceContainerLow = StudioSurfaceDark,
    surfaceContainer = StudioSurfaceContainer,
    surfaceContainerHigh = StudioSurfaceElevated,
    outline = StudioOutline,
    outlineVariant = StudioOutlineSubtle
)

private val LightStudioColorScheme = lightColorScheme(
    primary = IndigoPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = IndigoContainerLight,
    onPrimaryContainer = PixelBlueHeaderDeep,
    secondary = CoralSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEE2E2),
    onSecondaryContainer = Color(0xFF991B1B),
    tertiary = MintTertiary,
    onTertiary = OnMintTertiary,
    background = StudioCanvasLight,
    onBackground = StudioTextDark,
    surface = StudioSurfaceLight,
    onSurface = StudioTextDark,
    surfaceVariant = StudioSurfaceContainerLight,
    onSurfaceVariant = StudioTextMutedLight,
    surfaceContainerLow = StudioSurfaceLight,
    surfaceContainer = StudioSurfaceContainerLight,
    surfaceContainerHigh = StudioSurfaceElevatedLight,
    outline = StudioOutlineLight,
    outlineVariant = Color(0xFFE2E8F0)
)

val SquareShapeSmall = RoundedCornerShape(2.dp)
val SquareShapeMedium = RoundedCornerShape(4.dp)

val VectorCraftShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(2.dp),
    medium = RoundedCornerShape(4.dp),
    large = RoundedCornerShape(4.dp),
    extraLarge = RoundedCornerShape(4.dp)
)

@Composable
fun VectorCraftTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkStudioColorScheme else LightStudioColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = VectorCraftTypography,
        shapes = VectorCraftShapes,
        content = content
    )
}
