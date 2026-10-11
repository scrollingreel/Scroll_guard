package com.scrollguard.core.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.scrollguard.core.data.database.entity.UsageEventEntity
import com.scrollguard.core.data.database.model.AppCountAggregate
import kotlinx.coroutines.flow.Flow

/**
 * Data access object for the canonical `usage_events` table.
 *
 * Guarantees transactional event idempotency via SQLite UNIQUE index on `eventId`.
 */
@Dao
interface UsageDao {

    /**
     * Inserts a canonical usage event.
     *
     * Due to the UNIQUE index on `eventId`:
     * - Returns the new row ID (> 0) on successful insertion.
     * - Returns -1L if an event with the same `eventId` already exists.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEvent(event: UsageEventEntity): Long

    /**
     * Checks whether an event with [eventId] has already been recorded.
     */
    @Query("SELECT EXISTS(SELECT 1 FROM usage_events WHERE eventId = :eventId)")
    suspend fun hasEvent(eventId: String): Boolean

    /**
     * Observes all canonical events recorded for [dateKey] in reverse chronological order.
     */
    @Query("SELECT * FROM usage_events WHERE dateKey = :dateKey ORDER BY timestamp DESC")
    fun observeEvents(dateKey: String): Flow<List<UsageEventEntity>>

    /**
     * Queries all canonical events recorded for [dateKey].
     */
    @Query("SELECT * FROM usage_events WHERE dateKey = :dateKey ORDER BY timestamp DESC")
    suspend fun getEventsForDate(dateKey: String): List<UsageEventEntity>

    /**
     * Aggregates view counts grouped by [app] for a specific persisted [dateKey].
     *
     * Used to recompute derived [DailyStatEntity] rows from canonical events.
     */
    @Query("SELECT app, COUNT(*) as count FROM usage_events WHERE dateKey = :dateKey GROUP BY app")
    suspend fun aggregateCountsForDate(dateKey: String): List<AppCountAggregate>

    /**
     * Purges raw canonical records older than [cutoffTimestamp] (in UTC epoch millis).
     *
     * Retention Policy:
     * Deletes raw events past the retention window (default 30 days) to keep database size minimal (< 5 MB),
     * while preserving summary rows in `daily_stats`.
     */
    @Query("DELETE FROM usage_events WHERE timestamp < :cutoffTimestamp")
    suspend fun purgeOldEvents(cutoffTimestamp: Long): Int

    /**
     * Deletes all records from `usage_events`.
     */
    @Query("DELETE FROM usage_events")
    suspend fun clearAllEvents()

    /**
     * Returns the total count of canonical events currently stored.
     */
    @Query("SELECT COUNT(*) FROM usage_events")
    suspend fun countTotalEvents(): Int
}
