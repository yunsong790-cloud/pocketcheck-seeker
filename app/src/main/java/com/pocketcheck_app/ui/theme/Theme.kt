package com.pocketcheck_app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// v1.1.15 premium deep-space theme (icon blue-violet). Dynamic color is intentionally off so the
// brand look is identical on every device (judges included).
private val MidnightMintScheme = darkColorScheme(
    primary = MintPrimary,
    onPrimary = MintOnPrimary,
    primaryContainer = MintPrimaryContainer,
    onPrimaryContainer = MintPrimary,
    secondary = MintSecondary,
    onSecondary = MintBackground,
    secondaryContainer = Color(0xFF2A2160),
    onSecondaryContainer = MintSecondary,
    tertiary = MintSecondary,
    background = MintBackground,
    onBackground = MintTextPrimary,
    surface = MintSurface,
    onSurface = MintTextPrimary,
    surfaceVariant = MintSurfaceHigh,
    onSurfaceVariant = MintTextSecondary,
    surfaceContainer = MintSurface,
    surfaceContainerHigh = MintSurfaceHigh,
    surfaceContainerHighest = MintSurfaceHigh,
    outline = MintBorder,
    outlineVariant = MintBorder,
    error = MintNegative,
    onError = MintBackground,
    errorContainer = MintErrorContainer,
    onErrorContainer = MintNegative,
)

private val PocketShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun PocketcheckAppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MidnightMintScheme,
        typography = Typography,
        shapes = PocketShapes,
        content = content
    )
}
