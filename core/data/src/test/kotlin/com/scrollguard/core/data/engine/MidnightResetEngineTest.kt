package com.scrollguard.core.data.engine

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.scrollguard.core.data.database.ScrollGuardDatabase
import com.scrollguard.core.data.database.entity.DailyStatEntity
import com.scrollguard.core.data.database.entity.StreakEntity
import com.scrollguard.core.data.datastore.ScrollGuardPreferencesDataSource
import com.scrollguard.core.data.testutil.InMemoryDataStore
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.time.TimeProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class MidnightResetEngineTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private lateinit var database: ScrollGuardDatabase
    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var preferencesDataSource: ScrollGuardPreferencesDataSource
    private lateinit var fakeTimeProvider: FakeTimeProvider
    private lateinit var engine: MidnightResetEngine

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
        fakeTimeProvider = FakeTimeProvider()

        engine = MidnightResetEngine(
            dailyStatDao = database.dailyStatDao(),
            streakDao = database.streakDao(),
            preferencesDataSource = preferencesDataSource,
            timeProvider = fakeTimeProvider
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun firstRunInitialization_setsLastReconciledDateAndStreak() = runTest(testDispatcher) {
        assertEquals("", preferencesDataSource.getLastReconciledDate())

        engine.reconcileDateBoundary("2026-10-12")

        assertEquals("2026-10-12", preferencesDataSource.getLastReconciledDate())
        val streak = database.streakDao().getStreak()
        assertNotNull(streak)
        assertEquals(0, streak?.currentStreakDays)
    }

    @Test
    fun sameDayInvocation_isNoOp() = runTest(testDispatcher) {
        engine.reconcileDateBoundary("2026-10-12")
        val streakBefore = database.streakDao().getStreak()

        engine.reconcileDateBoundary("2026-10-12")
        val streakAfter = database.streakDao().getStreak()

        assertEquals(streakBefore?.currentStreakDays, streakAfter?.currentStreakDays)
    }

    @Test
    fun timezoneShift_updatesLastKnownTimezone() = runTest(testDispatcher) {
        engine.reconcileDateBoundary("2026-10-12")
        assertEquals("UTC", preferencesDataSource.getLastKnownTimezone())

        fakeTimeProvider.zoneId = ZoneId.of("Asia/Tokyo")
        engine.reconcileDateBoundary("2026-10-12")

        assertEquals("Asia/Tokyo", preferencesDataSource.getLastKnownTimezone())
    }

    @Test
    fun dayCrossing_withinLimit_incrementsStreak() = runTest(testDispatcher) {
        // Initialize on Day 1
        engine.reconcileDateBoundary("2026-10-12")

        // Record usage within limit (e.g. 50 Instagram views, limit is 100)
        database.dailyStatDao().upsertDailyStat(
            DailyStatEntity(
                dateKey = "2026-10-12",
                instagramCount = 50,
                totalCount = 50
            )
        )

        // Advance to Day 2
        engine.reconcileDateBoundary("2026-10-13")

        val streak = database.streakDao().getStreak()
        assertNotNull(streak)
        assertEquals(1, streak?.currentStreakDays)
        assertEquals(1, streak?.bestStreakDays)
        assertEquals("2026-10-12", streak?.lastActiveDateKey)
        assertEquals("2026-10-13", preferencesDataSource.getLastReconciledDate())
    }

    @Test
    fun dayCrossing_limitExceeded_resetsCurrentStreakToZero() = runTest(testDispatcher) {
        // Initialize on Day 1
        engine.reconcileDateBoundary("2026-10-12")

        // Set existing streak of 5 days
        database.streakDao().upsertStreak(
            StreakEntity(
                currentStreakDays = 5,
                bestStreakDays = 7,
                lastActiveDateKey = "2026-10-11"
            )
        )

        // Day 1 exceeded limit (e.g. 150 Instagram views >= 100 limit)
        database.dailyStatDao().upsertDailyStat(
            DailyStatEntity(
                dateKey = "2026-10-12",
                instagramCount = 150,
                totalCount = 150
            )
        )

        // Advance to Day 2
        engine.reconcileDateBoundary("2026-10-13")

        val streak = database.streakDao().getStreak()
        assertNotNull(streak)
        assertEquals(0, streak?.currentStreakDays) // Reset to 0!
        assertEquals(7, streak?.bestStreakDays)    // Best preserved!
        assertEquals("2026-10-12", streak?.lastActiveDateKey)
    }

    @Test
    fun clockMovingBackward_safeRecoveryWithoutCorruptingStreak() = runTest(testDispatcher) {
        engine.reconcileDateBoundary("2026-10-13")
        database.streakDao().upsertStreak(
            StreakEntity(currentStreakDays = 3, bestStreakDays = 5)
        )

        // Clock moved back to 2026-10-12
        engine.reconcileDateBoundary("2026-10-12")

        assertEquals("2026-10-12", preferencesDataSource.getLastReconciledDate())
        val streak = database.streakDao().getStreak()
        assertEquals(3, streak?.currentStreakDays)
    }
}
