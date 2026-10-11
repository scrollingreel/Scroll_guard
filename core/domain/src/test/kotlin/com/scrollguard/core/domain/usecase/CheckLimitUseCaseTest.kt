package com.scrollguard.core.domain.usecase

import com.scrollguard.core.domain.model.DailyUsageSummary
import com.scrollguard.core.domain.model.QuotaState
import com.scrollguard.core.domain.model.RecordEventResult
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.model.StreakRecord
import com.scrollguard.core.domain.model.UsageLimit
import com.scrollguard.core.domain.model.UsageRecord
import com.scrollguard.core.domain.repository.PreferencesRepository
import com.scrollguard.core.domain.repository.UsageRepository
import com.scrollguard.core.domain.time.TimeProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.ZoneId

class CheckLimitUseCaseTest {

    private lateinit var fakeUsageRepo: FakeUsageRepository
    private lateinit var fakePrefsRepo: FakePreferencesRepository
    private lateinit var fakeTimeProvider: FakeTimeProvider
    private lateinit var checkLimitUseCase: CheckLimitUseCase

    @Before
    fun setup() {
        fakeUsageRepo = FakeUsageRepository()
        fakePrefsRepo = FakePreferencesRepository()
        fakeTimeProvider = FakeTimeProvider()
        checkLimitUseCase = CheckLimitUseCase(fakeUsageRepo, fakePrefsRepo, fakeTimeProvider)
    }

    @Test
    fun checkLimit_returnsNormal_whenUnderLimit() {
        runBlocking {
            fakeUsageRepo.dailyUsage = DailyUsageSummary(
                dateKey = "2026-10-12",
                instagramCount = 40,
                totalCount = 40
            )
            fakePrefsRepo.limits = UsageLimit(instagramLimit = 100)

            val quota = checkLimitUseCase(ShortVideoApp.INSTAGRAM)

            assertEquals(QuotaState.Urgency.Normal, quota.urgency)
            assertFalse(quota.isBlocked)
            assertEquals(60, quota.remainingCount)
        }
    }

    @Test
    fun checkLimit_returnsExceeded_whenAppLimitReached() {
        runBlocking {
            fakeUsageRepo.dailyUsage = DailyUsageSummary(
                dateKey = "2026-10-12",
                youtubeCount = 75,
                totalCount = 75
            )
            fakePrefsRepo.limits = UsageLimit(youtubeLimit = 75)

            val quota = checkLimitUseCase(ShortVideoApp.YOUTUBE)

            assertEquals(QuotaState.Urgency.Exceeded, quota.urgency)
            assertTrue(quota.isBlocked)
            assertEquals(QuotaState.BlockReason.AppLimitExceeded, quota.blockReason)
            assertEquals(0, quota.remainingCount)
        }
    }

