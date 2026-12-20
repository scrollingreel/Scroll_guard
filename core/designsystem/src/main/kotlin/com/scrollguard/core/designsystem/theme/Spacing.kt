package com.scrollguard.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * ScrollGuard Spacing and Dimension Tokens.
 *
 * Follows an 8-point / 4-point incremental grid system with accessibility constraints.
 */
@Immutable
data class ScrollGuardSpacing(
    val none: Dp = 0.dp,
    val extraSmall: Dp = 4.dp,
    val small: Dp = 8.dp,
    val medium: Dp = 16.dp,
    val large: Dp = 24.dp,
    val extraLarge: Dp = 32.dp,
    val huge: Dp = 48.dp
)

/**
 * Dimension constants for accessibility and overlay constraints.
 */
object DimensionTokens {
    /**
     * Android Accessibility minimum interactive touch target dimension.
     */
    val MinTouchTarget: Dp = 48.dp

    /**
     * Floating counter pill maximum dimensions to keep frosted-glass ScrollBuddy emoji + tabular
     * counter crisp and unclipped while staying unobtrusive over short-video content.
     */
    val PillMaxHeight: Dp = 42.dp
    val PillMaxWidth: Dp = 144.dp
    val PillHorizontalPadding: Dp = 13.dp
    val PillVerticalPadding: Dp = 7.dp

    /**
     * Stroke widths for cards and pills.
     */
    val BorderThin: Dp = 1.dp
    val BorderFocused: Dp = 2.dp
}
