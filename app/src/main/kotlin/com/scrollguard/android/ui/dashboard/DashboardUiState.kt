package com.scrollguard.android.ui.dashboard

import androidx.compose.runtime.Immutable
import com.scrollguard.core.designsystem.buddy.ScrollBuddyMood
import com.scrollguard.core.designsystem.buddy.ScrollBuddyMoodResolver
import com.scrollguard.core.domain.model.AccessibilityServiceState
import com.scrollguard.core.domain.model.DailyUsageSummary
import com.scrollguard.core.domain.model.DetectorHealth
import com.scrollguard.core.domain.model.ReclaimedTimeMetrics
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.model.StreakRecord
import com.scrollguard.core.domain.model.UsageLimit

/**
 * State model for the quick limit adjustment dialog.
 */
@Immutable
data class QuickLimitDialogState(
    val app: ShortVideoApp,
    val currentLimit: Int,
    val isGlobal: Boolean = false
)

/**
 * Authoritative UI state for the Today's Dashboard screen (REQ-13).
 */
@Immutable
data class DashboardUiState(
    val todaySummary: DailyUsageSummary = DailyUsageSummary(dateKey = ""),
    val limits: UsageLimit = UsageLimit(),
    val streak: StreakRecord = StreakRecord(),
    val serviceState: AccessibilityServiceState = AccessibilityServiceState.DisabledInSettings,
    val isDevModeEnabled: Boolean = false,
    val detectorHealthMap: Map<ShortVideoApp, DetectorHealth> = emptyMap(),
    val quickLimitDialogState: QuickLimitDialogState? = null,
    val isLoading: Boolean = false
) {
    /**
     * Total short videos watched across all platforms today.
     */
    val totalWatched: Int
        get() = todaySummary.totalCount

    /**
     * Estimated time saved based on blocked video attempts (~35s per video).
     */
    val reclaimedTime: ReclaimedTimeMetrics
        get() = ReclaimedTimeMetrics(todaySummary.blockedAttempts)

    /**
     * Effective target limit for the hero circular progress ring.
     * Uses global limit if enabled, otherwise the sum of per-app limits.
     */
    val effectiveTargetLimit: Int
        get() = if (limits.globalLimitEnabled) {
            limits.globalLimitCount
        } else {
            limits.instagramLimit + limits.youtubeLimit + limits.facebookLimit
        }

    /**
     * Hero progress ratio normalized to [0.0f, 1.0f].
     */
    val overallProgress: Float
        get() = if (effectiveTargetLimit > 0) {
            (totalWatched.toFloat() / effectiveTargetLimit).coerceIn(0f, 1f)
        } else {
            0f
        }

    /**
     * Remaining short-video allowance for today.
     */
    val remainingAllowance: Int
        get() = (effectiveTargetLimit - totalWatched).coerceAtLeast(0)

    /**
     * True if either the global cap or any individual platform limit has been reached or exceeded.
     */
    val isAnyLimitExceeded: Boolean
        get() = (limits.globalLimitEnabled && totalWatched >= limits.globalLimitCount) ||
                todaySummary.instagramCount >= limits.instagramLimit ||
                todaySummary.youtubeCount >= limits.youtubeLimit ||
                todaySummary.facebookCount >= limits.facebookLimit

    /**
     * Deterministic ScrollBuddy mood synchronized with the Dashboard's effective target limit
     * and hero circular progress ring.
     */
    val buddyMood: ScrollBuddyMood
        get() = ScrollBuddyMoodResolver.resolve(totalWatched, effectiveTargetLimit)
}
