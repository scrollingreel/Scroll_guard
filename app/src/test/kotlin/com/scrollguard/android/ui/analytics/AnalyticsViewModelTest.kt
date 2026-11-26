package com.scrollguard.android.ui.analytics

import com.scrollguard.core.domain.model.DailyUsageSummary
import com.scrollguard.core.domain.model.RecordEventResult
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.model.StreakRecord
import com.scrollguard.core.domain.model.UsageLimit
import com.scrollguard.core.domain.model.UsageRecord
import com.scrollguard.core.domain.repository.PreferencesRepository
import com.scrollguard.core.domain.repository.UsageRepository
import com.scrollguard.core.domain.time.TimeProvider
import com.scrollguard.core.domain.usecase.GetHistoricalUsageUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class AnalyticsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val recentStatsFlow = MutableStateFlow<List<DailyUsageSummary>>(emptyList())
    private val limitsFlow = MutableStateFlow(UsageLimit())

    private lateinit var fakeUsageRepository: FakeUsageRepository
    private lateinit var fakePreferencesRepository: FakePreferencesRepository
    private lateinit var fakeTimeProvider: FakeTimeProvider
    private lateinit var getHistoricalUsageUseCase: GetHistoricalUsageUseCase
    private lateinit var viewModel: AnalyticsViewModel

    private val fixedToday = "2026-11-27"

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        fakeUsageRepository = FakeUsageRepository(recentStatsFlow)
        fakePreferencesRepository = FakePreferencesRepository(limitsFlow)
        fakeTimeProvider = FakeTimeProvider(fixedToday)

        getHistoricalUsageUseCase = GetHistoricalUsageUseCase(
            usageRepository = fakeUsageRepository,
            timeProvider = fakeTimeProvider
        )

        viewModel = AnalyticsViewModel(
            getHistoricalUsageUseCase = getHistoricalUsageUseCase,
            preferencesRepository = fakePreferencesRepository
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialStateDefaultsToSevenDaysEmpty() = runTest(testDispatcher) {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(AnalyticsTimeRange.LAST_7_DAYS, state.selectedRange)
        assertEquals(7, state.chartData.size)
        assertEquals(0, state.totalWatchedInRange)
        assertEquals(0f, state.dailyAverage, 0.001f)
        assertTrue(state.isEmpty)
        assertNull(state.selectedDay)
        assertNull(state.peakDay)

        collectJob.cancel()
    }

    @Test
    fun populatedDataCalculatesAggregatesCorrectly() = runTest(testDispatcher) {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        advanceUntilIdle()

        recentStatsFlow.value = listOf(
            DailyUsageSummary(
                dateKey = "2026-11-27",
                instagramCount = 30,
                youtubeCount = 20,
                facebookCount = 10,
                totalCount = 60,
                blockedAttempts = 3
            ),
            DailyUsageSummary(
                dateKey = "2026-11-26",
                instagramCount = 50,
                youtubeCount = 30,
                facebookCount = 20,
                totalCount = 100,
                blockedAttempts = 5
            )
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isEmpty)
        assertEquals(160, state.totalWatchedInRange)
        assertEquals(8, state.totalAvoidedInRange)
        assertEquals(160f / 7f, state.dailyAverage, 0.01f)

        assertEquals(80, state.platformBreakdown[ShortVideoApp.INSTAGRAM])
        assertEquals(50, state.platformBreakdown[ShortVideoApp.YOUTUBE])
        assertEquals(30, state.platformBreakdown[ShortVideoApp.FACEBOOK])

        assertNotNull(state.peakDay)
        assertEquals("2026-11-26", state.peakDay?.dateKey)
        assertEquals(100, state.peakDay?.totalCount)

        collectJob.cancel()
    }

    @Test
    fun switchingToThirtyDaysEmitsThirtyItemsAndClearsSelection() = runTest(testDispatcher) {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        advanceUntilIdle()

        // Select a bar in 7-day mode
        val sample = DailyUsageSummary(dateKey = "2026-11-26", totalCount = 10)
        viewModel.onSelectBar(5, sample)
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.selectedDay)

        // Switch to 30 days
        viewModel.onSelectRange(AnalyticsTimeRange.LAST_30_DAYS)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(AnalyticsTimeRange.LAST_30_DAYS, state.selectedRange)
        assertEquals(30, state.chartData.size)
        assertNull(state.selectedDay) // Selection cleared on range switch

        collectJob.cancel()
    }

    @Test
    fun barSelectionToggleAndClear() = runTest(testDispatcher) {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        advanceUntilIdle()

        val day = DailyUsageSummary(dateKey = "2026-11-27", totalCount = 42)

        // Select
        viewModel.onSelectBar(6, day)
        advanceUntilIdle()
        assertEquals(6, viewModel.uiState.value.selectedDayIndex)
        assertEquals(42, viewModel.uiState.value.selectedDay?.totalCount)

        // Tap same bar again toggles off
        viewModel.onSelectBar(6, day)
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.selectedDay)
        assertNull(viewModel.uiState.value.selectedDayIndex)

        // Select and clear explicitly
        viewModel.onSelectBar(3, day)
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.selectedDay)
        viewModel.onClearSelection()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.selectedDay)

        collectJob.cancel()
    }

    // --- Fakes ---

    private class FakeUsageRepository(
        private val statsFlow: MutableStateFlow<List<DailyUsageSummary>>
    ) : UsageRepository {
        override fun observeRecentDailyUsage(limitDays: Int): Flow<List<DailyUsageSummary>> = statsFlow
        override suspend fun getRecentDailyUsage(limitDays: Int): List<DailyUsageSummary> = statsFlow.value

        override suspend fun recordView(app: ShortVideoApp, eventId: String, timestamp: Long): RecordEventResult {
            return RecordEventResult.Duplicate(com.scrollguard.core.domain.model.QuotaState.evaluate(app, 1, 100, 1, UsageLimit()))
        }
        override fun observeDailyUsage(dateKey: String): Flow<DailyUsageSummary> = MutableStateFlow(DailyUsageSummary(dateKey = dateKey))
        override suspend fun getDailyUsage(dateKey: String): DailyUsageSummary = DailyUsageSummary(dateKey = dateKey)
        override fun observeEvents(dateKey: String): Flow<List<UsageRecord>> = MutableStateFlow(emptyList())
        override suspend fun rebuildDailyStats(dateKey: String) {}
        override suspend fun purgeEventsOlderThan(cutoffTimestamp: Long): Int = 0
        override suspend fun clearAllHistory() {}
        override fun observeStreak(): Flow<StreakRecord> = MutableStateFlow(StreakRecord())
        override suspend fun getStreak(): StreakRecord = StreakRecord()
        override suspend fun updateStreak(streak: StreakRecord) {}
    }

    private class FakePreferencesRepository(
        private val limitsFlow: MutableStateFlow<UsageLimit>
    ) : PreferencesRepository {
        override fun observeLimits(): Flow<UsageLimit> = limitsFlow
        override suspend fun getLimits(): UsageLimit = limitsFlow.value
        override suspend fun setAppLimit(app: ShortVideoApp, limit: Int) {}
        override suspend fun setGlobalLimit(enabled: Boolean, limit: Int) {}
        override suspend fun getLastKnownTimezone(): String = "UTC"
        override suspend fun setLastKnownTimezone(zoneId: String) {}
        override suspend fun getLastReconciledDate(): String = "2026-11-27"
        override suspend fun setLastReconciledDate(dateKey: String) {}
        override suspend fun resetToDefaults() {}
    }

    private class FakeTimeProvider(private val dateKey: String) : TimeProvider {
        override fun currentTimeMillis(): Long = 1732665600000L
        override fun currentZoneId(): ZoneId = ZoneId.of("UTC")
        override fun currentDateKey(): String = dateKey
        override fun dateKeyFor(epochMillis: Long, zoneId: ZoneId): String = dateKey
        override fun millisUntilNextMidnight(): Long = 3600000L
    }
}
