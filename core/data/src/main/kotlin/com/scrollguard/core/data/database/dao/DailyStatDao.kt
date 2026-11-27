package com.scrollguard.core.data.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.scrollguard.core.data.database.entity.DailyStatEntity
import com.scrollguard.core.domain.model.LifetimeUsageSummary
import kotlinx.coroutines.flow.Flow

/**
 * Data access object for the derived `daily_stats` table.
 *
 * Represents the authoritative persistence source for daily usage summaries.
 */
@Dao
interface DailyStatDao {

    /**
     * Observes the derived daily statistics for [dateKey] reactively.
     * Emits null if no stats exist for the specified date key.
     */
    @Query("SELECT * FROM daily_stats WHERE dateKey = :dateKey")
    fun observeDailyStat(dateKey: String): Flow<DailyStatEntity?>

    /**
     * Retrieves the daily statistics for [dateKey] once.
     */
    @Query("SELECT * FROM daily_stats WHERE dateKey = :dateKey")
    suspend fun getDailyStat(dateKey: String): DailyStatEntity?

    /**
     * Inserts or updates the daily statistics row for [stat.dateKey].
     */
    @Upsert
    suspend fun upsertDailyStat(stat: DailyStatEntity)

    /**
     * Observes recent daily statistics up to [limit] days in reverse chronological order.
     */
    @Query("SELECT * FROM daily_stats ORDER BY dateKey DESC LIMIT :limit")
    fun observeRecentStats(limit: Int): Flow<List<DailyStatEntity>>

    /**
     * Retrieves recent daily statistics up to [limit] days once.
     */
    @Query("SELECT * FROM daily_stats ORDER BY dateKey DESC LIMIT :limit")
    suspend fun getRecentStats(limit: Int): List<DailyStatEntity>

    /**
     * Increments the blocked attempts counter for [dateKey].
     */
    @Query("UPDATE daily_stats SET blockedAttempts = blockedAttempts + 1, lastUpdatedTimestamp = :timestamp WHERE dateKey = :dateKey")
    suspend fun incrementBlockedAttempts(dateKey: String, timestamp: Long): Int

    /**
     * Deletes the daily stat entry for a specific [dateKey].
     */
    @Query("DELETE FROM daily_stats WHERE dateKey = :dateKey")
    suspend fun deleteDailyStat(dateKey: String)

    /**
     * Deletes all records from `daily_stats`.
     */
    @Query("DELETE FROM daily_stats")
    suspend fun clearAllStats()

    /**
     * Returns the total count of daily stat records stored.
     */
    @Query("SELECT COUNT(*) FROM daily_stats")
    suspend fun countDailyStats(): Int

    /**
     * Observes lifetime usage statistics across all retained records in `daily_stats`.
     * Uses SQLite aggregation to compute sums and row count without loading individual entities into memory.
     */
    @Query("SELECT COALESCE(SUM(totalCount), 0) AS totalWatched, COALESCE(SUM(blockedAttempts), 0) AS totalAvoided, COUNT(*) AS recordedDaysCount FROM daily_stats")
    fun observeLifetimeSummary(): Flow<LifetimeUsageSummary>

    /**
     * Retrieves a one-shot snapshot of lifetime usage statistics.
     */
    @Query("SELECT COALESCE(SUM(totalCount), 0) AS totalWatched, COALESCE(SUM(blockedAttempts), 0) AS totalAvoided, COUNT(*) AS recordedDaysCount FROM daily_stats")
    suspend fun getLifetimeSummary(): LifetimeUsageSummary
}
