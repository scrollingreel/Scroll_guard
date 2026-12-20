package com.scrollguard.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.scrollguard.core.designsystem.buddy.rememberReducedMotionEnabled
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme

/**
 * Calculates semantic color based on quota consumption percentage.
 */
@Composable
fun getProgressThresholdColor(progress: Float): Color {
    val colors = ScrollGuardTheme.colors
    return when {
        progress >= 1.0f -> colors.error
        progress >= 0.8f -> colors.warning
        else -> colors.primary
    }
}

/**
 * LinearUsageBar displays quota progress with animated color transitions.
 */
@Composable
fun LinearUsageBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    trackColor: Color = ScrollGuardTheme.colors.surfaceContainerHighest
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = ScrollGuardTheme.motion.progressSpring,
        label = "linearProgress"
    )

    val targetColor = getProgressThresholdColor(progress)
    val animatedColor by animateColorAsState(
        targetValue = targetColor,
        label = "progressColor"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(percent = 50))
            .background(trackColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animatedProgress)
                .height(height)
                .clip(RoundedCornerShape(percent = 50))
                .background(animatedColor)
        )
    }
}

/**
 * UsageProgressRing renders a circular progress dial with threshold coloring
 * and an optional center content slot.
 */
@Composable
fun UsageProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 128.dp,
    strokeWidth: Dp = 10.dp,
    trackColor: Color = ScrollGuardTheme.colors.surfaceContainerHighest,
    accentColorOverride: Color? = null,
    reducedMotion: Boolean = rememberReducedMotionEnabled(),
    content: (@Composable () -> Unit)? = null
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = if (reducedMotion) snap() else ScrollGuardTheme.motion.progressSpring,
        label = "ringProgress"
    )

    val targetColor = accentColorOverride ?: getProgressThresholdColor(progress)
    val animatedColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = if (reducedMotion) snap() else tween(ScrollGuardTheme.motion.normalDurationMs),
        label = "ringColor"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)

            // Background Track
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke
            )

            // Animated Progress Arc (starting from top at -90 degrees)
            drawArc(
                color = animatedColor,
                startAngle = -90f,
                sweepAngle = animatedProgress * 360f,
                useCenter = false,
                style = stroke
            )
        }

        content?.invoke()
    }
}
