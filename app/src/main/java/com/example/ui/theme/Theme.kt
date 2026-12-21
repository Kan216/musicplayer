package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SonoraDarkColorScheme = darkColorScheme(
    primary = SonoraEmerald,
    onPrimary = Color(0xFF041C13),
    primaryContainer = SonoraEmeraldContainer,
    onPrimaryContainer = SonoraEmerald,
    secondary = SonoraAmber,
    onSecondary = Color(0xFF221704),
    secondaryContainer = SonoraAmberContainer,
    onSecondaryContainer = SonoraAmber,
    tertiary = SonoraCoral,
    onTertiary = Color(0xFF2D0612),
    tertiaryContainer = SonoraCoralContainer,
    onTertiaryContainer = SonoraCoral,
    background = SonoraBackground,
    onBackground = SonoraTextPrimary,
    surface = SonoraSurfaceLow,
    onSurface = SonoraTextPrimary,
    surfaceVariant = SonoraSurface,
    onSurfaceVariant = SonoraTextSecondary,
    surfaceContainerLowest = SonoraSurfaceLowest,
    surfaceContainerLow = SonoraSurfaceLow,
    surfaceContainer = SonoraSurface,
    surfaceContainerHigh = SonoraSurfaceHigh,
    surfaceContainerHighest = SonoraSurfaceHighest,
    outline = SonoraOutline,
    outlineVariant = SonoraOutlineSubtle,
)

private val SonoraShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SonoraTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = SonoraDarkColorScheme,
        typography = SonoraTypography,
        shapes = SonoraShapes,
        content = content,
    )
}
