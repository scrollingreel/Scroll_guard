package com.scrollguard.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.scrollguard.core.data.database.ScrollGuardDatabase
import com.scrollguard.core.data.database.entity.DailyStatEntity
import com.scrollguard.core.data.database.entity.UsageEventEntity
import com.scrollguard.core.data.datastore.ScrollGuardPreferencesDataSource
import com.scrollguard.core.data.engine.MidnightResetEngine
import com.scrollguard.core.data.testutil.InMemoryDataStore
import com.scrollguard.core.data.testutil.TestTimeProvider
import com.scrollguard.core.domain.model.RecordEventResult
import com.scrollguard.core.domain.model.ShortVideoApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Tests derived aggregate reconstruction and canonical event retention purging.
 *
 * Requirements verified:
 * 1. Reconstruction ([UsageRepositoryImpl.rebuildDailyStats]):
 *    Recalculates daily aggregates from raw `usage_events` using the persisted `dateKey`,
 *    allowing full recovery if the `daily_stats` table becomes out of sync or corrupted.
 * 2. 30-Day Retention Purge ([UsageRepositoryImpl.purgeEventsOlderThan]):
 *    Removes raw event rows older than the specified cutoff timestamp, while preserving
 *    the daily summary rows in `daily_stats` so long-term history is kept lightweight.
 */
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class DataRetentionAndRecoveryTest {

    private lateinit var database: ScrollGuardDatabase
    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var preferencesDataSource: ScrollGuardPreferencesDataSource
    private lateinit var preferencesRepository: PreferencesRepositoryImpl
    private lateinit var timeProvider: TestTimeProvider
    private lateinit var midnightResetEngine: MidnightResetEngine
    private lateinit var repository: UsageRepositoryImpl

    @Before
    fun setup() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            ScrollGuardDatabase::class.java
        ).allowMainThreadQueries().build()

        dataStore = InMemoryDataStore()
        preferencesDataSource = ScrollGuardPreferencesDataSource(dataStore)
        preferencesRepository = PreferencesRepositoryImpl(preferencesDataSource)
        timeProvider = TestTimeProvider()
        midnightResetEngine = MidnightResetEngine(
            dailyStatDao = database.dailyStatDao(),
            streakDao = database.streakDao(),
            preferencesDataSource = preferencesDataSource,
            timeProvider = timeProvider
        )

        repository = UsageRepositoryImpl(
            database = database,
            usageDao = database.usageDao(),
            dailyStatDao = database.dailyStatDao(),
            streakDao = database.streakDao(),
            preferencesRepository = preferencesRepository,
            midnightResetEngine = midnightResetEngine,
            timeProvider = timeProvider
        )
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun rebuildDailyStats_accuratelyReconstructsAggregateFromCanonicalEvents() = runBlocking {
        val targetDate = "2026-10-10"

        // Insert canonical events directly for target date:
        // 12 Instagram, 8 YouTube, 5 Facebook = 25 total
        val baseTime = 1728500000000L
        for (i in 1..12) {
            database.usageDao().insertEvent(
                UsageEventEntity(
                    eventId = "hist-ig-$i",
                    app = ShortVideoApp.INSTAGRAM,
                    timestamp = baseTime + i,
                    dateKey = targetDate
                )
            )
        }
        for (i in 1..8) {
            database.usageDao().insertEvent(
                UsageEventEntity(
                    eventId = "hist-yt-$i",
                    app = ShortVideoApp.YOUTUBE,
                    timestamp = baseTime + 100 + i,
                    dateKey = targetDate
                )
            )
        }
        for (i in 1..5) {
            database.usageDao().insertEvent(
                UsageEventEntity(
                    eventId = "hist-fb-$i",
                    app = ShortVideoApp.FACEBOOK,
                    timestamp = baseTime + 200 + i,
                    dateKey = targetDate
                )
            )
        }

        // Suppose daily_stats table has corrupted or missing data (e.g. 0 total)
        database.dailyStatDao().upsertDailyStat(
            DailyStatEntity(
                dateKey = targetDate,
                instagramCount = 0,
                youtubeCount = 0,
                facebookCount = 0,
                totalCount = 0,
                blockedAttempts = 3
            )
        )

        // Invoke rebuild
        repository.rebuildDailyStats(targetDate)

        // Verify rebuilt aggregates match canonical events exactly
        val rebuilt = repository.getDailyUsage(targetDate)
        assertEquals(25, rebuilt.totalCount)
        assertEquals(12, rebuilt.instagramCount)
        assertEquals(8, rebuilt.youtubeCount)
        assertEquals(5, rebuilt.facebookCount)
        assertEquals(3, rebuilt.blockedAttempts) // Preserves blocked attempts metadata
    }

    @Test
    fun purgeEventsOlderThan_removesOldEventsWhilePreservingDailySummaries() = runBlocking {
        val oldCutoff = 1726000000000L // e.g. 30 days ago
        val oldDateKey = "2026-09-10"
        val recentDateKey = "2026-10-12"

        // 1. Old events prior to cutoff
        database.usageDao().insertEvent(
            UsageEventEntity(
                eventId = "old-1",
                app = ShortVideoApp.INSTAGRAM,
                timestamp = oldCutoff - 1000,
                dateKey = oldDateKey
            )
        )
        database.usageDao().insertEvent(
            UsageEventEntity(
                eventId = "old-2",
                app = ShortVideoApp.YOUTUBE,
                timestamp = oldCutoff - 500,
                dateKey = oldDateKey
            )
        )
        // Associated old daily summary
        database.dailyStatDao().upsertDailyStat(
            DailyStatEntity(
                dateKey = oldDateKey,
                instagramCount = 1,
                youtubeCount = 1,
                totalCount = 2
            )
        )

        // 2. Recent events after cutoff
        database.usageDao().insertEvent(
            UsageEventEntity(
                eventId = "recent-1",
                app = ShortVideoApp.INSTAGRAM,
                timestamp = oldCutoff + 5000,
                dateKey = recentDateKey
            )
        )
        // Associated recent daily summary
        database.dailyStatDao().upsertDailyStat(
            DailyStatEntity(
                dateKey = recentDateKey,
                instagramCount = 1,
                totalCount = 1
            )
        )

        // Assert before purge
        assertEquals(3, database.usageDao().countTotalEvents())
        assertEquals(2, database.dailyStatDao().countDailyStats())

        // 3. Purge old events older than cutoff
        val purgedCount = repository.purgeEventsOlderThan(oldCutoff)
        assertEquals("Should have purged exactly 2 old event rows", 2, purgedCount)

        // 4. Verify canonical events: only recent-1 remains
        assertEquals(1, database.usageDao().countTotalEvents())
        val remainingEvents = database.usageDao().getEventsForDate(recentDateKey)
        assertEquals(1, remainingEvents.size)
        assertEquals("recent-1", remainingEvents.first().eventId)

        // 5. Verify daily_stats: BOTH summaries still exist! Old summary is NOT deleted
        assertEquals(2, database.dailyStatDao().countDailyStats())

        val oldSummary = repository.getDailyUsage(oldDateKey)
        assertEquals(2, oldSummary.totalCount)
        assertEquals(1, oldSummary.instagramCount)
        assertEquals(1, oldSummary.youtubeCount)

        val recentSummary = repository.getDailyUsage(recentDateKey)
        assertEquals(1, recentSummary.totalCount)
    }
}
