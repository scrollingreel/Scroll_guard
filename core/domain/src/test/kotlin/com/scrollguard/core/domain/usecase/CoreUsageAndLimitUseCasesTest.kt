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
import com.scrollguard.core.domain.time.TestTimeProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

/**
 * Pure JVM tests covering domain use-case validation guards and repository delegation:
 * [IncrementUsageUseCase], [UpdateAppLimitUseCase], [SetGlobalLimitUseCase],
 * [PurgeOldUsageUseCase], [RebuildDailyStatsUseCase], and [GetUsageStatsUseCase].
 */
class CoreUsageAndLimitUseCasesTest {

    @Test
    fun incrementUsageUseCase_delegatesValidEventAndRejectsBlankEventId() = runTest {
        val fakeUsageRepo = FakeUsageRepository()
        val useCase = IncrementUsageUseCase(fakeUsageRepo)

        val res = useCase(ShortVideoApp.INSTAGRAM, "ig_1_1_1000", 1000L)
        assertTrue(res is RecordEventResult.Success)
        assertEquals(Triple(ShortVideoApp.INSTAGRAM, "ig_1_1_1000", 1000L), fakeUsageRepo.lastRecordedView)

        var threw = false
        try {
            useCase(ShortVideoApp.INSTAGRAM, "   ", 2000L)
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        assertTrue("Expected IllegalArgumentException for blank eventId", threw)
    }

    @Test
    fun limitUseCases_validatePositiveBoundsAndDelegateUpdates() = runTest {
        val fakePrefsRepo = FakePreferencesRepository()
        val updateAppLimit = UpdateAppLimitUseCase(fakePrefsRepo)
        val setGlobalLimit = SetGlobalLimitUseCase(fakePrefsRepo)

        updateAppLimit(ShortVideoApp.YOUTUBE, 45)
        assertEquals(ShortVideoApp.YOUTUBE to 45, fakePrefsRepo.lastUpdatedAppLimit)

        setGlobalLimit(enabled = true, limit = 120)
        assertEquals(true to 120, fakePrefsRepo.lastUpdatedGlobalLimit)

        var appLimitRejected = false
        try {
            updateAppLimit(ShortVideoApp.FACEBOOK, 0)
        } catch (_: IllegalArgumentException) {
            appLimitRejected = true
        }
        assertTrue(appLimitRejected)

        var globalLimitRejected = false
        try {
            setGlobalLimit(enabled = true, limit = -5)
        } catch (_: IllegalArgumentException) {
            globalLimitRejected = true
        }
        assertTrue(globalLimitRejected)
    }

    @Test
    fun purgeOldUsageUseCase_computesExactCutoffMillisAndRejectsInvalidRetention() = runTest {
        val fakeUsageRepo = FakeUsageRepository()
        val fixedMillis = Instant.parse("2026-12-14T12:00:00Z").toEpochMilli()
        val timeProvider = TestTimeProvider(fixedMillis)
        val useCase = PurgeOldUsageUseCase(fakeUsageRepo, timeProvider)

        val deleted = useCase(retentionDays = 30)
        assertEquals(7, deleted)
        val expectedCutoff = fixedMillis - (30L * 24L * 60L * 60L * 1000L)
        assertEquals(expectedCutoff, fakeUsageRepo.lastPurgeCutoff)

        var rejected = false
        try {
            useCase(retentionDays = 0)
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue(rejected)
    }

    @Test
    fun rebuildDailyStatsAndGetUsageStatsUseCases_delegateWithDateKeys() = runTest {
        val fakeUsageRepo = FakeUsageRepository()
        val timeProvider = TestTimeProvider(Instant.parse("2026-12-14T08:00:00Z").toEpochMilli())

        val rebuildUseCase = RebuildDailyStatsUseCase(fakeUsageRepo)
        rebuildUseCase("2026-12-13")
        assertEquals("2026-12-13", fakeUsageRepo.lastRebuiltDateKey)

        var blankRejected = false
        try {
            rebuildUseCase("")
        } catch (_: IllegalArgumentException) {
            blankRejected = true
        }
        assertTrue(blankRejected)

        val getStatsUseCase = GetUsageStatsUseCase(fakeUsageRepo, timeProvider)
        val summary = getStatsUseCase().first()
        assertEquals("2026-12-14", summary.dateKey)
        assertEquals(3, summary.instagramCount)

        val explicitSummary = getStatsUseCase("2026-12-10").first()
        assertEquals("2026-12-10", explicitSummary.dateKey)
    }

    private class FakeUsageRepository : UsageRepository {
        var lastRecordedView: Triple<ShortVideoApp, String, Long>? = null
        var lastRebuiltDateKey: String? = null
        var lastPurgeCutoff: Long? = null

        override suspend fun recordView(app: ShortVideoApp, eventId: String, timestamp: Long): RecordEventResult {
            lastRecordedView = Triple(app, eventId, timestamp)
            return RecordEventResult.Success(
                QuotaState.evaluate(
                    app = app,
                    appCount = 1,
                    appLimit = 100,
                    totalCount = 1,
                    limits = UsageLimit()
                )
            )
        }

        override fun observeDailyUsage(dateKey: String): Flow<DailyUsageSummary> =
            MutableStateFlow(DailyUsageSummary(dateKey = dateKey, instagramCount = 3, totalCount = 3))

        override suspend fun getDailyUsage(dateKey: String): DailyUsageSummary =
            DailyUsageSummary(dateKey = dateKey)

        override fun observeEvents(dateKey: String): Flow<List<UsageRecord>> = emptyFlow()

        override suspend fun rebuildDailyStats(dateKey: String) {
            lastRebuiltDateKey = dateKey
        }

        override suspend fun purgeEventsOlderThan(cutoffTimestamp: Long): Int {
            lastPurgeCutoff = cutoffTimestamp
            return 7
        }

        override suspend fun clearAllHistory() {}
        override fun observeStreak(): Flow<StreakRecord> = emptyFlow()
        override suspend fun getStreak(): StreakRecord = StreakRecord()
        override suspend fun updateStreak(streak: StreakRecord) {}
    }

    private class FakePreferencesRepository : PreferencesRepository {
        var lastUpdatedAppLimit: Pair<ShortVideoApp, Int>? = null
        var lastUpdatedGlobalLimit: Pair<Boolean, Int>? = null

        override fun observeLimits(): Flow<UsageLimit> = MutableStateFlow(UsageLimit())
        override suspend fun getLimits(): UsageLimit = UsageLimit()
        override suspend fun setAppLimit(app: ShortVideoApp, limit: Int) {
            lastUpdatedAppLimit = app to limit
        }
        override suspend fun setGlobalLimit(enabled: Boolean, limit: Int) {
            lastUpdatedGlobalLimit = enabled to limit
        }
        override suspend fun getLastKnownTimezone(): String = "UTC"
        override suspend fun setLastKnownTimezone(zoneId: String) {}
        override suspend fun getLastReconciledDate(): String = "2026-12-14"
        override suspend fun setLastReconciledDate(dateKey: String) {}
        override suspend fun resetToDefaults() {}
    }
}
