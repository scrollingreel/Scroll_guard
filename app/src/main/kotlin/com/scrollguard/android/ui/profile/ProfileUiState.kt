package com.scrollguard.android.ui.profile

import com.scrollguard.core.domain.model.ReclaimedTimeMetrics
import com.scrollguard.core.domain.model.StreakRecord
import com.scrollguard.core.domain.model.WellbeingMilestone
import java.util.Locale

/**
 * Immutable UI state model for the Local Profile screen.
 */
data class ProfileUiState(
    val streak: StreakRecord = StreakRecord(),
    val totalAvoidedVideos: Int = 0,
    val totalWatchedVideos: Int = 0,
    val averageDailyWatched: Double = 0.0,
    val reclaimedTime: ReclaimedTimeMetrics = ReclaimedTimeMetrics(0),
    val milestones: List<WellbeingMilestone> = emptyList(),
    val isClearHistoryDialogOpen: Boolean = false,
    val isClearing: Boolean = false,
    val isLoading: Boolean = false
) {
    val formattedDailyAverage: String
        get() = String.format(Locale.US, "%.1f", averageDailyWatched)

    val hasAnyHistory: Boolean
        get() = totalWatchedVideos > 0 || totalAvoidedVideos > 0 || streak.currentStreakDays > 0 || streak.bestStreakDays > 0
}
