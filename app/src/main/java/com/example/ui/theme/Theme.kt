package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val GameVerseDarkColorScheme = darkColorScheme(
    primary = PrimaryPurple,
    onPrimary = Color.White,
    primaryContainer = PrimaryPurpleLight,
    onPrimaryContainer = Color.White,
    secondary = AccentCyan,
    onSecondary = TextDarkOnAccent,
    secondaryContainer = CosmicCardElevated,
    onSecondaryContainer = AccentCyan,
    tertiary = AccentGold,
    onTertiary = TextDarkOnAccent,
    tertiaryContainer = AccentPink,
    onTertiaryContainer = Color.White,
    background = CosmicBackground,
    onBackground = TextPrimaryDark,
    surface = CosmicSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = CosmicCard,
    onSurfaceVariant = TextSecondaryDark,
    outline = Color(0xFF3E3484),
    error = AccentPink,
    onError = Color.White
)

private val GameVerseLightColorScheme = lightColorScheme(
    primary = PrimaryPurple,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE6DFFF),
    onPrimaryContainer = CosmicBackground,
    secondary = Color(0xFF0891B2),
    onSecondary = Color.White,
    secondaryContainer = LightCardElevated,
    onSecondaryContainer = CosmicBackground,
    tertiary = AccentGold,
    onTertiary = CosmicBackground,
    tertiaryContainer = AccentPink,
    onTertiaryContainer = Color.White,
    background = LightBackground,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightCard,
    onSurfaceVariant = TextSecondaryLight,
    outline = Color(0xFFC4B8FF),
    error = AccentPink,
    onError = Color.White
)

val GameVerseShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun GameVerseTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) GameVerseDarkColorScheme else GameVerseLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = GameVerseTypography,
        shapes = GameVerseShapes,
        content = content
    )
}
