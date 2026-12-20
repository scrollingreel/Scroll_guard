package com.scrollguard.core.designsystem.buddy

import androidx.compose.ui.graphics.Color
import com.scrollguard.core.designsystem.theme.ScrollGuardColors

/**
 * Single deterministic resolver mapping normalized quota progress to [ScrollBuddyMood]
 * and matching pastel theme accents.
 *
 * Exact thresholds:
 * - 0% – 49% (`< 0.50f`) -> [ScrollBuddyMood.FRESH]
 * - 50% – 69% (`< 0.70f`) -> [ScrollBuddyMood.OKAY]
 * - 70% – 84% (`< 0.85f`) -> [ScrollBuddyMood.GETTING_TIRED]
 * - 85% – 99% (`< 1.00f`) -> [ScrollBuddyMood.VERY_TIRED]
 * - >= 100% (`>= 1.00f`) -> [ScrollBuddyMood.RESTING]
 */
object ScrollBuddyMoodResolver {

    const val OKAY_THRESHOLD = 0.50f
    const val GETTING_TIRED_THRESHOLD = 0.70f
    const val VERY_TIRED_THRESHOLD = 0.85f
    const val RESTING_THRESHOLD = 1.00f

    /**
     * Resolves mood from a normalized progress ratio (`consumed / limit`).
     * Handles NaN, negative, and infinite values defensively.
     */
    fun resolve(progress: Float): ScrollBuddyMood {
        if (progress.isNaN() || progress <= 0f) return ScrollBuddyMood.FRESH
        if (progress.isInfinite()) return ScrollBuddyMood.RESTING
        return when {
            progress >= RESTING_THRESHOLD -> ScrollBuddyMood.RESTING
            progress >= VERY_TIRED_THRESHOLD -> ScrollBuddyMood.VERY_TIRED
            progress >= GETTING_TIRED_THRESHOLD -> ScrollBuddyMood.GETTING_TIRED
            progress >= OKAY_THRESHOLD -> ScrollBuddyMood.OKAY
            else -> ScrollBuddyMood.FRESH
        }
    }

    /**
     * Resolves mood directly from committed integer count and effective limit.
     * Invalid or non-positive limits fall back safely to [ScrollBuddyMood.FRESH].
     */
    fun resolve(currentCount: Int, effectiveLimit: Int): ScrollBuddyMood {
        if (effectiveLimit <= 0 || currentCount <= 0) return ScrollBuddyMood.FRESH
        return resolve(currentCount.toFloat() / effectiveLimit.toFloat())
    }

    /**
     * Returns the pastel accent token matching [mood] on dark-first slate surfaces.
     */
    fun accentColor(mood: ScrollBuddyMood, colors: ScrollGuardColors): Color = when (mood) {
        ScrollBuddyMood.FRESH -> colors.successLight
        ScrollBuddyMood.OKAY -> colors.infoBlue
        ScrollBuddyMood.GETTING_TIRED -> colors.softYellow
        ScrollBuddyMood.VERY_TIRED -> colors.softCoral
        ScrollBuddyMood.RESTING -> colors.lavender
    }

    /**
     * Resolves a calm dark-surface border tint for floating overlays and badges.
     */
    fun borderColor(mood: ScrollBuddyMood, colors: ScrollGuardColors): Color = when (mood) {
        ScrollBuddyMood.FRESH -> colors.pillBorder
        ScrollBuddyMood.OKAY -> colors.infoBlue.copy(alpha = 0.55f)
        ScrollBuddyMood.GETTING_TIRED -> colors.softYellow.copy(alpha = 0.65f)
        ScrollBuddyMood.VERY_TIRED -> colors.softCoral.copy(alpha = 0.80f)
        ScrollBuddyMood.RESTING -> colors.lavender.copy(alpha = 0.80f)
    }
}
