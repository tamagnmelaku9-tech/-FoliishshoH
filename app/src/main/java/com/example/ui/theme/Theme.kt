package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FawleshoDarkColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = ForestVoid,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldSoft,
    secondary = EmeraldBright,
    onSecondary = ForestVoid,
    secondaryContainer = ForestCardElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = CyanInfo,
    onTertiary = ForestVoid,
    tertiaryContainer = CyanContainer,
    onTertiaryContainer = TextPrimary,
    background = ForestVoid,
    onBackground = TextPrimary,
    surface = ForestSlate,
    onSurface = TextPrimary,
    surfaceVariant = ForestCard,
    onSurfaceVariant = TextSecondary,
    outline = ForestBorder,
    outlineVariant = ForestCardElevated,
    error = CoralHeavy,
    onError = TextPrimary,
    errorContainer = CoralContainer,
    onErrorContainer = TextPrimary
)

val FawleshoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FawleshoTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = FawleshoDarkColorScheme,
        typography = FawleshoTypography,
        shapes = FawleshoShapes,
        content = content
    )
}
