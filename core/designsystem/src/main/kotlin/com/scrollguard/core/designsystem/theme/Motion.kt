package com.scrollguard.core.designsystem.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Immutable

/**
 * ScrollGuard Motion and Animation Tokens.
 *
 * Defines fluid, restrained timing functions and springs for micro-interactions,
 * counter increment ticks, and blocking overlay reveal transitions.
 */
object MotionDurations {
    const val Fast: Int = 150
    const val Normal: Int = 250
    const val Slow: Int = 400
    const val Long: Int = 600
}

object MotionEasings {
    val EmphasizedDecelerate: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val StandardAccelerate: Easing = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
    val Standard: Easing = FastOutSlowInEasing
    val Decelerate: Easing = LinearOutSlowInEasing
}

@Immutable
data class ScrollGuardMotion(
    val fastDurationMs: Int = MotionDurations.Fast,
    val normalDurationMs: Int = MotionDurations.Normal,
    val slowDurationMs: Int = MotionDurations.Slow,
    val pillSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.65f,
        stiffness = Spring.StiffnessMedium
    ),
    val progressSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.8f,
        stiffness = Spring.StiffnessLow
    )
)
