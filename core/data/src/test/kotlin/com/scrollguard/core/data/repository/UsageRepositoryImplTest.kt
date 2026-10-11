package com.scrollguard.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.scrollguard.core.data.database.ScrollGuardDatabase
import com.scrollguard.core.data.database.entity.DailyStatEntity
import com.scrollguard.core.data.datastore.ScrollGuardPreferencesDataSource
import com.scrollguard.core.data.engine.MidnightResetEngine
import com.scrollguard.core.data.testutil.InMemoryDataStore
import com.scrollguard.core.domain.model.QuotaState
import com.scrollguard.core.domain.model.RecordEventResult
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.model.StreakRecord
import com.scrollguard.core.domain.time.TimeProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Repository integration tests validating:
 * - Successful event recording
 * - Duplicate event replay protection (idempotency)
 * - Rapid distinct event recording
 * - Atomic event and derived aggregate updates
 * - Quota calculation and blocking after writes
 * - Reactive Room Flow updates as the Single Source of Truth
 * - Local date assignment
 * - Non-destructive midnight crossing
 * - Persisted state reconstruction after repository recreation and rebuild
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class UsageRepositoryImplTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private lateinit var database: ScrollGuardDatabase
    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var preferencesDataSource: ScrollGuardPreferencesDataSource
    private lateinit var preferencesRepository: PreferencesRepositoryImpl
    private lateinit var fakeTimeProvider: FakeTimeProvider
    private lateinit var midnightResetEngine: MidnightResetEngine
    private lateinit var repository: UsageRepositoryImpl

    class FakeTimeProvider(
        var currentTime: Long = Instant.parse("2026-10-12T00:00:00Z").toEpochMilli(),
        var zoneId: ZoneId = ZoneId.of("UTC")
    ) : TimeProvider {
        override fun currentTimeMillis(): Long = currentTime
        override fun currentZoneId(): ZoneId = zoneId
        override fun currentDateKey(): String = dateKeyFor(currentTime, zoneId)
        override fun dateKeyFor(epochMillis: Long, zoneId: ZoneId): String {
            return Instant.ofEpochMilli(epochMillis)
                .atZone(zoneId)
                .toLocalDate()
                .toString()
        }
        override fun millisUntilNextMidnight(): Long {
            val zdt = Instant.ofEpochMilli(currentTime).atZone(zoneId)
            val nextMidnight = zdt.toLocalDate().plusDays(1).atStartOfDay(zoneId)
            return ChronoUnit.MILLIS.between(zdt, nextMidnight)
        }
    }

    @Before
    fun setup() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            ScrollGuardDatabase::class.java
        ).allowMainThreadQueries().build()

        dataStore = InMemoryDataStore()
        preferencesDataSource = ScrollGuardPreferencesDataSource(dataStore)
        preferencesRepository = PreferencesRepositoryImpl(preferencesDataSource)
        fakeTimeProvider = FakeTimeProvider()
        midnightResetEngine = MidnightResetEngine(
            dailyStatDao = database.dailyStatDao(),
            streakDao = database.streakDao(),
            preferencesDataSource = preferencesDataSource,
            timeProvider = fakeTimeProvider
        )

        repository = UsageRepositoryImpl(
            database = database,
            usageDao = database.usageDao(),
            dailyStatDao = database.dailyStatDao(),
            streakDao = database.streakDao(),
            preferencesRepository = preferencesRepository,
            midnightResetEngine = midnightResetEngine,
            timeProvider = fakeTimeProvider
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun successfulEventRecording_incrementsDailyStatAndEventTable() = runTest(testDispatcher) {
        val result = repository.recordView(
            app = ShortVideoApp.INSTAGRAM,
            eventId = "evt-1",
            timestamp = 1000L
        )

        assertTrue(result is RecordEventResult.Success)
        assertEquals(1, result.quotaState.currentCount)
        assertEquals(ShortVideoApp.INSTAGRAM, result.quotaState.app)
        assertFalse(result.quotaState.isBlocked)

        val summary = repository.getDailyUsage("2026-10-12")
        assertEquals(1, summary.instagramCount)
        assertEquals(0, summary.youtubeCount)
        assertEquals(0, summary.facebookCount)
        assertEquals(1, summary.totalCount)

        val events = repository.observeEvents("2026-10-12").first()
        assertEquals(1, events.size)
        assertEquals("evt-1", events[0].eventId)
        assertEquals(ShortVideoApp.INSTAGRAM, events[0].app)
        assertEquals(1000L, events[0].timestamp)
        assertEquals("2026-10-12", events[0].dateKey)
    }

    @Test
    fun duplicateEventReplay_returnsDuplicateAndDoesNotIncrementCounters() = runTest(testDispatcher) {
        val firstResult = repository.recordView(
            app = ShortVideoApp.YOUTUBE,
            eventId = "evt-dup-1",
            timestamp = 2000L
        )
        assertTrue(firstResult is RecordEventResult.Success)
        assertEquals(1, firstResult.quotaState.currentCount)

        // Replay with identical eventId
        val replayResult = repository.recordView(
            app = ShortVideoApp.YOUTUBE,
            eventId = "evt-dup-1",
            timestamp = 2050L
        )
        assertTrue(replayResult is RecordEventResult.Duplicate)
        assertEquals(1, replayResult.quotaState.currentCount)

        // Verify daily stat total remains strictly 1
        val summary = repository.getDailyUsage("2026-10-12")
        assertEquals(1, summary.youtubeCount)
        assertEquals(1, summary.totalCount)

        // Verify only 1 canonical event is stored
        val events = repository.observeEvents("2026-10-12").first()
        assertEquals(1, events.size)
    }

    @Test
    fun rapidDistinctEventRecording_bothSucceedAndIncrement() = runTest(testDispatcher) {
        // Distinct events recorded with rapid succession (< 10ms)
        val result1 = repository.recordView(
            app = ShortVideoApp.INSTAGRAM,
            eventId = "evt-rapid-1",
            timestamp = 1000L
        )
        val result2 = repository.recordView(
            app = ShortVideoApp.INSTAGRAM,
            eventId = "evt-rapid-2",
            timestamp = 1005L
        )

        assertTrue(result1 is RecordEventResult.Success)
        assertTrue(result2 is RecordEventResult.Success)
        assertEquals(1, result1.quotaState.currentCount)
        assertEquals(2, result2.quotaState.currentCount)

        val summary = repository.getDailyUsage("2026-10-12")
        assertEquals(2, summary.instagramCount)
        assertEquals(2, summary.totalCount)

        val totalInDb = database.usageDao().countTotalEvents()
        assertEquals(2, totalInDb)
    }

    @Test
    fun atomicEventAndAggregateUpdates_bothCanonicalAndDerivedExist() = runTest(testDispatcher) {
        repository.recordView(
            app = ShortVideoApp.FACEBOOK,
            eventId = "evt-atomic-1",
            timestamp = 5000L
        )

        val hasEvent = database.usageDao().hasEvent("evt-atomic-1")
        val stat = database.dailyStatDao().getDailyStat("2026-10-12")

        assertTrue(hasEvent)
        assertNotNull(stat)
        assertEquals(1, stat?.facebookCount)
        assertEquals(1, stat?.totalCount)
    }

    @Test
    fun quotaCalculationAfterWrites_triggersBlockingWhenLimitReached() = runTest(testDispatcher) {
        // Set low limit of 2 for testing
        preferencesRepository.setAppLimit(ShortVideoApp.INSTAGRAM, 2)

        val r1 = repository.recordView(ShortVideoApp.INSTAGRAM, "evt-q1", 1000L)
        assertFalse(r1.quotaState.isBlocked)
        assertEquals(1, r1.quotaState.remainingCount)
        assertEquals(QuotaState.Urgency.Normal, r1.quotaState.urgency)

        // 2nd event reaches limit
        val r2 = repository.recordView(ShortVideoApp.INSTAGRAM, "evt-q2", 2000L)
        assertTrue(r2.quotaState.isBlocked)
        assertEquals(0, r2.quotaState.remainingCount)
        assertEquals(QuotaState.Urgency.Exceeded, r2.quotaState.urgency)
        assertEquals(QuotaState.BlockReason.AppLimitExceeded, r2.quotaState.blockReason)

        // 3rd event exceeds limit
        val r3 = repository.recordView(ShortVideoApp.INSTAGRAM, "evt-q3", 3000L)
        assertTrue(r3.quotaState.isBlocked)
        assertEquals(0, r3.quotaState.remainingCount)
        assertEquals(QuotaState.BlockReason.AppLimitExceeded, r3.quotaState.blockReason)
    }

    @Test
    fun reactiveRoomFlowUpdates_emitsUpdatesFromDatabaseSingleSourceOfTruth() = runTest(testDispatcher) {
        val flow = repository.observeDailyUsage("2026-10-12")

        // Initially 0
        assertEquals(0, flow.first().totalCount)

        // Record 1
        repository.recordView(ShortVideoApp.INSTAGRAM, "evt-flow-1", 1000L)
        assertEquals(1, flow.first().totalCount)

        // Record 2
        repository.recordView(ShortVideoApp.YOUTUBE, "evt-flow-2", 2000L)
        assertEquals(2, flow.first().totalCount)

        // Replaying duplicate event should NOT trigger counter change
        repository.recordView(ShortVideoApp.YOUTUBE, "evt-flow-2", 2000L)
        assertEquals(2, flow.first().totalCount)
    }

    @Test
    fun localDateAssignment_assignsCurrentDateKeyCorrectly() = runTest(testDispatcher) {
        // Set time provider to Tokyo (UTC+9) at 2026-10-12 01:00 Tokyo time (= 2026-10-11 16:00 UTC)
        fakeTimeProvider.zoneId = ZoneId.of("Asia/Tokyo")
        fakeTimeProvider.currentTime = Instant.parse("2026-10-11T16:00:00Z").toEpochMilli()

        assertEquals("2026-10-12", fakeTimeProvider.currentDateKey())

        val result = repository.recordView(
            app = ShortVideoApp.INSTAGRAM,
            eventId = "evt-tokyo-1",
            timestamp = fakeTimeProvider.currentTime
        )

        assertTrue(result is RecordEventResult.Success)

        // Persisted in 2026-10-12 bucket
        val summaryToday = repository.getDailyUsage("2026-10-12")
        assertEquals(1, summaryToday.instagramCount)

        // 2026-10-11 has 0
        val summaryYesterday = repository.getDailyUsage("2026-10-11")
        assertEquals(0, summaryYesterday.totalCount)
    }

    @Test
    fun midnightCrossing_preservesHistoricalCountsNonDestructively() = runTest(testDispatcher) {
        // Day 1: 2026-10-12
        fakeTimeProvider.currentTime = Instant.parse("2026-10-12T10:00:00Z").toEpochMilli()
        repository.recordView(ShortVideoApp.INSTAGRAM, "evt-day1-1", 1000L)
        repository.recordView(ShortVideoApp.INSTAGRAM, "evt-day1-2", 2000L)

        val day1SummaryBefore = repository.getDailyUsage("2026-10-12")
        assertEquals(2, day1SummaryBefore.instagramCount)

        // Cross midnight into Day 2: 2026-10-13 (+24 hours)
        fakeTimeProvider.currentTime = Instant.parse("2026-10-13T10:00:00Z").toEpochMilli()
        assertEquals("2026-10-13", fakeTimeProvider.currentDateKey())

        // Record event on Day 2
        val resultDay2 = repository.recordView(ShortVideoApp.INSTAGRAM, "evt-day2-1", 3000L)
        assertTrue(resultDay2 is RecordEventResult.Success)
        assertEquals(1, resultDay2.quotaState.currentCount)

        // Day 2 summary starts at 1
        val day2Summary = repository.getDailyUsage("2026-10-13")
        assertEquals(1, day2Summary.instagramCount)
        assertEquals(1, day2Summary.totalCount)

        // Day 1 summary is PRESERVED non-destructively!
        val day1SummaryAfter = repository.getDailyUsage("2026-10-12")
        assertEquals(2, day1SummaryAfter.instagramCount)
        assertEquals(2, day1SummaryAfter.totalCount)

        // Streak evaluated: Day 1 stayed under limit (100) -> streak is 1
        val streak = repository.getStreak()
        assertEquals(1, streak.currentStreakDays)
    }

    @Test
    fun persistedStateReconstruction_afterRepositoryRecreationAndRebuild() = runTest(testDispatcher) {
        repository.recordView(ShortVideoApp.INSTAGRAM, "evt-recon-1", 1000L)
        repository.recordView(ShortVideoApp.YOUTUBE, "evt-recon-2", 2000L)
        repository.recordView(ShortVideoApp.FACEBOOK, "evt-recon-3", 3000L)

        // Simulate process restart by recreating the repository instance on the same DB
        val recreatedRepo = UsageRepositoryImpl(
            database = database,
            usageDao = database.usageDao(),
            dailyStatDao = database.dailyStatDao(),
            streakDao = database.streakDao(),
            preferencesRepository = preferencesRepository,
            midnightResetEngine = midnightResetEngine,
            timeProvider = fakeTimeProvider
        )

        // State immediately restored from SQLite WAL
        val restoredSummary = recreatedRepo.getDailyUsage("2026-10-12")
        assertEquals(1, restoredSummary.instagramCount)
        assertEquals(1, restoredSummary.youtubeCount)
        assertEquals(1, restoredSummary.facebookCount)
        assertEquals(3, restoredSummary.totalCount)

        // Simulate daily_stats corruption or deletion
        database.dailyStatDao().deleteDailyStat("2026-10-12")
        val cleared = recreatedRepo.getDailyUsage("2026-10-12")
        assertEquals(0, cleared.totalCount)

        // Rebuild from canonical events
        recreatedRepo.rebuildDailyStats("2026-10-12")

        val rebuiltSummary = recreatedRepo.getDailyUsage("2026-10-12")
        assertEquals(1, rebuiltSummary.instagramCount)
        assertEquals(1, rebuiltSummary.youtubeCount)
        assertEquals(1, rebuiltSummary.facebookCount)
        assertEquals(3, rebuiltSummary.totalCount)
    }

    @Test
    fun purgeEventsOlderThan_removesRawEventsWhileRetainingDailyStatSummary() = runTest(testDispatcher) {
        val t0 = 1000000L
        repository.recordView(ShortVideoApp.INSTAGRAM, "old-evt", t0)
        repository.recordView(ShortVideoApp.INSTAGRAM, "new-evt", t0 + 100000L)

        assertEquals(2, database.usageDao().countTotalEvents())

        val purgedCount = repository.purgeEventsOlderThan(t0 + 50000L)
        assertEquals(1, purgedCount)
        assertEquals(1, database.usageDao().countTotalEvents())

        // Daily stats summary remains intact!
        val summary = repository.getDailyUsage("2026-10-12")
        assertEquals(2, summary.instagramCount)
    }

    @Test
    fun updateAndObserveStreak_persistsAndEmitsStreakRecord() = runTest(testDispatcher) {
        val initial = repository.getStreak()
        assertEquals(0, initial.currentStreakDays)

        val updated = StreakRecord(currentStreakDays = 5, bestStreakDays = 10, lastActiveDateKey = "2026-10-11")
        repository.updateStreak(updated)

        val fetched = repository.getStreak()
        assertEquals(5, fetched.currentStreakDays)
        assertEquals(10, fetched.bestStreakDays)
        assertEquals("2026-10-11", fetched.lastActiveDateKey)

        val observed = repository.observeStreak().first()
        assertEquals(5, observed.currentStreakDays)
        assertEquals(10, observed.bestStreakDays)
    }
}
