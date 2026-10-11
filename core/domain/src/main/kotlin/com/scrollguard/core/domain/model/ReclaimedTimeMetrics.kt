package com.scrollguard.core.domain.model

/**
 * Calculates estimated digital wellbeing reclaimed time based on avoided short videos.
 *
 * Industry benchmarks estimate the average short video consumption at 35 seconds per video.
 */
data class ReclaimedTimeMetrics(
    val avoidedVideosCount: Int
) {
    val estimatedSecondsSaved: Long = (avoidedVideosCount.coerceAtLeast(0) * AVERAGE_SECONDS_PER_VIDEO).toLong()

    val hoursSaved: Long = estimatedSecondsSaved / 3600
    val minutesSaved: Long = (estimatedSecondsSaved % 3600) / 60

    val formattedTimeSaved: String = when {
        hoursSaved > 0 -> "${hoursSaved}h ${minutesSaved}m"
        else -> "${minutesSaved}m"
    }

    companion object {
        const val AVERAGE_SECONDS_PER_VIDEO = 35
    }
}
