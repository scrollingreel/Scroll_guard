package com.scrollguard.core.designsystem.theme

import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Composition Locals for ScrollGuard Design System.
 */
val LocalScrollGuardColors = staticCompositionLocalOf { darkScrollGuardColors() }
val LocalScrollGuardTypography = staticCompositionLocalOf { ScrollGuardTypography() }
val LocalScrollGuardShapes = staticCompositionLocalOf { ScrollGuardShapes() }
val LocalScrollGuardSpacing = staticCompositionLocalOf { ScrollGuardSpacing() }
val LocalScrollGuardMotion = staticCompositionLocalOf { ScrollGuardMotion() }

/**
 * Global accessor for ScrollGuard design system tokens.
 */
object ScrollGuardTheme {
    val colors: ScrollGuardColors
        @Composable
        @ReadOnlyComposable
        get() = LocalScrollGuardColors.current

    val typography: ScrollGuardTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalScrollGuardTypography.current

    val shapes: ScrollGuardShapes
        @Composable
        @ReadOnlyComposable
        get() = LocalScrollGuardShapes.current

    val spacing: ScrollGuardSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalScrollGuardSpacing.current

    val motion: ScrollGuardMotion
        @Composable
        @ReadOnlyComposable
        get() = LocalScrollGuardMotion.current
}

/**
 * ScrollGuard Theme Composable.
 *
 * Enforces a dark-first design architecture with carefully calibrated slate surfaces
 * and electric violet/mint accents.
 */
@Composable
fun ScrollGuardTheme(
    colors: ScrollGuardColors = darkScrollGuardColors(),
    typography: ScrollGuardTypography = ScrollGuardTypography(),
    shapes: ScrollGuardShapes = ScrollGuardShapes(),
    spacing: ScrollGuardSpacing = ScrollGuardSpacing(),
    motion: ScrollGuardMotion = ScrollGuardMotion(),
    content: @Composable () -> Unit
) {
    val material3ColorScheme = darkColorScheme(
        primary = colors.primary,
        onPrimary = Color.White,
        primaryContainer = colors.primaryDark,
        onPrimaryContainer = colors.primaryLight,
        secondary = colors.success,
        onSecondary = Color.Black,
        background = colors.background,
        onBackground = colors.textPrimary,
        surface = colors.surface,
        onSurface = colors.textPrimary,
        surfaceVariant = colors.surfaceVariant,
        onSurfaceVariant = colors.textSecondary,
        error = colors.error,
        onError = Color.White
    )

    CompositionLocalProvider(
        LocalScrollGuardColors provides colors,
        LocalScrollGuardTypography provides typography,
        LocalScrollGuardShapes provides shapes,
        LocalScrollGuardSpacing provides spacing,
        LocalScrollGuardMotion provides motion
    ) {
        MaterialTheme(
            colorScheme = material3ColorScheme,
            typography = Material3Typography,
            shapes = Material3Shapes,
            content = content
        )
    }
}

/**
 * Utility modifier: Glassmorphic Gradient Border.
 *
 * Produces a restrained 1dp gradient outline that gives cards a subtle luminous
 * edge without needing expensive runtime GPU blur shaders.
 */
fun Modifier.glassmorphicBorder(
    shape: Shape = CardShape,
    borderWidth: Dp = DimensionTokens.BorderThin,
    startColor: Color = Color(0x66334155), // Slate-700 at 40%
    endColor: Color = Color(0x1A334155)    // Slate-700 at 10%
): Modifier = this.border(
    width = borderWidth,
    brush = Brush.linearGradient(listOf(startColor, endColor)),
    shape = shape
)
