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
import com.scrollguard.core.data.testutil.TestTimeProvider
import com.scrollguard.core.domain.model.RecordEventResult
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.model.StreakRecord
import com.scrollguard.core.domain.model.UsageLimit
import com.scrollguard.core.domain.usecase.RebuildDailyStatsUseCase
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

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class DataClearAndStreakEdgeTest {

    private lateinit var database: ScrollGuardDatabase
    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var timeProvider: TestTimeProvider
    private lateinit var dataSource: ScrollGuardPreferencesDataSource
    private lateinit var preferencesRepo: PreferencesRepositoryImpl
    private lateinit var consentRepo: ConsentRepositoryImpl
    private lateinit var devModeRepo: DiagnosticDevModeRepositoryImpl
    private lateinit var resetEngine: MidnightResetEngine
    private lateinit var usageRepo: UsageRepositoryImpl

    @Before
    fun setup() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            ScrollGuardDatabase::class.java
        ).allowMainThreadQueries().build()

        dataStore = InMemoryDataStore()

        timeProvider = TestTimeProvider(
            currentTime = Instant.parse("2026-10-10T12:00:00Z").toEpochMilli(),
            zoneId = ZoneId.of("UTC")
        )
        dataSource = ScrollGuardPreferencesDataSource(dataStore)
        preferencesRepo = PreferencesRepositoryImpl(dataSource)
        consentRepo = ConsentRepositoryImpl(dataSource)
        devModeRepo = DiagnosticDevModeRepositoryImpl(dataSource)
        resetEngine = MidnightResetEngine(
            dailyStatDao = database.dailyStatDao(),
            streakDao = database.streakDao(),
            preferencesDataSource = dataSource,
            timeProvider = timeProvider
        )
        usageRepo = UsageRepositoryImpl(
            database = database,
            usageDao = database.usageDao(),
            dailyStatDao = database.dailyStatDao(),
            streakDao = database.streakDao(),
            preferencesRepository = preferencesRepo,
            midnightResetEngine = resetEngine,
            timeProvider = timeProvider
        )
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun clearAllHistory_wipesRoomUsageWhilePreservingPreferencesAndResetLimitsPreservesHistory() = runBlocking {
        timeProvider.setZoneId(ZoneId.of("Asia/Kolkata"))
        preferencesRepo.setAppLimit(ShortVideoApp.INSTAGRAM, 15)
        preferencesRepo.setAppLimit(ShortVideoApp.YOUTUBE, 25)
        preferencesRepo.setAppLimit(ShortVideoApp.FACEBOOK, 12)
        preferencesRepo.setGlobalLimit(enabled = true, limit = 40)
        preferencesRepo.setOnboardingCompleted(true)
        preferencesRepo.setLastKnownTimezone("Asia/Kolkata")
        consentRepo.grantConsent(123456L)
        devModeRepo.setDevModeEnabled(true)

        usageRepo.recordView(ShortVideoApp.INSTAGRAM, "ev_day1_1", timeProvider.currentTimeMillis())
        usageRepo.recordView(ShortVideoApp.YOUTUBE, "ev_day1_2", timeProvider.currentTimeMillis() + 10L)
        usageRepo.updateStreak(StreakRecord(currentStreakDays = 3, bestStreakDays = 5, lastActiveDateKey = "2026-10-10"))

        assertEquals(2, usageRepo.getDailyUsage("2026-10-10").totalCount)

        // Reset limits should restore defaults while preserving history, consent, onboarding, and DevMode
        preferencesRepo.resetLimitsToDefaults()
        val afterResetLimits = preferencesRepo.getLimits()
        assertEquals(UsageLimit.DEFAULT_INSTAGRAM_LIMIT, afterResetLimits.instagramLimit)
        assertEquals(false, afterResetLimits.globalLimitEnabled)
        assertEquals(2, usageRepo.getDailyUsage("2026-10-10").totalCount)
        assertEquals(3, usageRepo.getStreak().currentStreakDays)
        assertTrue(consentRepo.isConsentGranted())
        assertTrue(preferencesRepo.isOnboardingCompleted())
        assertTrue(devModeRepo.isDevModeEnabled.first())

        // Re-customize limits and then clear history
        preferencesRepo.setAppLimit(ShortVideoApp.INSTAGRAM, 18)
        preferencesRepo.setGlobalLimit(enabled = true, limit = 45)
        usageRepo.clearAllHistory()

        assertEquals(0, database.usageDao().countTotalEvents())
        assertEquals(0, database.dailyStatDao().countDailyStats())
        assertEquals(0, usageRepo.getDailyUsage("2026-10-10").totalCount)
        assertEquals(0, usageRepo.observeLifetimeSummary().first().totalWatched)
        assertTrue(usageRepo.observeRecentDailyUsage(30).first().isEmpty())
        assertEquals(0, usageRepo.getStreak().currentStreakDays)
        assertEquals(0, usageRepo.getStreak().bestStreakDays)

        // Verify recreated repository instances over same DataStore still preserve all preferences
        val recreatedDataSource = ScrollGuardPreferencesDataSource(dataStore)
        val recreatedPrefs = PreferencesRepositoryImpl(recreatedDataSource)
        val recreatedConsent = ConsentRepositoryImpl(recreatedDataSource)
        val recreatedDevMode = DiagnosticDevModeRepositoryImpl(recreatedDataSource)

        assertEquals(18, recreatedPrefs.getLimits().instagramLimit)
        assertTrue(recreatedPrefs.getLimits().globalLimitEnabled)
        assertEquals(45, recreatedPrefs.getLimits().globalLimitCount)
        assertEquals("Asia/Kolkata", recreatedPrefs.getLastKnownTimezone())
        assertTrue(recreatedConsent.isConsentGranted())
        assertTrue(recreatedPrefs.isOnboardingCompleted())
        assertTrue(recreatedDevMode.isDevModeEnabled.first())
    }

    @Test
    fun multiDayBreakAndLimitExceeded_progressStreakSafelyAndPreserveHistoricalDailyStats() = runBlocking {
        preferencesRepo.setAppLimit(ShortVideoApp.INSTAGRAM, 20)
        preferencesRepo.setLastReconciledDate("2026-10-10")
        usageRepo.updateStreak(StreakRecord(currentStreakDays = 4, bestStreakDays = 6, lastActiveDateKey = "2026-10-10"))
        assertTrue(usageRepo.recordView(ShortVideoApp.INSTAGRAM, "day10_1", timeProvider.currentTimeMillis()) is RecordEventResult.Success)

        // Next day (1-day step) within limit advances streak 4 -> 5
        timeProvider.advanceDays(1)
        resetEngine.reconcileDateBoundary("2026-10-11")
        val afterOneDay = usageRepo.getStreak()
        assertEquals(5, afterOneDay.currentStreakDays)
        assertEquals(6, afterOneDay.bestStreakDays)

        // Advance 2 full days with zero usage (within limit) -> advances 5 -> 7 & updates best to 7 (last reconciled completed day = 2026-10-12)
        timeProvider.advanceDays(2)
        resetEngine.reconcileDateBoundary("2026-10-13")
        val afterBreak = usageRepo.getStreak()
        assertEquals(7, afterBreak.currentStreakDays)
        assertEquals(7, afterBreak.bestStreakDays)
        assertEquals("2026-10-12", afterBreak.lastActiveDateKey)

        // Exceed Instagram limit on 2026-10-13 and advance to 2026-10-14 -> resets active streak to 0 while preserving best=7 & history
        for (i in 1..21) {
            usageRepo.recordView(ShortVideoApp.INSTAGRAM, "exceed_$i", timeProvider.currentTimeMillis() + i)
        }
        timeProvider.advanceDays(1)
        resetEngine.reconcileDateBoundary("2026-10-14")

        val afterExceed = usageRepo.getStreak()
        assertEquals(0, afterExceed.currentStreakDays)
        assertEquals(7, afterExceed.bestStreakDays)
        assertEquals("2026-10-13", afterExceed.lastActiveDateKey)
        assertEquals(1, usageRepo.getDailyUsage("2026-10-10").totalCount)
        assertEquals(21, usageRepo.getDailyUsage("2026-10-13").instagramCount)
    }

    @Test
    fun rebuildDailyStatsUseCase_restoresCanonicalTotalsUsingStoredDateKeyAfterTimezoneShift() = runBlocking {
        val t = Instant.parse("2026-10-12T22:30:00Z").toEpochMilli()
        timeProvider.setTime(t)
        assertTrue(usageRepo.recordView(ShortVideoApp.INSTAGRAM, "ev_rebuild_1", t) is RecordEventResult.Success)
        assertTrue(usageRepo.recordView(ShortVideoApp.YOUTUBE, "ev_rebuild_2", t + 100L) is RecordEventResult.Success)
        assertTrue(usageRepo.recordView(ShortVideoApp.FACEBOOK, "ev_rebuild_3", t + 200L) is RecordEventResult.Success)

        // Corrupt the daily stat summary row intentionally
        database.dailyStatDao().upsertDailyStat(
            DailyStatEntity(
                dateKey = "2026-10-12",
                instagramCount = 99,
                youtubeCount = 88,
                facebookCount = 77,
                totalCount = 264,
                blockedAttempts = 4,
                lastUpdatedTimestamp = t + 500L
            )
        )

        // Shift device timezone to America/Los_Angeles (-07:00) where the same instant would be a different local hour
        timeProvider.setZoneId(ZoneId.of("America/Los_Angeles"))
        val rebuildUseCase = RebuildDailyStatsUseCase(usageRepo)
        rebuildUseCase("2026-10-12")

        val rebuilt = usageRepo.getDailyUsage("2026-10-12")
        assertEquals(1, rebuilt.instagramCount)
        assertEquals(1, rebuilt.youtubeCount)
        assertEquals(1, rebuilt.facebookCount)
        assertEquals(3, rebuilt.totalCount)
        assertEquals(4, rebuilt.blockedAttempts)
    }
}
