package com.scrollguard.core.designsystem.buddy

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scrollguard.core.designsystem.component.EmptyStateView
import com.scrollguard.core.designsystem.theme.DimensionTokens
import com.scrollguard.core.designsystem.theme.PillShape
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.designsystem.theme.glassmorphicBorder
import java.util.Calendar

/**
 * Reusable ScrollBuddy animated emoji companion mascot.
 *
 * Uses lightweight native Compose transitions (fade + scale) only when [mood] changes —
 * zero continuous loops, zero heavy media assets, and automatic reduced-motion compliance.
 */
@Composable
fun ScrollBuddy(
    mood: ScrollBuddyMood,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    showAura: Boolean = true,
    animateEntrance: Boolean = false,
    reducedMotion: Boolean = rememberReducedMotionEnabled()
) {
    val colors = ScrollGuardTheme.colors
    val accent = ScrollBuddyMoodResolver.accentColor(mood, colors)
    val fontSize = (size.value * if (showAura) 0.56f else 0.88f).sp

    var entered by remember { mutableStateOf(!animateEntrance || reducedMotion) }
    LaunchedEffect(animateEntrance, reducedMotion) {
        if (!entered) {
            entered = true
        }
    }

    val containerModifier = if (showAura) {
        modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.24f),
                        colors.surfaceVariant.copy(alpha = 0.65f)
                    )
                )
            )
            .border(
                width = DimensionTokens.BorderThin,
                color = accent.copy(alpha = 0.45f),
                shape = CircleShape
            )
    } else {
        modifier.size(size)
    }

    val transitionDuration = if (reducedMotion) 0 else ScrollGuardTheme.motion.normalDurationMs

    AnimatedVisibility(
        visible = entered,
        enter = if (reducedMotion) fadeIn(tween(0)) else fadeIn(tween(transitionDuration)) + scaleIn(
            initialScale = 0.9f,
            animationSpec = tween(transitionDuration)
        )
    ) {
        Box(
            modifier = containerModifier.semantics {
                contentDescription = "ScrollBuddy mood: ${mood.moodLabel}. ${mood.message}"
            },
            contentAlignment = Alignment.Center
        ) {
            if (reducedMotion) {
                Text(
                    text = mood.emoji,
                    fontSize = fontSize,
                    lineHeight = fontSize,
                    textAlign = TextAlign.Center
                )
            } else {
                AnimatedContent(
                    targetState = mood,
                    transitionSpec = {
                        (fadeIn(tween(transitionDuration)) + scaleIn(
                            initialScale = 0.84f,
                            animationSpec = tween(transitionDuration)
                        )) togetherWith (fadeOut(tween(transitionDuration / 2)) + scaleOut(
                            targetScale = 0.92f,
                            animationSpec = tween(transitionDuration / 2)
                        ))
                    },
                    label = "scrollBuddyMoodTransition"
                ) { targetMood ->
                    Text(
                        text = targetMood.emoji,
                        fontSize = fontSize,
                        lineHeight = fontSize,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

/**
 * Compact pastel message pill pairing with [ScrollBuddy].
 */
@Composable
fun MoodMessage(
    mood: ScrollBuddyMood,
    modifier: Modifier = Modifier,
    textOverride: String? = null
) {
    val colors = ScrollGuardTheme.colors
    val accent = ScrollBuddyMoodResolver.accentColor(mood, colors)
    val displayMessage = textOverride ?: mood.message

    Box(
        modifier = modifier
            .clip(PillShape)
            .background(accent.copy(alpha = 0.16f))
            .glassmorphicBorder(
                shape = PillShape,
                startColor = accent.copy(alpha = 0.55f),
                endColor = accent.copy(alpha = 0.22f)
            )
            .padding(horizontal = 12.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = displayMessage,
            color = accent,
            style = ScrollGuardTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Friendly time-of-day header greeting paired with the live [ScrollBuddy] expression.
 */
@Composable
fun WellbeingGreeting(
    mood: ScrollBuddyMood,
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String = "Your scrolling buddy is checking in",
    trailingBadge: (@Composable () -> Unit)? = null
) {
    val colors = ScrollGuardTheme.colors
    val typography = ScrollGuardTheme.typography
    val resolvedTitle = title ?: remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning!"
            in 12..16 -> "Good afternoon!"
            else -> "Good evening!"
        }
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = resolvedTitle,
                style = typography.titleLarge,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = typography.bodyMedium,
                color = colors.textSecondary
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (trailingBadge != null) {
                trailingBadge()
            }
            ScrollBuddy(
                mood = mood,
                size = 42.dp,
                showAura = true,
                animateEntrance = true
            )
        }
    }
}

/**
 * Soft rounded empty state reusing [EmptyStateView] with a friendly [ScrollBuddy] illustration.
 */
@Composable
fun CuteEmptyState(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    mood: ScrollBuddyMood = ScrollBuddyMood.FRESH,
    actionText: String? = null,
    onActionClicked: (() -> Unit)? = null
) {
    val colors = ScrollGuardTheme.colors
    val shapes = ScrollGuardTheme.shapes
    val accent = ScrollBuddyMoodResolver.accentColor(mood, colors)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shapes.largeCard)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.12f),
                        colors.surface
                    )
                )
            )
            .glassmorphicBorder(
                shape = shapes.largeCard,
                startColor = accent.copy(alpha = 0.35f),
                endColor = Color.White.copy(alpha = 0.10f)
            )
            .padding(vertical = 14.dp)
    ) {
        EmptyStateView(
            title = title,
            description = description,
            actionText = actionText,
            onActionClicked = onActionClicked,
            icon = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ScrollBuddyIllustration(
                        mood = mood,
                        size = 96.dp,
                        buddySize = 54.dp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    MoodMessage(mood = mood)
                }
            }
        )
    }
}

/**
 * Subtle reusable ambient radial glow placed behind hero cards (pure gradient, zero bitmaps).
 */
@Composable
fun SoftAmbientGlow(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 260.dp,
    alpha: Float = 0.14f
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        color.copy(alpha = alpha),
                        Color.Transparent
                    )
                )
            )
    )
}
