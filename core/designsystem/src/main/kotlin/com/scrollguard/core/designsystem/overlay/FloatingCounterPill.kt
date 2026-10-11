package com.scrollguard.core.designsystem.overlay

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.scrollguard.core.designsystem.theme.DimensionTokens
import com.scrollguard.core.designsystem.theme.PillBackground
import com.scrollguard.core.designsystem.theme.PillText
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme

/**
 * Floating Counter Pill Component.
 *
 * Rendered within Android's TYPE_ACCESSIBILITY_OVERLAY window over supported short-video
 * views (Instagram Reels, YouTube Shorts, Facebook Reels).
 *
 * Design Constraints:
 * 1. Compact Footprint: Maximum 96dp width x 34dp height to avoid blocking video content.
 * 2. Visual Stability: Uses OpenType "tnum" tabular numbers to guarantee zero width jitter.
 * 3. Legibility Scrim: 94% opaque dark slate background guarantees high contrast over bright/dark video frames.
 * 4. Read-Only V1: Non-intrusive badge with no modal popup or touch hijacking.
 */
@Composable
fun FloatingCounterPill(
    state: CounterPillState,
    modifier: Modifier = Modifier
) {
    val colors = ScrollGuardTheme.colors
    val typography = ScrollGuardTheme.typography

    val targetBorderColor = when (state.urgency) {
        PillUrgency.Normal -> colors.pillBorder
        PillUrgency.Warning -> colors.pillDotWarning
        PillUrgency.Exceeded -> colors.pillDotExceeded
    }

    val animatedBorderColor by animateColorAsState(
        targetValue = targetBorderColor,
        label = "pillBorderColor"
    )

    val targetDotColor = when (state.urgency) {
        PillUrgency.Normal -> colors.pillDotActive
        PillUrgency.Warning -> colors.pillDotWarning
        PillUrgency.Exceeded -> colors.pillDotExceeded
    }

    val animatedDotColor by animateColorAsState(
        targetValue = targetDotColor,
        label = "pillDotColor"
    )

    val pillShape = RoundedCornerShape(percent = 50)

    Box(
        modifier = modifier
            .shadow(
                elevation = 6.dp,
                shape = pillShape,
                ambientColor = Color.Black.copy(alpha = 0.5f),
                spotColor = Color.Black.copy(alpha = 0.5f)
            )
            .widthIn(min = 68.dp, max = DimensionTokens.PillMaxWidth)
            .heightIn(min = 28.dp, max = DimensionTokens.PillMaxHeight)
            .clip(pillShape)
            .background(PillBackground)
            .border(width = DimensionTokens.BorderThin, color = animatedBorderColor, shape = pillShape)
            .padding(horizontal = DimensionTokens.PillHorizontalPadding, vertical = DimensionTokens.PillVerticalPadding)
            .semantics {
                // Accessibility talkback description for the badge
                text = AnnotatedString("ScrollGuard: ${state.currentCount} of ${state.dailyLimit} videos watched")
            },
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Micro status indicator dot
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(animatedDotColor)
            )

            // Tabular numeric counter text with slide animation on increment
            AnimatedContent(
                targetState = state.formattedText,
                transitionSpec = {
                    slideInVertically { height -> height / 2 } togetherWith
                            slideOutVertically { height -> -height / 2 }
                },
                label = "counterTextAnimation"
            ) { targetText ->
                Text(
                    text = targetText,
                    style = typography.counterPill,
                    color = PillText,
                    maxLines = 1
                )
            }
        }
    }
}
