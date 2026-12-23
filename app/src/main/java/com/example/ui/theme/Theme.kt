package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DropletLightColorScheme = lightColorScheme(
    primary = MineralBluePrimary,
    onPrimary = MineralBlueOnPrimary,
    primaryContainer = MineralBlueContainer,
    onPrimaryContainer = MineralBlueOnContainer,
    secondary = AquaSecondary,
    onSecondary = AquaOnSecondary,
    secondaryContainer = AquaContainer,
    onSecondaryContainer = AquaOnContainer,
    tertiary = GlacierTertiary,
    onTertiary = GlacierOnTertiary,
    tertiaryContainer = GlacierContainer,
    onTertiaryContainer = GlacierOnContainer,
    background = CrystalBackground,
    onBackground = CrystalOnBackground,
    surface = CrystalSurface,
    onSurface = CrystalOnSurface,
    surfaceVariant = CrystalSurfaceVariant,
    onSurfaceVariant = CrystalOnSurfaceVariant,
    outline = CrystalOutline,
    outlineVariant = CrystalOutlineVariant,
    error = AlertError,
    onError = AlertOnError,
    errorContainer = AlertErrorContainer,
    onErrorContainer = AlertOnErrorContainer
)

private val DropletDarkColorScheme = darkColorScheme(
    primary = OceanDarkPrimary,
    onPrimary = OceanDarkOnPrimary,
    primaryContainer = OceanDarkPrimaryContainer,
    onPrimaryContainer = OceanDarkOnPrimaryContainer,
    secondary = OceanDarkSecondary,
    onSecondary = OceanDarkOnSecondary,
    secondaryContainer = OceanDarkSecondaryContainer,
    onSecondaryContainer = OceanDarkOnSecondaryContainer,
    tertiary = OceanDarkTertiary,
    onTertiary = OceanDarkOnTertiary,
    tertiaryContainer = OceanDarkTertiaryContainer,
    onTertiaryContainer = OceanDarkOnTertiaryContainer,
    background = OceanDarkBackground,
    onBackground = OceanDarkOnBackground,
    surface = OceanDarkSurface,
    onSurface = OceanDarkOnSurface,
    surfaceVariant = OceanDarkSurfaceVariant,
    onSurfaceVariant = OceanDarkOnSurfaceVariant,
    outline = OceanDarkOutline,
    outlineVariant = OceanDarkOutlineVariant,
    error = OceanDarkError,
    onError = OceanDarkOnError,
    errorContainer = OceanDarkErrorContainer,
    onErrorContainer = OceanDarkOnErrorContainer
)

val DropletShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DropletTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DropletDarkColorScheme else DropletLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = DropletTypography,
        shapes = DropletShapes,
        content = content
    )
}
