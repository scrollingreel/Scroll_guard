package com.scrollguard.core.data.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.scrollguard.core.domain.model.ShortVideoApp

/**
 * Room entity representing derived daily aggregate statistics for a given calendar day.
 *
 * Requirements & Invariants:
 * - [dateKey]: Local calendar date identifier (e.g. "YYYY-MM-DD") serving as primary key.
 * - [instagramCount], [youtubeCount], [facebookCount]: Aggregated view counts per platform.
 * - [totalCount]: Sum of all short-video views across platforms for the day.
 * - [blockedAttempts]: Count of attempts blocked after exceeding daily limits.
 * - [lastUpdatedTimestamp]: UTC epoch timestamp of the most recent update.
 *
 * Data Architecture:
 * Treated as derived aggregate data while canonical events exist in `usage_events`.
 * Can be reconstructed via `aggregateCountsForDate` if ever out of sync.
 */
@Entity(tableName = "daily_stats")
data class DailyStatEntity(
    @PrimaryKey
    @ColumnInfo(name = "dateKey")
    val dateKey: String,

    @ColumnInfo(name = "instagramCount")
    val instagramCount: Int = 0,

    @ColumnInfo(name = "youtubeCount")
    val youtubeCount: Int = 0,

    @ColumnInfo(name = "facebookCount")
    val facebookCount: Int = 0,

    @ColumnInfo(name = "totalCount")
    val totalCount: Int = 0,

    @ColumnInfo(name = "blockedAttempts")
    val blockedAttempts: Int = 0,

    @ColumnInfo(name = "lastUpdatedTimestamp")
    val lastUpdatedTimestamp: Long = 0L
) {
    /**
     * Retrieves the count for the specified [app].
     */
    fun countFor(app: ShortVideoApp): Int = when (app) {
        ShortVideoApp.INSTAGRAM -> instagramCount
        ShortVideoApp.YOUTUBE -> youtubeCount
        ShortVideoApp.FACEBOOK -> facebookCount
    }

    /**
     * Produces a copy with the counter for [app] and [totalCount] incremented by 1.
     */
    fun withIncrement(app: ShortVideoApp, timestamp: Long): DailyStatEntity = when (app) {
        ShortVideoApp.INSTAGRAM -> copy(
            instagramCount = instagramCount + 1,
            totalCount = totalCount + 1,
            lastUpdatedTimestamp = timestamp
        )
        ShortVideoApp.YOUTUBE -> copy(
            youtubeCount = youtubeCount + 1,
            totalCount = totalCount + 1,
            lastUpdatedTimestamp = timestamp
        )
        ShortVideoApp.FACEBOOK -> copy(
            facebookCount = facebookCount + 1,
            totalCount = totalCount + 1,
            lastUpdatedTimestamp = timestamp
        )
    }
}
