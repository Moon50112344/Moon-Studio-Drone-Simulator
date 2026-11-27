package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val MoonDarkColorScheme = darkColorScheme(
    primary = MoonPrimaryBlue,
    onPrimary = MoonTextPrimary,
    primaryContainer = MoonSurface,
    onPrimaryContainer = MoonPrimaryBlueGlow,
    secondary = MoonPrimaryBlueGlow,
    onSecondary = MoonBgMain,
    secondaryContainer = MoonBgSecondary,
    onSecondaryContainer = MoonTextPrimary,
    tertiary = StatusCyan,
    background = MoonBgMain,
    onBackground = MoonTextPrimary,
    surface = MoonBgSecondary,
    onSurface = MoonTextPrimary,
    surfaceVariant = MoonSurface,
    onSurfaceVariant = MoonTextSecondary,
    outline = MoonBorder,
    error = StatusCritical,
    onError = MoonTextPrimary
)

private val MoonShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MoonStudioTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MoonDarkColorScheme,
        typography = MoonTypography,
        shapes = MoonShapes,
        content = content
    )
}
