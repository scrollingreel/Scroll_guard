package com.scrollguard.core.domain.model

/**
 * Immutable aggregated daily usage summary across all supported short-video platforms.
 */
data class DailyUsageSummary(
    val dateKey: String,
    val instagramCount: Int = 0,
    val youtubeCount: Int = 0,
    val facebookCount: Int = 0,
    val totalCount: Int = 0,
    val blockedAttempts: Int = 0,
    val lastUpdatedTimestamp: Long = 0L
) {
    /**
     * Retrieves the count for the provided [app].
     */
    fun countFor(app: ShortVideoApp): Int = when (app) {
        ShortVideoApp.INSTAGRAM -> instagramCount
        ShortVideoApp.YOUTUBE -> youtubeCount
        ShortVideoApp.FACEBOOK -> facebookCount
    }
}
