package com.scrollguard.core.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.scrollguard.core.data.database.dao.DailyStatDao
import com.scrollguard.core.data.database.dao.StreakDao
import com.scrollguard.core.data.database.dao.UsageDao
import com.scrollguard.core.data.database.entity.DailyStatEntity
import com.scrollguard.core.data.database.entity.StreakEntity
import com.scrollguard.core.data.database.entity.UsageEventEntity

/**
 * Authoritative local SQLite database for ScrollGuard.
 *
 * Schema Architecture:
 * - [UsageEventEntity] (`usage_events`): Canonical log of confirmed short-video views,
 *   enforcing UNIQUE(eventId) for transactional idempotency.
 * - [DailyStatEntity] (`daily_stats`): Derived daily aggregates keyed by local calendar dateKey.
 * - [StreakEntity] (`streaks`): Single-row streak tracker (id = 1).
 *
 * Privacy Guarantees:
 * Zero video titles, URLs, creator identities, captions, comments, or accessibility text are stored.
 */
@Database(
    entities = [
        UsageEventEntity::class,
        DailyStatEntity::class,
        StreakEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class ScrollGuardDatabase : RoomDatabase() {

    abstract fun usageDao(): UsageDao
    abstract fun dailyStatDao(): DailyStatDao
    abstract fun streakDao(): StreakDao

    companion object {
        const val DATABASE_NAME = "scrollguard.db"
    }
}
