package com.scrollguard.core.designsystem.overlay

import androidx.compose.runtime.Immutable
import com.scrollguard.core.designsystem.buddy.ScrollBuddyMood
import com.scrollguard.core.designsystem.buddy.ScrollBuddyMoodResolver

/**
 * Urgency states for the floating counter pill.
 */
enum class PillUrgency {
    Normal,   // Below 80% quota
    Warning,  // At or above 80% quota
    Exceeded  // At or above 100% quota
}

/**
 * Immutable state model for the floating counter pill overlay.
 *
 * NOTE: This is purely a UI presentation state model. It does not perform detection
 * or interact with the AccessibilityService directly.
 */
@Immutable
data class CounterPillState(
    val currentCount: Int,
    val dailyLimit: Int,
    val appName: String = "",
    val urgency: PillUrgency = calculateUrgency(currentCount, dailyLimit),
    val mood: ScrollBuddyMood = ScrollBuddyMoodResolver.resolve(currentCount, dailyLimit)
) {
    val formattedText: String
        get() = "$currentCount / $dailyLimit"

    val progressRatio: Float
        get() = if (dailyLimit > 0) (currentCount.toFloat() / dailyLimit).coerceAtLeast(0f) else 0f

    val isLimitExceeded: Boolean
        get() = currentCount >= dailyLimit

    companion object {
        fun calculateUrgency(current: Int, limit: Int): PillUrgency {
            if (limit <= 0) return PillUrgency.Normal
            val ratio = current.toFloat() / limit
            return when {
                ratio >= 1.0f -> PillUrgency.Exceeded
                ratio >= 0.8f -> PillUrgency.Warning
                else -> PillUrgency.Normal
            }
        }
    }
}
