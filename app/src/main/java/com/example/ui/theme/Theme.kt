package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = TurboAzure,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF152946),
    onPrimaryContainer = Color(0xFFD2E5FF),
    secondary = TurboPink,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF3E1423),
    onSecondaryContainer = Color(0xFFFFD9E1),
    tertiary = TurboViolet,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF2D1B38),
    onTertiaryContainer = Color(0xFFF3DBFF),
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceVariant,
    surfaceContainerHigh = DarkSurfaceElevated,
    outline = DarkOutline,
    outlineVariant = DarkOutlineSubtle,
    error = TurboPink,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = TurboBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEEFF),
    onPrimaryContainer = Color(0xFF002749),
    secondary = TurboPink,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE2EA),
    onSecondaryContainer = Color(0xFF4D0016),
    tertiary = TurboViolet,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF3DDFB),
    onTertiaryContainer = Color(0xFF340C42),
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurfaceVariant,
    surfaceContainer = Color(0xFFEBEEF5),
    surfaceContainerHigh = Color(0xFFE2E6F0),
    outline = LightOutline,
    outlineVariant = Color(0xFFECEFF6),
    error = TurboPink,
    onError = Color.White
)

val TurborepoShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun TurborepoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = TurborepoTypography,
        shapes = TurborepoShapes,
        content = content
    )
}
