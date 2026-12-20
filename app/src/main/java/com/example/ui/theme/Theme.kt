package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BroadcastDarkColorScheme = darkColorScheme(
    primary = Emerald500,
    onPrimary = Slate950,
    primaryContainer = Emerald950,
    onPrimaryContainer = Emerald400,
    secondary = Amber500,
    onSecondary = Slate950,
    secondaryContainer = Amber950,
    onSecondaryContainer = Amber400,
    tertiary = Rose500,
    onTertiary = Slate50,
    tertiaryContainer = Rose950,
    onTertiaryContainer = Rose400,
    background = Slate950,
    onBackground = Slate50,
    surface = Slate900,
    onSurface = Slate50,
    surfaceVariant = Slate800,
    onSurfaceVariant = Slate400,
    surfaceContainerLowest = Slate950,
    surfaceContainerLow = Slate900,
    surfaceContainer = Slate850,
    surfaceContainerHigh = Slate800,
    surfaceContainerHighest = Slate700,
    outline = Slate700,
    outlineVariant = Slate800,
    error = Rose500,
    onError = Slate50
)

private val BroadcastShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun CombatDynastyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BroadcastDarkColorScheme,
        typography = BroadcastTypography,
        shapes = BroadcastShapes,
        content = content
    )
}
