package com.scrollguard.core.data.engine

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.scrollguard.core.data.database.ScrollGuardDatabase
import com.scrollguard.core.data.datastore.ScrollGuardPreferencesDataSource
import com.scrollguard.core.data.repository.PreferencesRepositoryImpl
import com.scrollguard.core.data.repository.UsageRepositoryImpl
import com.scrollguard.core.data.testutil.InMemoryDataStore
import com.scrollguard.core.data.testutil.TestTimeProvider
import com.scrollguard.core.domain.model.RecordEventResult
import com.scrollguard.core.domain.model.ShortVideoApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.ZoneId

/**
 * Integration test validating non-destructive midnight reset semantics.
 *
 * Requirements verified:
 * - When midnight arrives (e.g. 23:59:50 -> 00:00:10):
 *   1. Today's bucket for the new day starts at 0.
 *   2. Yesterday's historical aggregate is NOT cleared or zeroed; it remains intact.
 *   3. If yesterday's usage remained within quota, the daily streak increments by 1.
 *   4. First event on the new day records into the new date bucket cleanly.
 */
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class MidnightResetSemanticsTest {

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
    fun midnightCrossing_preservesHistoricalDayAndStartsNewDayAtZero() = runBlocking {
        // Set timezone to UTC and clock to 2026-10-12 23:59:50 UTC (10 seconds before midnight)
        timeProvider.setZoneId(ZoneId.of("UTC"))
        timeProvider.setTime("2026-10-12T23:59:50Z")

        val day1Key = timeProvider.currentDateKey()
        assertEquals("2026-10-12", day1Key)

        // Set Instagram limit to 100
        preferencesRepository.setAppLimit(ShortVideoApp.INSTAGRAM, 100)

        // Record 50 Instagram views on Day 1 (under the 100 limit)
        for (i in 1..50) {
            val result = repository.recordView(
                app = ShortVideoApp.INSTAGRAM,
                eventId = "day1-event-$i",
                timestamp = timeProvider.currentTimeMillis()
            )
            assertTrue("Day 1 event $i must succeed", result is RecordEventResult.Success)
        }

        // Verify Day 1 count is 50
        val day1SummaryBefore = repository.getDailyUsage(day1Key)
        assertEquals(50, day1SummaryBefore.totalCount)
        assertEquals(50, day1SummaryBefore.instagramCount)

        // Advance clock by 20 seconds to 2026-10-13 00:00:10 UTC (crossing midnight into Day 2)
        timeProvider.advanceSeconds(20)
        val day2Key = timeProvider.currentDateKey()
        assertEquals("2026-10-13", day2Key)

        // Query Day 2 usage: must be 0
        val day2SummaryInitial = repository.getDailyUsage(day2Key)
        assertEquals("Day 2 usage must start at 0", 0, day2SummaryInitial.totalCount)
        assertEquals(0, day2SummaryInitial.instagramCount)

        // Crucial guarantee: Day 1 historical record was NOT zeroed or destroyed!
        val day1SummaryAfterMidnight = repository.getDailyUsage(day1Key)
        assertEquals("Day 1 historical usage must remain 50", 50, day1SummaryAfterMidnight.totalCount)
        assertEquals(50, day1SummaryAfterMidnight.instagramCount)

        // Record first event on Day 2
        val day2Result = repository.recordView(
            app = ShortVideoApp.INSTAGRAM,
            eventId = "day2-event-1",
            timestamp = timeProvider.currentTimeMillis()
        )
        assertTrue(day2Result is RecordEventResult.Success)
        assertEquals(1, (day2Result as RecordEventResult.Success).quotaState.currentCount)

        // Day 2 count is now 1
        val day2SummaryUpdated = repository.observeDailyUsage(day2Key).first()
        assertEquals(1, day2SummaryUpdated.totalCount)
        assertEquals(1, day2SummaryUpdated.instagramCount)

        // Day 1 count remains 50
        val day1SummaryFinal = repository.observeDailyUsage(day1Key).first()
        assertEquals(50, day1SummaryFinal.totalCount)

        // Streak check: Day 1 was under limit (50 < 100), so streak must be incremented to 1
        val streak = database.streakDao().getStreak()
        assertNotNull(streak)
        assertEquals(1, streak!!.currentStreakDays)
        assertEquals(1, streak.bestStreakDays)
        assertEquals("2026-10-12", streak.lastActiveDateKey)
    }

    @Test
    fun midnightCrossing_resetsStreakIfDay1LimitExceeded() = runBlocking {
        // Clock at 2026-10-12 23:59:50 UTC
        timeProvider.setZoneId(ZoneId.of("UTC"))
        timeProvider.setTime("2026-10-12T23:59:50Z")
        val day1Key = "2026-10-12"

        // Established 5-day streak
        database.streakDao().upsertStreak(
            com.scrollguard.core.data.database.entity.StreakEntity(
                currentStreakDays = 5,
                bestStreakDays = 7,
                lastActiveDateKey = "2026-10-11"
            )
        )
        preferencesDataSource.setLastReconciledDate("2026-10-12")
        preferencesRepository.setAppLimit(ShortVideoApp.INSTAGRAM, 10)

        // Record 15 views on Day 1 (exceeding limit of 10)
        for (i in 1..15) {
            repository.recordView(ShortVideoApp.INSTAGRAM, "excess-event-$i", timeProvider.currentTimeMillis())
        }

        // Cross midnight into Day 2
        timeProvider.advanceSeconds(30)
        val day2Key = timeProvider.currentDateKey()
        assertEquals("2026-10-13", day2Key)

        // Record an event on Day 2 to trigger reconciliation
        repository.recordView(ShortVideoApp.INSTAGRAM, "day2-event-1", timeProvider.currentTimeMillis())

        // Streak must be reset to 0, but best streak preserved
        val streak = database.streakDao().getStreak()
        assertNotNull(streak)
        assertEquals(0, streak!!.currentStreakDays)
        assertEquals(7, streak.bestStreakDays)
        assertEquals("2026-10-12", streak.lastActiveDateKey)

        // Day 1 count preserved at 15
        val day1Stats = repository.getDailyUsage(day1Key)
        assertEquals(15, day1Stats.totalCount)
    }
}
