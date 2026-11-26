package com.scrollguard.android.ui.analytics

import androidx.compose.runtime.Immutable
import com.scrollguard.core.domain.model.DailyUsageSummary
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.model.UsageLimit

/**
 * Supported time range filters for the historical analytics screen.
 */
enum class AnalyticsTimeRange(val days: Int, val label: String) {
    LAST_7_DAYS(7, "7 Days"),
    LAST_30_DAYS(30, "30 Days")
}

/**
 * Authoritative UI state for the Historical Analytics screen (REQ-14).
 */
@Immutable
data class AnalyticsUiState(
    val selectedRange: AnalyticsTimeRange = AnalyticsTimeRange.LAST_7_DAYS,
    val chartData: List<DailyUsageSummary> = emptyList(),
    val limits: UsageLimit = UsageLimit(),
    val selectedDay: DailyUsageSummary? = null,
    val selectedDayIndex: Int? = null,
    val isLoading: Boolean = false
) {
    /**
     * Total short videos watched across all platforms in the selected range.
     */
    val totalWatchedInRange: Int
        get() = chartData.sumOf { it.totalCount }

    /**
     * Daily average consumption in the selected range.
     */
    val dailyAverage: Float
        get() = if (chartData.isNotEmpty()) totalWatchedInRange.toFloat() / chartData.size else 0f

    /**
     * Distribution of views per platform across the selected range.
     */
    val platformBreakdown: Map<ShortVideoApp, Int>
        get() = mapOf(
            ShortVideoApp.INSTAGRAM to chartData.sumOf { it.instagramCount },
            ShortVideoApp.YOUTUBE to chartData.sumOf { it.youtubeCount },
            ShortVideoApp.FACEBOOK to chartData.sumOf { it.facebookCount }
        )

    /**
     * Total avoided short videos (blocked attempts) in the selected range.
     */
    val totalAvoidedInRange: Int
        get() = chartData.sumOf { it.blockedAttempts }

    /**
     * Peak scrolling day in the selected range.
     */
    val peakDay: DailyUsageSummary?
        get() = chartData.maxByOrNull { it.totalCount }?.takeIf { it.totalCount > 0 }

    /**
     * True if no short videos have been watched in this range.
     */
    val isEmpty: Boolean
        get() = !isLoading && totalWatchedInRange == 0
}
