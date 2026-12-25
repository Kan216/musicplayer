package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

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
    // Distinct from the coral "liked" accent so failures and destructive actions read as errors.
    error = SonoraError,
    onError = Color(0xFF2B0A0A),
    errorContainer = SonoraErrorContainer,
    onErrorContainer = SonoraError,
)

/** Settings → "Higher contrast": brighter secondary text, visible card borders, stronger outlines. */
private val SonoraHighContrastColorScheme = SonoraDarkColorScheme.copy(
    onSurfaceVariant = SonoraTextSecondaryHighContrast,
    outline = SonoraOutlineHighContrast,
    outlineVariant = SonoraOutlineSubtleHighContrast,
    background = Color(0xFF000000),
    surfaceContainerLowest = Color(0xFF05060A),
)

private val SonoraShapes = Shapes(
    extraSmall = SonoraShape.xs,
    small = SonoraShape.sm,
    medium = SonoraShape.md,
    large = SonoraShape.lg,
    extraLarge = SonoraShape.xl,
)

@Composable
fun SonoraTheme(
    highContrast: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (highContrast) SonoraHighContrastColorScheme else SonoraDarkColorScheme,
        typography = SonoraTypography,
        shapes = SonoraShapes,
        content = content,
    )
}
