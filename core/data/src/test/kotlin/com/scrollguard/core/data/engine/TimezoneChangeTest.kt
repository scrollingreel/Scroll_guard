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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.ZoneId

/**
 * Tests timezone transition semantics and historical date assignment immutability.
 *
 * Verifies:
 * - Device timezone shifts immediately assign subsequent events to the new local calendar date.
 * - Historical events in `usage_events` retain their originally assigned `dateKey` and immutable UTC timestamps.
 * - Rebuilding daily aggregates (`rebuildDailyStats`) groups by the persisted `dateKey`, NEVER
 *   re-evaluating past event timestamps against the device's current timezone.
 */
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class TimezoneChangeTest {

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
    fun timezoneShift_updatesDateKeyForNewEvents_whilePreservingHistoricalDateAssignments() = runBlocking {
        // Step 1: User is in Tokyo (Asia/Tokyo, UTC+9)
        // 2026-10-12 23:30:00 UTC -> 2026-10-13 08:30:00 in Tokyo (+9h)
        val instantUtc = Instant.parse("2026-10-12T23:30:00Z").toEpochMilli()
        timeProvider.setTime(instantUtc)
        timeProvider.setZoneId(ZoneId.of("Asia/Tokyo"))

        val tokyoDateKey = timeProvider.currentDateKey()
        assertEquals("2026-10-13", tokyoDateKey)

        val resultTokyo = repository.recordView(
            app = ShortVideoApp.INSTAGRAM,
            eventId = "tokyo-event-1",
            timestamp = instantUtc
        )
        assertTrue(resultTokyo is RecordEventResult.Success)

        // Verify recorded under 2026-10-13
        val tokyoStats = repository.getDailyUsage("2026-10-13")
        assertEquals(1, tokyoStats.totalCount)
        assertEquals(1, tokyoStats.instagramCount)

        // Step 2: User shifts timezone to Honolulu (Pacific/Honolulu, UTC-10)
        // Same moment (or 5 minutes later): 2026-10-12 23:35:00 UTC
        // In Honolulu: 2026-10-12 13:35:00 (still Oct 12!)
        val honoluluInstantUtc = instantUtc + 300_000L
        timeProvider.setTime(honoluluInstantUtc)
        timeProvider.setZoneId(ZoneId.of("Pacific/Honolulu"))

        val honoluluDateKey = timeProvider.currentDateKey()
        assertEquals("2026-10-12", honoluluDateKey)

        val resultHonolulu = repository.recordView(
            app = ShortVideoApp.YOUTUBE,
            eventId = "honolulu-event-1",
            timestamp = honoluluInstantUtc
        )
        assertTrue(resultHonolulu is RecordEventResult.Success)

        // Verify Honolulu event recorded under 2026-10-12
        val honoluluStats = repository.getDailyUsage("2026-10-12")
        assertEquals(1, honoluluStats.totalCount)
        assertEquals(1, honoluluStats.youtubeCount)

        // Step 3: Historical event in Tokyo was NOT retroactively rewritten
        val tokyoEventEntity = database.usageDao().getEventsForDate("2026-10-13").first { it.eventId == "tokyo-event-1" }
        assertEquals("2026-10-13", tokyoEventEntity.dateKey)
        assertEquals(instantUtc, tokyoEventEntity.timestamp)

        // Step 4: Rebuild daily stats for 2026-10-13 while currently in Honolulu timezone
        // Must rebuild 2026-10-13 using the persisted dateKey, without reinterpreting timestamps
        repository.rebuildDailyStats("2026-10-13")
        val rebuiltTokyoStats = repository.getDailyUsage("2026-10-13")
        assertEquals(1, rebuiltTokyoStats.totalCount)
        assertEquals(1, rebuiltTokyoStats.instagramCount)

        // Step 5: Check last known timezone preference was tracked
        val lastTimezone = preferencesDataSource.getLastKnownTimezone()
        assertEquals("Pacific/Honolulu", lastTimezone)
    }
}
