package com.scrollguard.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.scrollguard.core.data.database.ScrollGuardDatabase
import com.scrollguard.core.data.database.entity.DailyStatEntity
import com.scrollguard.core.data.database.entity.StreakEntity
import com.scrollguard.core.data.database.entity.UsageEventEntity
import com.scrollguard.core.data.datastore.ScrollGuardPreferencesDataSource
import com.scrollguard.core.data.engine.MidnightResetEngine
import com.scrollguard.core.data.testutil.InMemoryDataStore
import com.scrollguard.core.data.testutil.TestTimeProvider
import com.scrollguard.core.domain.model.ShortVideoApp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class StorageHardeningTest {

    private lateinit var database: ScrollGuardDatabase
    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var preferencesDataSource: ScrollGuardPreferencesDataSource
    private lateinit var preferencesRepository: PreferencesRepositoryImpl
    private lateinit var timeProvider: TestTimeProvider
    private lateinit var midnightResetEngine: MidnightResetEngine
    private lateinit var usageRepository: UsageRepositoryImpl

    @Before
    fun setUp() {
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
            usageDao = database.usageDao(),
            preferencesDataSource = preferencesDataSource,
            timeProvider = timeProvider
        )

        usageRepository = UsageRepositoryImpl(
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
    fun tearDown() {
        database.close()
    }

    @Test
    fun midnightResetEngine_purgesRawEventsOlderThan30DaysOnDayRollover_preservingDailyStats() = runTest {
        val day1 = "2026-09-01"
        val day1Time = Instant.parse("2026-09-01T12:00:00Z").toEpochMilli()
        timeProvider.setTime(day1Time)
        midnightResetEngine.reconcileDateBoundary(day1)

        // Seed an old raw usage event and summary from 45 days prior to future rollover
        database.usageDao().insertEvent(
            UsageEventEntity(
                eventId = "old-evt-45d",
                app = ShortVideoApp.INSTAGRAM,
                timestamp = day1Time,
                dateKey = day1
            )
        )
        database.dailyStatDao().upsertDailyStat(
            DailyStatEntity(
                dateKey = day1,
                instagramCount = 1,
                totalCount = 1,
                lastUpdatedTimestamp = day1Time
            )
        )

        // Recent event within 30 days
        val recentDay = "2026-10-10"
        val recentTime = Instant.parse("2026-10-10T12:00:00Z").toEpochMilli()
        database.usageDao().insertEvent(
            UsageEventEntity(
                eventId = "recent-evt-6d",
                app = ShortVideoApp.YOUTUBE,
                timestamp = recentTime,
                dateKey = recentDay
            )
        )

        // Advance clock to 2026-10-16 (45 days after 2026-09-01, 6 days after 2026-10-10)
        val rolloverTime = Instant.parse("2026-10-16T00:05:00Z").toEpochMilli()
        timeProvider.setTime(rolloverTime)
        midnightResetEngine.reconcileDateBoundary("2026-10-16")

        assertEquals(1, database.usageDao().countTotalEvents())
        assertEquals(0, database.usageDao().getEventsForDate(day1).size)
        assertEquals(1, database.usageDao().getEventsForDate(recentDay).size)

        // Derived historical daily_stats must remain completely intact
        val historicalStat = database.dailyStatDao().getDailyStat(day1)
        assertEquals(1, historicalStat?.totalCount)
        assertEquals(1, historicalStat?.instagramCount)
    }

    @Test
    fun clearAllHistory_wipesAllTablesCompactsDatabaseAndPreservesPreferencesAndConsent() = runTest {
        preferencesDataSource.setConsentGranted(granted = true, timestamp = 123456L)
        preferencesDataSource.setAppLimit(ShortVideoApp.INSTAGRAM, 42)
        preferencesDataSource.setOnboardingCompleted(true)

        database.usageDao().insertEvent(
            UsageEventEntity(
                eventId = "evt-clear-1",
                app = ShortVideoApp.FACEBOOK,
                timestamp = 1000L,
                dateKey = "2026-12-01"
            )
        )
        database.dailyStatDao().upsertDailyStat(
            DailyStatEntity(dateKey = "2026-12-01", facebookCount = 1, totalCount = 1)
        )
        database.streakDao().upsertStreak(
            StreakEntity(currentStreakDays = 4, bestStreakDays = 7, lastActiveDateKey = "2026-12-01")
        )

        usageRepository.clearAllHistory()

        assertEquals(0, database.usageDao().countTotalEvents())
        assertEquals(0, database.dailyStatDao().countDailyStats())
        assertEquals(null, database.streakDao().getStreak())

        // Consent, onboarding, and configured limits must survive clearAllHistory
        assertTrue(preferencesDataSource.isConsentGranted())
        assertTrue(preferencesDataSource.isOnboardingCompleted())
        assertEquals(42, preferencesDataSource.getLimits().instagramLimit)
    }

    @Test
    fun preferencesEditWithRetry_recoversFromTransientIOExceptionWithoutBlocking() = runTest {
        val flakyStore = FlakyIODataStore(failCount = 2)
        val source = ScrollGuardPreferencesDataSource(flakyStore)

        source.setAppLimit(ShortVideoApp.YOUTUBE, 55)

        assertEquals(3, flakyStore.attempts)
        assertEquals(55, source.getLimits().youtubeLimit)
        assertFalse(source.isConsentGranted())
    }

    private class FlakyIODataStore(private val failCount: Int) : DataStore<Preferences> {
        private val state = MutableStateFlow<Preferences>(mutablePreferencesOf())
        var attempts = 0

        override val data: Flow<Preferences> = state

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
            attempts++
            if (attempts <= failCount) {
                throw IOException("Simulated transient DataStore write lock #$attempts")
            }
            val updated = transform(state.value)
            state.value = updated
            return updated
        }
    }
}
