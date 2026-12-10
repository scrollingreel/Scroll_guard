package com.scrollguard.core.data.repository

import androidx.room.withTransaction
import com.scrollguard.core.data.database.ScrollGuardDatabase
import com.scrollguard.core.data.database.dao.DailyStatDao
import com.scrollguard.core.data.database.dao.StreakDao
import com.scrollguard.core.data.database.dao.UsageDao
import com.scrollguard.core.data.database.entity.DailyStatEntity
import com.scrollguard.core.data.database.entity.StreakEntity
import com.scrollguard.core.data.database.entity.UsageEventEntity
import com.scrollguard.core.data.engine.MidnightResetEngine
import com.scrollguard.core.domain.model.DailyUsageSummary
import com.scrollguard.core.domain.model.LifetimeUsageSummary
import com.scrollguard.core.domain.model.QuotaState
import com.scrollguard.core.domain.model.RecordEventResult
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.model.StreakRecord
import com.scrollguard.core.domain.model.UsageRecord
import com.scrollguard.core.domain.repository.PreferencesRepository
import com.scrollguard.core.domain.repository.UsageRepository
import com.scrollguard.core.domain.time.TimeProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Concrete implementation of [UsageRepository].
 *
 * Architecture Invariants & Guarantees:
 * 1. Transactional Event Idempotency: Inserts canonical events enforcing UNIQUE(eventId).
 *    If an eventId already exists (insertEvent returns -1L), daily counters are NOT incremented,
 *    and [RecordEventResult.Duplicate] is returned with current quota state.
 * 2. Single Source of Truth: All observation methods emit reactive Flow streams derived
 *    directly from SQLite Room DAO queries. No parallel in-memory mutable state is maintained.
 * 3. Atomic Updates: Canonical events and derived daily aggregates are updated together
 *    inside a Room database transaction.
 * 4. Historical Data Integrity: [rebuildDailyStats] re-aggregates events using each event's
 *    persisted `dateKey`, preventing historical day assignments from being altered by subsequent
 *    device timezone changes.
 */
