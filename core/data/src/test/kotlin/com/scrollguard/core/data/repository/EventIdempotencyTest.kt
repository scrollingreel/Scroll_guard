package com.scrollguard.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.scrollguard.core.data.database.ScrollGuardDatabase
import com.scrollguard.core.data.datastore.ScrollGuardPreferencesDataSource
import com.scrollguard.core.data.engine.MidnightResetEngine
import com.scrollguard.core.data.testutil.InMemoryDataStore
import com.scrollguard.core.data.testutil.TestTimeProvider
import com.scrollguard.core.domain.model.QuotaState
import com.scrollguard.core.domain.model.RecordEventResult
import com.scrollguard.core.domain.model.ShortVideoApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Unit & integration tests validating transactional event idempotency and rapid-transition guarantees.
 *
 * Verifies:
 * - Duplicate event IDs return [RecordEventResult.Duplicate] and do NOT increment daily counters.
 * - Distinct event IDs occurring rapidly (< 1000ms apart) both register successfully, proving that
 *   detector debouncing does NOT suppress legitimate distinct reel/short transitions.
 * - Duplicate replay long after initial event (e.g., 10+ seconds) remains strictly idempotent.
 * - Canonical `usage_events` table contains exactly one row per unique event ID.
 */
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class EventIdempotencyTest {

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
    fun replayedEventIdReturnsDuplicate_andDistinctEventsUnder1000msBothCount() = runBlocking {
        val baseTime = java.time.Instant.parse("2026-10-12T10:00:00Z").toEpochMilli()
        timeProvider.setTime(baseTime)
        val today = timeProvider.currentDateKey()

        // 1. Emit E1 ("item-alpha") at T=0ms
        val res1 = repository.recordView(
            app = ShortVideoApp.INSTAGRAM,
            eventId = "item-alpha",
            timestamp = baseTime
        )
        assertTrue("Initial recording must succeed", res1 is RecordEventResult.Success)
        assertEquals(1, (res1 as RecordEventResult.Success).quotaState.currentCount)

        // Verify aggregate count is 1
        val summary1 = repository.observeDailyUsage(today).first()
        assertEquals(1, summary1.totalCount)
        assertEquals(1, summary1.instagramCount)

        // 2. Re-emit E1 ("item-alpha") at T=500ms (duplicate replay)
        timeProvider.advanceMillis(500)
        val resDuplicate500ms = repository.recordView(
            app = ShortVideoApp.INSTAGRAM,
            eventId = "item-alpha",
            timestamp = timeProvider.currentTimeMillis()
        )
        assertTrue("Duplicate replay at 500ms must return Duplicate", resDuplicate500ms is RecordEventResult.Duplicate)
        val dupState = (resDuplicate500ms as RecordEventResult.Duplicate).quotaState
        assertEquals(1, dupState.currentCount)

        // Verify count remains 1
        val summary2 = repository.observeDailyUsage(today).first()
        assertEquals(1, summary2.totalCount)
        assertEquals(1, summary2.instagramCount)

        // 3. Emit distinct E2 ("item-beta") at T=700ms (< 1000ms apart from T=0 and T=500ms)
        timeProvider.setTime(baseTime + 700)
        val res2 = repository.recordView(
            app = ShortVideoApp.INSTAGRAM,
            eventId = "item-beta",
            timestamp = timeProvider.currentTimeMillis()
        )
        assertTrue("Distinct event <1000ms apart MUST succeed (no temporal suppression)", res2 is RecordEventResult.Success)
        assertEquals(2, (res2 as RecordEventResult.Success).quotaState.currentCount)

        // Verify aggregate count is 2
        val summary3 = repository.observeDailyUsage(today).first()
        assertEquals(2, summary3.totalCount)
        assertEquals(2, summary3.instagramCount)

        // 4. Re-emit E1 ("item-alpha") at T=10,000ms (10 seconds later)
        timeProvider.setTime(baseTime + 10_000)
        val resDuplicate10s = repository.recordView(
            app = ShortVideoApp.INSTAGRAM,
            eventId = "item-alpha",
            timestamp = timeProvider.currentTimeMillis()
        )
        assertTrue("Replay of item-alpha at 10s must be Duplicate", resDuplicate10s is RecordEventResult.Duplicate)
        assertEquals(2, (resDuplicate10s as RecordEventResult.Duplicate).quotaState.currentCount)

        // 5. Re-emit E2 ("item-beta") at T=15,000ms (15 seconds later)
        timeProvider.setTime(baseTime + 15_000)
        val resDuplicateBeta = repository.recordView(
            app = ShortVideoApp.INSTAGRAM,
            eventId = "item-beta",
            timestamp = timeProvider.currentTimeMillis()
        )
        assertTrue("Replay of item-beta at 15s must be Duplicate", resDuplicateBeta is RecordEventResult.Duplicate)
        assertEquals(2, (resDuplicateBeta as RecordEventResult.Duplicate).quotaState.currentCount)

        // Final aggregate count remains 2
        val finalSummary = repository.getDailyUsage(today)
        assertEquals(2, finalSummary.totalCount)
        assertEquals(2, finalSummary.instagramCount)

        // Verify exactly 2 canonical rows exist in the database
        val events = database.usageDao().getEventsForDate(today)
        assertEquals(2, events.size)
        val eventIds = events.map { it.eventId }.toSet()
        assertEquals(setOf("item-alpha", "item-beta"), eventIds)
    }

    @Test
    fun crossAppSameEventId_isRejectedByUniqueConstraint() = runBlocking {
        val today = timeProvider.currentDateKey()
        val time = timeProvider.currentTimeMillis()

        // Event E1 registered for Instagram
        val res1 = repository.recordView(ShortVideoApp.INSTAGRAM, "shared-id-123", time)
        assertTrue(res1 is RecordEventResult.Success)

        // Event with SAME eventId attempted for YouTube
        val res2 = repository.recordView(ShortVideoApp.YOUTUBE, "shared-id-123", time + 100)
        assertTrue("Same eventId attempted on another app must be rejected as Duplicate", res2 is RecordEventResult.Duplicate)

        val summary = repository.getDailyUsage(today)
        assertEquals(1, summary.totalCount)
        assertEquals(1, summary.instagramCount)
        assertEquals(0, summary.youtubeCount)
    }
}
