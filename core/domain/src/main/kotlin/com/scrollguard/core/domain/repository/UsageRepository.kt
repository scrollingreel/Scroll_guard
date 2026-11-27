package com.scrollguard.core.domain.repository

import com.scrollguard.core.domain.model.DailyUsageSummary
import com.scrollguard.core.domain.model.LifetimeUsageSummary
import com.scrollguard.core.domain.model.RecordEventResult
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.model.StreakRecord
import com.scrollguard.core.domain.model.UsageRecord
import kotlinx.coroutines.flow.Flow

/**
 * Authoritative repository contract for recording, observing, and managing short-video usage data.
 *
 * Guarantees:
 * - Event Idempotency: Replaying the same [eventId] returns [RecordEventResult.Duplicate] without incrementing counters.
 * - Single Source of Truth: All observation methods emit reactive Flow streams derived directly from SQLite persistence.
 * - Historical Integrity: [rebuildDailyStats] aggregates canonical events using their persisted `dateKey`,
 *   preserving past day assignments regardless of subsequent device timezone shifts.
 */
interface UsageRepository {

    /**
     * Records a view event for [app] with unique [eventId] and UTC [timestamp].
     *
     * Returns [RecordEventResult.Success] if the event was recorded and counters incremented,
     * or [RecordEventResult.Duplicate] if the event was already recorded.
     */
    suspend fun recordView(app: ShortVideoApp, eventId: String, timestamp: Long): RecordEventResult

    /**
     * Observes the aggregated [DailyUsageSummary] for a given [dateKey] (formatted as "YYYY-MM-DD").
     * Emits updates reactively whenever underlying database transactions commit.
     */
    fun observeDailyUsage(dateKey: String): Flow<DailyUsageSummary>

    /**
     * Retrieves a one-shot snapshot of [DailyUsageSummary] for the given [dateKey].
     */
    suspend fun getDailyUsage(dateKey: String): DailyUsageSummary

    /**
     * Observes recent [DailyUsageSummary] records up to [limitDays] in reverse chronological order.
     */
    fun observeRecentDailyUsage(limitDays: Int): Flow<List<DailyUsageSummary>> = kotlinx.coroutines.flow.emptyFlow()

    /**
     * Retrieves recent [DailyUsageSummary] records up to [limitDays] in reverse chronological order.
     */
    suspend fun getRecentDailyUsage(limitDays: Int): List<DailyUsageSummary> = emptyList()

    /**
     * Observes the aggregated [LifetimeUsageSummary] across all retained history in SQLite.
     * Uses SQLite aggregation over all records in `daily_stats`.
     */
    fun observeLifetimeSummary(): Flow<LifetimeUsageSummary> = kotlinx.coroutines.flow.flowOf(LifetimeUsageSummary())

    /**
     * Retrieves a one-shot snapshot of [LifetimeUsageSummary].
     */
    suspend fun getLifetimeSummary(): LifetimeUsageSummary = LifetimeUsageSummary()

    /**
     * Observes all canonical [UsageRecord] events recorded for [dateKey].
     */
    fun observeEvents(dateKey: String): Flow<List<UsageRecord>>

    /**
     * Rebuilds the derived [DailyUsageSummary] row for [dateKey] from canonical [UsageRecord]s.
     *
     * Uses the persisted `dateKey` already assigned to each canonical event at the time of recording,
     * ensuring historical day buckets are never distorted by current device timezone alterations.
     */
    suspend fun rebuildDailyStats(dateKey: String)

    /**
     * Purges raw canonical [UsageRecord] entries older than [cutoffTimestamp] (UTC epoch millis),
     * while preserving summary rows in daily stats. Returns the count of deleted rows.
     */
    suspend fun purgeEventsOlderThan(cutoffTimestamp: Long): Int

    /**
     * Permanently deletes all usage events, daily stats, and streaks.
     */
    suspend fun clearAllHistory()

    /**
     * Observes the active user [StreakRecord].
     */
    fun observeStreak(): Flow<StreakRecord>

    /**
     * Retrieves the current [StreakRecord].
     */
    suspend fun getStreak(): StreakRecord

    /**
     * Updates or records the [StreakRecord].
     */
    suspend fun updateStreak(streak: StreakRecord)
}
