package com.scrollguard.core.designsystem.buddy

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme

/**
 * Decorative, lightweight Compose Canvas illustration framing [ScrollBuddy] with calm
 * sparkles, soft rings, or resting crescent accents — zero heavy assets or background loops.
 */
@Composable
fun ScrollBuddyIllustration(
    mood: ScrollBuddyMood,
    modifier: Modifier = Modifier,
    size: Dp = 148.dp,
    buddySize: Dp = 76.dp,
    reducedMotion: Boolean = rememberReducedMotionEnabled()
) {
    val colors = ScrollGuardTheme.colors
    val accent = ScrollBuddyMoodResolver.accentColor(mood, colors)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f

            // Soft layered ambient halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = w * 0.48f
                ),
                radius = w * 0.48f,
                center = Offset(cx, cy)
            )

            // Frosted outer orbit ring
            drawCircle(
                color = Color.White.copy(alpha = 0.14f),
                radius = w * 0.39f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.2.dp.toPx())
            )

            // Accent floating sparkles around ScrollBuddy
            when (mood) {
                ScrollBuddyMood.FRESH, ScrollBuddyMood.OKAY -> {
                    drawSparkle(Offset(w * 0.20f, h * 0.24f), 6.dp.toPx(), accent.copy(alpha = 0.85f))
                    drawSparkle(Offset(w * 0.82f, h * 0.28f), 4.5.dp.toPx(), colors.lavender.copy(alpha = 0.85f))
                    drawCircle(accent.copy(alpha = 0.55f), 3.dp.toPx(), Offset(w * 0.80f, h * 0.72f))
                    drawCircle(Color.White.copy(alpha = 0.45f), 2.5.dp.toPx(), Offset(w * 0.18f, h * 0.70f))
                }
                ScrollBuddyMood.GETTING_TIRED, ScrollBuddyMood.VERY_TIRED -> {
                    drawCircle(accent.copy(alpha = 0.6f), 4.dp.toPx(), Offset(w * 0.78f, h * 0.24f))
                    drawCircle(accent.copy(alpha = 0.35f), 2.5.dp.toPx(), Offset(w * 0.22f, h * 0.30f))
                    drawSparkle(Offset(w * 0.76f, h * 0.76f), 4.dp.toPx(), colors.lavender.copy(alpha = 0.55f))
                }
                ScrollBuddyMood.RESTING -> {
                    // Calm floating sleep bubbles / crescent hint
                    drawCircle(colors.primaryLight.copy(alpha = 0.75f), 4.5.dp.toPx(), Offset(w * 0.77f, h * 0.22f))
                    drawCircle(colors.lavender.copy(alpha = 0.55f), 3.dp.toPx(), Offset(w * 0.84f, h * 0.15f))
                    drawCircle(Color.White.copy(alpha = 0.45f), 2.dp.toPx(), Offset(w * 0.20f, h * 0.26f))
                    drawSparkle(Offset(w * 0.24f, h * 0.76f), 5.dp.toPx(), colors.lavender.copy(alpha = 0.65f))
                }
            }
        }

        ScrollBuddy(
            mood = mood,
            size = buddySize,
            showAura = true,
            animateEntrance = true,
            reducedMotion = reducedMotion
        )
    }
}

/**
 * Glassmorphic privacy shield illustration for Privacy Center and Disclosure headers.
 */
@Composable
fun GlassShieldIllustration(
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
    accentColor: Color = ScrollGuardTheme.colors.successLight
) {
    val lavender = ScrollGuardTheme.colors.lavender
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accentColor.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.5f),
                radius = w * 0.5f
            ),
            radius = w * 0.5f
        )

        val shield = Path().apply {
            moveTo(w * 0.5f, h * 0.14f)
            lineTo(w * 0.82f, h * 0.28f)
            lineTo(w * 0.82f, h * 0.56f)
            cubicTo(w * 0.82f, h * 0.76f, w * 0.64f, h * 0.86f, w * 0.5f, h * 0.90f)
            cubicTo(w * 0.36f, h * 0.86f, w * 0.18f, h * 0.76f, w * 0.18f, h * 0.56f)
            lineTo(w * 0.18f, h * 0.28f)
            close()
        }
        drawPath(
            path = shield,
            brush = Brush.verticalGradient(
                colors = listOf(
                    lavender.copy(alpha = 0.28f),
                    accentColor.copy(alpha = 0.14f)
                )
            )
        )
        drawPath(
            path = shield,
            brush = Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.65f), accentColor.copy(alpha = 0.75f))
            ),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        val check = Path().apply {
            moveTo(w * 0.36f, h * 0.52f)
            lineTo(w * 0.46f, h * 0.63f)
            lineTo(w * 0.66f, h * 0.41f)
        }
        drawPath(
            path = check,
            color = accentColor,
            style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSparkle(
    center: Offset,
    radius: Float,
    color: Color
) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x, center.y, center.x + radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + radius)
        quadraticTo(center.x, center.y, center.x - radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - radius)
        close()
    }
    drawPath(path, color = color)
}
