package com.scrollguard.core.designsystem.overlay

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.scrollguard.core.designsystem.buddy.ScrollBuddy
import com.scrollguard.core.designsystem.buddy.ScrollBuddyMoodResolver
import com.scrollguard.core.designsystem.buddy.rememberReducedMotionEnabled
import com.scrollguard.core.designsystem.theme.DimensionTokens
import com.scrollguard.core.designsystem.theme.PillBackground
import com.scrollguard.core.designsystem.theme.PillText
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme

/**
 * Floating Counter Pill Component featuring the live ScrollBuddy mood companion.
 *
 * Rendered within Android's TYPE_ACCESSIBILITY_OVERLAY window over supported short-video
 * views (Instagram Reels, YouTube Shorts, Facebook Reels).
 *
 * Design & Safety Constraints:
 * 1. Compact Footprint: Unobtrusive rounded capsule (max 136dp x 38dp).
 * 2. Visual Stability: Uses OpenType "tnum" tabular numbers to prevent width jitter.
 * 3. Legibility Scrim: 94% opaque dark slate background guarantees crisp contrast over video.
 * 4. Read-Only & Touch-Through: Hosted strictly under FLAG_NOT_TOUCHABLE | FLAG_NOT_FOCUSABLE.
 */
@Composable
fun FloatingCounterPill(
    state: CounterPillState,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = rememberReducedMotionEnabled()
) {
    val colors = ScrollGuardTheme.colors
    val typography = ScrollGuardTheme.typography
    val moodAccent = ScrollBuddyMoodResolver.accentColor(state.mood, colors)
    val targetBorderColor = ScrollBuddyMoodResolver.borderColor(state.mood, colors)

    val animatedBorderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else ScrollGuardTheme.motion.normalDurationMs),
        label = "pillBorderColor"
    )

    val pillShape = RoundedCornerShape(26.dp)

    Box(
        modifier = modifier
            .shadow(
                elevation = 10.dp,
                shape = pillShape,
                ambientColor = moodAccent.copy(alpha = 0.42f),
                spotColor = Color.Black.copy(alpha = 0.55f)
            )
            .widthIn(min = 104.dp, max = DimensionTokens.PillMaxWidth)
            .heightIn(min = 38.dp, max = DimensionTokens.PillMaxHeight)
            .clip(pillShape)
            // Deep frosted dark-purple/slate glass scrim preserving high contrast over any video
            .background(PillBackground)
            // Subtle directional translucent frosted glass sheen + mood accent wash
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.16f),
                        moodAccent.copy(alpha = 0.16f),
                        Color.Transparent
                    )
                )
            )
            .border(
                width = DimensionTokens.BorderThin,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.52f),
                        animatedBorderColor
                    )
                ),
                shape = pillShape
            )
            .padding(horizontal = DimensionTokens.PillHorizontalPadding, vertical = DimensionTokens.PillVerticalPadding)
            .semantics {
                // Accessibility talkback description preserving exact count phrase + mood
                text = AnnotatedString(
                    "ScrollGuard: ${state.currentCount} of ${state.dailyLimit} videos watched. ScrollBuddy: ${state.mood.moodLabel}"
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ScrollBuddy(
                mood = state.mood,
                size = 20.dp,
                showAura = false,
                reducedMotion = reducedMotion
            )

            if (reducedMotion) {
                Text(
                    text = state.formattedText,
                    style = typography.counterPill,
                    color = PillText,
                    maxLines = 1
                )
            } else {
                // Tabular numeric counter text with gentle vertical slide on increment
                AnimatedContent(
                    targetState = state.formattedText,
                    transitionSpec = {
                        (slideInVertically(tween(180)) { height -> height / 3 } + fadeIn(tween(180))) togetherWith
                            (slideOutVertically(tween(140)) { height -> -height / 3 } + fadeOut(tween(140)))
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
}
