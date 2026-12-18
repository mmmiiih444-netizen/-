package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val StadiumDarkColorScheme = darkColorScheme(
    primary = PitchEmerald,
    onPrimary = OnPitchEmerald,
    primaryContainer = PitchNavyElevated,
    onPrimaryContainer = PitchEmerald,
    secondary = ChampionshipGold,
    onSecondary = PitchNavyDeep,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = ChampionshipGold,
    tertiary = LiveCrimson,
    onTertiary = IceWhite,
    tertiaryContainer = LiveCrimsonContainer,
    onTertiaryContainer = LiveCrimson,
    background = PitchNavyDeep,
    onBackground = IceWhite,
    surface = PitchNavySurface,
    onSurface = IceWhite,
    surfaceVariant = PitchNavyCard,
    onSurfaceVariant = SlateMuted,
    surfaceContainerHighest = PitchNavyElevated,
    outline = DividerNavy,
    outlineVariant = PitchNavyElevated,
    error = LiveCrimson,
    onError = IceWhite
)

private val StadiumLightColorScheme = lightColorScheme(
    primary = LightEmerald,
    onPrimary = Color.White,
    primaryContainer = LightEmeraldContainer,
    onPrimaryContainer = LightEmerald,
    secondary = LightGold,
    onSecondary = Color.White,
    secondaryContainer = LightGoldContainer,
    onSecondaryContainer = LightGold,
    tertiary = LightCrimson,
    onTertiary = Color.White,
    tertiaryContainer = LightCrimsonContainer,
    onTertiaryContainer = LightCrimson,
    background = LightBackground,
    onBackground = InkDark,
    surface = LightSurface,
    onSurface = InkDark,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = SlateDarkMuted,
    surfaceContainerHighest = LightElevated,
    outline = LightOutline,
    outlineVariant = LightSurfaceVariant,
    error = LightCrimson,
    onError = Color.White
)

private val YallaKoraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun YallaKoraTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) StadiumDarkColorScheme else StadiumLightColorScheme,
        typography = YallaKoraTypography,
        shapes = YallaKoraShapes,
        content = content
    )
}