@Singleton
class UsageRepositoryImpl @Inject constructor(
    private val database: ScrollGuardDatabase,
    private val usageDao: UsageDao,
    private val dailyStatDao: DailyStatDao,
    private val streakDao: StreakDao,
    private val preferencesRepository: PreferencesRepository,
    private val midnightResetEngine: MidnightResetEngine,
    private val timeProvider: TimeProvider
) : UsageRepository {

    override suspend fun recordView(
        app: ShortVideoApp,
        eventId: String,
        timestamp: Long
    ): RecordEventResult {
        val dateKey = timeProvider.currentDateKey()
        midnightResetEngine.reconcileDateBoundary(dateKey)

        return database.withTransaction {
            val eventEntity = UsageEventEntity(
                eventId = eventId,
                app = app,
                timestamp = timestamp,
                dateKey = dateKey
            )
            val insertResult = usageDao.insertEvent(eventEntity)
            val limits = preferencesRepository.getLimits()

            if (insertResult == -1L) {
                // Duplicate event! Do NOT increment counters.
                val currentStat = dailyStatDao.getDailyStat(dateKey) ?: DailyStatEntity(dateKey = dateKey)
                val quotaState = QuotaState.evaluate(
                    app = app,
                    appCount = currentStat.countFor(app),
                    appLimit = limits.limitFor(app),
                    totalCount = currentStat.totalCount,
                    limits = limits
                )
                RecordEventResult.Duplicate(quotaState)
            } else {
                // Newly inserted event! Increment aggregate atomically.
                val currentStat = dailyStatDao.getDailyStat(dateKey) ?: DailyStatEntity(dateKey = dateKey)
                val updatedStat = currentStat.withIncrement(app, timestamp)
                dailyStatDao.upsertDailyStat(updatedStat)

                val quotaState = QuotaState.evaluate(
                    app = app,
                    appCount = updatedStat.countFor(app),
                    appLimit = limits.limitFor(app),
                    totalCount = updatedStat.totalCount,
                    limits = limits
                )
                RecordEventResult.Success(quotaState)
            }
        }
    }

    override fun observeDailyUsage(dateKey: String): Flow<DailyUsageSummary> {
        return dailyStatDao.observeDailyStat(dateKey).map { entity ->
            entity?.toDailyUsageSummary() ?: DailyUsageSummary(dateKey = dateKey)
        }
    }

    override suspend fun getDailyUsage(dateKey: String): DailyUsageSummary {
        val entity = dailyStatDao.getDailyStat(dateKey)
        return entity?.toDailyUsageSummary() ?: DailyUsageSummary(dateKey = dateKey)
    }

    override fun observeRecentDailyUsage(limitDays: Int): Flow<List<DailyUsageSummary>> {
        return dailyStatDao.observeRecentStats(limitDays).map { list ->
            list.map { it.toDailyUsageSummary() }
        }
    }

    override suspend fun getRecentDailyUsage(limitDays: Int): List<DailyUsageSummary> {
        return dailyStatDao.getRecentStats(limitDays).map { it.toDailyUsageSummary() }
    }

    override fun observeLifetimeSummary(): Flow<LifetimeUsageSummary> {
        return dailyStatDao.observeLifetimeSummary()
    }

    override suspend fun getLifetimeSummary(): LifetimeUsageSummary {
        return dailyStatDao.getLifetimeSummary()
    }

    override fun observeEvents(dateKey: String): Flow<List<UsageRecord>> {
        return usageDao.observeEvents(dateKey).map { list ->
            list.map { it.toUsageRecord() }
        }
    }

    override suspend fun rebuildDailyStats(dateKey: String) {
        database.withTransaction {
            val aggregates = usageDao.aggregateCountsForDate(dateKey)
            val existingStat = dailyStatDao.getDailyStat(dateKey)

            var instagram = 0
            var youtube = 0
            var facebook = 0
            for (agg in aggregates) {
                when (agg.app) {
                    ShortVideoApp.INSTAGRAM -> instagram = agg.count
                    ShortVideoApp.YOUTUBE -> youtube = agg.count
                    ShortVideoApp.FACEBOOK -> facebook = agg.count
                }
            }
            val total = instagram + youtube + facebook

            val rebuilt = DailyStatEntity(
                dateKey = dateKey,
                instagramCount = instagram,
                youtubeCount = youtube,
                facebookCount = facebook,
                totalCount = total,
                blockedAttempts = existingStat?.blockedAttempts ?: 0,
                lastUpdatedTimestamp = timeProvider.currentTimeMillis()
            )
            dailyStatDao.upsertDailyStat(rebuilt)
        }
    }

    override suspend fun purgeEventsOlderThan(cutoffTimestamp: Long): Int {
        return usageDao.purgeOldEvents(cutoffTimestamp)
    }

    override suspend fun clearAllHistory() {
        database.withTransaction {
            usageDao.clearAllEvents()
            dailyStatDao.clearAllStats()
            streakDao.clearAllStreaks()
        }
        compactDatabaseAfterDeletion()
    }

    private suspend fun compactDatabaseAfterDeletion() {
        withContext(Dispatchers.IO) {
            val db = database.openHelper.writableDatabase
            try {
                db.query("PRAGMA wal_checkpoint(TRUNCATE)").use { cursor ->
                    cursor.moveToFirst()
                }
            } catch (_: Exception) {
                // Safe no-op on in-memory or non-WAL journal modes
            }
            try {
                db.execSQL("VACUUM")
            } catch (_: Exception) {
                // Safe fallback if active connection prevents exclusive VACUUM lock
            }
        }
    }

    override fun observeStreak(): Flow<StreakRecord> {
        return streakDao.observeStreak().map { entity ->
            entity?.toStreakRecord() ?: StreakRecord()
        }
    }

    override suspend fun getStreak(): StreakRecord {
        return streakDao.getStreak()?.toStreakRecord() ?: StreakRecord()
    }

    override suspend fun updateStreak(streak: StreakRecord) {
        streakDao.upsertStreak(streak.toStreakEntity())
    }

    private fun DailyStatEntity.toDailyUsageSummary(): DailyUsageSummary = DailyUsageSummary(
        dateKey = dateKey,
        instagramCount = instagramCount,
        youtubeCount = youtubeCount,
        facebookCount = facebookCount,
        totalCount = totalCount,
        blockedAttempts = blockedAttempts,
        lastUpdatedTimestamp = lastUpdatedTimestamp
    )

    private fun UsageEventEntity.toUsageRecord(): UsageRecord = UsageRecord(
        id = id,
        eventId = eventId,
        app = app,
        timestamp = timestamp,
        dateKey = dateKey
    )

    private fun StreakEntity.toStreakRecord(): StreakRecord = StreakRecord(
        currentStreakDays = currentStreakDays,
        bestStreakDays = bestStreakDays,
        lastActiveDateKey = lastActiveDateKey
    )

    private fun StreakRecord.toStreakEntity(): StreakEntity = StreakEntity(
        id = StreakEntity.SINGLE_ROW_ID,
        currentStreakDays = currentStreakDays,
        bestStreakDays = bestStreakDays,
        lastActiveDateKey = lastActiveDateKey
    )
}
