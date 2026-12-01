package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NovaDarkColorScheme = darkColorScheme(
    primary = NovaPrimary,
    onPrimary = NovaTextPrimary,
    primaryContainer = NovaPrimaryContainer,
    onPrimaryContainer = NovaPrimaryBright,
    secondary = NovaSecondary,
    onSecondary = NovaBackground,
    secondaryContainer = NovaSecondaryContainer,
    onSecondaryContainer = NovaSecondary,
    tertiary = NovaTertiary,
    onTertiary = NovaBackground,
    background = NovaBackground,
    onBackground = NovaTextPrimary,
    surface = NovaSurface,
    onSurface = NovaTextPrimary,
    surfaceVariant = NovaSurfaceVariant,
    onSurfaceVariant = NovaTextSecondary,
    surfaceContainer = NovaSurface,
    surfaceContainerHigh = NovaSurfaceElevated,
    surfaceContainerLow = NovaBackground,
    outline = NovaBorder,
    outlineVariant = NovaBorderSubtle,
    error = NovaErrorRed,
    onError = NovaTextPrimary,
    errorContainer = NovaErrorRedBg,
    onErrorContainer = NovaErrorRed
)

val NovaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NovaBrowserTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NovaDarkColorScheme,
        typography = NovaTypography,
        shapes = NovaShapes,
        content = content
    )
}