    @Test
    fun incrementUsageUseCase_delegatesToRepository() {
        runBlocking {
            val useCase = IncrementUsageUseCase(fakeUsageRepo)
            val result = useCase(ShortVideoApp.INSTAGRAM, "evt_1", 1000L)

            assertTrue(result is RecordEventResult.Success)
            assertEquals("evt_1", fakeUsageRepo.lastRecordedEventId)
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun incrementUsageUseCase_rejectsBlankEventId() {
        runBlocking {
            val useCase = IncrementUsageUseCase(fakeUsageRepo)
            useCase(ShortVideoApp.INSTAGRAM, "   ", 1000L)
        }
    }

    @Test
    fun updateAppLimitUseCase_updatesLimitInRepository() {
        runBlocking {
            val useCase = UpdateAppLimitUseCase(fakePrefsRepo)
            useCase(ShortVideoApp.INSTAGRAM, 120)

            assertEquals(120, fakePrefsRepo.limits.instagramLimit)
        }
    }

    @Test
    fun setGlobalLimitUseCase_updatesGlobalLimitInRepository() {
        runBlocking {
            val useCase = SetGlobalLimitUseCase(fakePrefsRepo)
            useCase(enabled = true, limit = 200)

            assertTrue(fakePrefsRepo.limits.globalLimitEnabled)
            assertEquals(200, fakePrefsRepo.limits.globalLimitCount)
        }
    }

    @Test
    fun rebuildDailyStatsUseCase_callsRepositoryWithDateKey() {
        runBlocking {
            val useCase = RebuildDailyStatsUseCase(fakeUsageRepo)
            useCase("2026-10-11")

            assertEquals("2026-10-11", fakeUsageRepo.lastRebuiltDateKey)
        }
    }

    @Test
    fun purgeOldUsageUseCase_calculatesCutoffAndInvokesRepo() {
        runBlocking {
            fakeTimeProvider.currentTime = 100_000_000L
            val useCase = PurgeOldUsageUseCase(fakeUsageRepo, fakeTimeProvider)
            val purged = useCase(retentionDays = 1)

            val expectedCutoff = 100_000_000L - (1L * 24 * 60 * 60 * 1000)
            assertEquals(expectedCutoff, fakeUsageRepo.lastPurgedCutoff)
            assertEquals(5, purged)
        }
    }

    // --- Fake Test Doubles ---

    private class FakeUsageRepository : UsageRepository {
        var dailyUsage = DailyUsageSummary(dateKey = "2026-10-12")
        var lastRecordedEventId: String? = null
        var lastRebuiltDateKey: String? = null
        var lastPurgedCutoff: Long? = null

        override suspend fun recordView(
            app: ShortVideoApp,
            eventId: String,
            timestamp: Long
        ): RecordEventResult {
            lastRecordedEventId = eventId
            val newCount = dailyUsage.countFor(app) + 1
            dailyUsage = dailyUsage.copy(
                instagramCount = if (app == ShortVideoApp.INSTAGRAM) newCount else dailyUsage.instagramCount,
                totalCount = dailyUsage.totalCount + 1
            )
            val quota = QuotaState.evaluate(app, newCount, 100, dailyUsage.totalCount, UsageLimit())
            return RecordEventResult.Success(quota)
        }

        override fun observeDailyUsage(dateKey: String): Flow<DailyUsageSummary> = flowOf(dailyUsage)

        override suspend fun getDailyUsage(dateKey: String): DailyUsageSummary = dailyUsage

        override fun observeEvents(dateKey: String): Flow<List<UsageRecord>> = flowOf(emptyList())

        override suspend fun rebuildDailyStats(dateKey: String) {
            lastRebuiltDateKey = dateKey
        }

        override suspend fun purgeEventsOlderThan(cutoffTimestamp: Long): Int {
            lastPurgedCutoff = cutoffTimestamp
            return 5
        }

        override suspend fun clearAllHistory() {}

        override fun observeStreak(): Flow<StreakRecord> = flowOf(StreakRecord())

        override suspend fun getStreak(): StreakRecord = StreakRecord()

        override suspend fun updateStreak(streak: StreakRecord) {}
    }

    private class FakePreferencesRepository : PreferencesRepository {
        var limits = UsageLimit()
        var timezone = "UTC"
        var reconciledDate = "2026-10-12"

        override fun observeLimits(): Flow<UsageLimit> = flowOf(limits)

        override suspend fun getLimits(): UsageLimit = limits

        override suspend fun setAppLimit(app: ShortVideoApp, limit: Int) {
            limits = when (app) {
                ShortVideoApp.INSTAGRAM -> limits.copy(instagramLimit = limit)
                ShortVideoApp.YOUTUBE -> limits.copy(youtubeLimit = limit)
                ShortVideoApp.FACEBOOK -> limits.copy(facebookLimit = limit)
            }
        }

        override suspend fun setGlobalLimit(enabled: Boolean, limit: Int) {
            limits = limits.copy(globalLimitEnabled = enabled, globalLimitCount = limit)
        }

        override suspend fun getLastKnownTimezone(): String = timezone

        override suspend fun setLastKnownTimezone(zoneId: String) {
            timezone = zoneId
        }

        override suspend fun getLastReconciledDate(): String = reconciledDate

        override suspend fun setLastReconciledDate(dateKey: String) {
            reconciledDate = dateKey
        }

        override suspend fun resetToDefaults() {
            limits = UsageLimit()
        }
    }

    private class FakeTimeProvider : TimeProvider {
        var currentTime: Long = 1728691200000L // 2024-10-12 00:00:00 UTC
        var zone: ZoneId = ZoneId.of("UTC")
        var dateKey: String = "2026-10-12"

        override fun currentTimeMillis(): Long = currentTime
        override fun currentZoneId(): ZoneId = zone
        override fun currentDateKey(): String = dateKey
        override fun dateKeyFor(epochMillis: Long, zoneId: ZoneId): String = dateKey
        override fun millisUntilNextMidnight(): Long = 3600000L
    }
}
