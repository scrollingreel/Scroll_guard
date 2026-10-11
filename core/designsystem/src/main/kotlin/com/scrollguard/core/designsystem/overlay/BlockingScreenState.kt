package com.scrollguard.core.designsystem.overlay

import androidx.compose.runtime.Immutable

/**
 * Immutable state model for the daily-limit blocking screen.
 *
 * NOTE: This is purely a UI presentation model. Navigation and service actions
 * are invoked via lambda callbacks to maintain strict modularity.
 */
@Immutable
data class BlockingScreenState(
    val appName: String,
    val dailyLimit: Int,
    val consumedCount: Int,
    val avoidedCountToday: Int,
    val reclaimedTimeFormatted: String,
    val resetTimeNotice: String = "Resets at midnight (00:00 local time)",
    val isGlobalLimit: Boolean = false
) {
    val headline: String
        get() = if (isGlobalLimit) "Daily Short Video Limit Reached" else "Daily $appName Limit Reached"

    val subheadline: String
        get() = if (isGlobalLimit) {
            "You've watched $consumedCount short videos across all apps today. Take a mindful pause."
        } else {
            "You've watched $consumedCount $appName videos today. Your daily limit is complete."
        }
}
