package com.scrollguard.android.ui.profile

import com.scrollguard.core.domain.model.DailyUsageSummary
import com.scrollguard.core.domain.model.LifetimeUsageSummary
import com.scrollguard.core.domain.model.RecordEventResult
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.model.StreakRecord
import com.scrollguard.core.domain.model.UsageRecord
import com.scrollguard.core.domain.model.WellbeingMilestone
import com.scrollguard.core.domain.repository.UsageRepository
import com.scrollguard.core.domain.usecase.GetProfileMilestonesUseCase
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val streakFlow = MutableStateFlow(StreakRecord())
    private val lifetimeSummaryFlow = MutableStateFlow(LifetimeUsageSummary())

    private lateinit var fakeUsageRepository: FakeUsageRepository
    private lateinit var getProfileMilestonesUseCase: GetProfileMilestonesUseCase
    private lateinit var viewModel: ProfileViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeUsageRepository = FakeUsageRepository(streakFlow, lifetimeSummaryFlow)
        getProfileMilestonesUseCase = GetProfileMilestonesUseCase()
        viewModel = ProfileViewModel(fakeUsageRepository, getProfileMilestonesUseCase)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialState_emptyHistory_calculatesZeroMetricsAndLockedMilestones() = runTest(testDispatcher) {
        val collectJob = launch(UnconfinedTestDispatcher()) {
            viewModel.uiState.collect()
        }

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(0, state.totalAvoidedVideos)
        assertEquals(0, state.totalWatchedVideos)
        assertEquals(0.0, state.averageDailyWatched, 0.001)
        assertEquals(0L, state.reclaimedTime.estimatedSecondsSaved)
        assertEquals(6, state.milestones.size)
        assertTrue(state.milestones.all { !it.isUnlocked })
        assertFalse(state.hasAnyHistory)

        collectJob.cancel()
    }

    @Test
    fun populatedHistory_calculatesAccurateTotalsAveragesAndReclaimedTime() = runTest(testDispatcher) {
        val collectJob = launch(UnconfinedTestDispatcher()) {
            viewModel.uiState.collect()
        }

        streakFlow.value = StreakRecord(currentStreakDays = 4, bestStreakDays = 7)
        lifetimeSummaryFlow.value = LifetimeUsageSummary(
            totalWatched = 90,
            totalAvoided = 20,
            recordedDaysCount = 3
        )

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(4, state.streak.currentStreakDays)
        assertEquals(7, state.streak.bestStreakDays)
        assertEquals(20, state.totalAvoidedVideos) // 5 + 10 + 5
        assertEquals(90, state.totalWatchedVideos) // 20 + 30 + 40
        assertEquals(30.0, state.averageDailyWatched, 0.001) // 90 / 3
        assertEquals(20L * 35L, state.reclaimedTime.estimatedSecondsSaved) // 700s
        assertTrue(state.hasAnyHistory)

        // Milestones check
        val firstShield = state.milestones.first { it.id == WellbeingMilestone.ID_FIRST_SHIELD }
        assertTrue(firstShield.isUnlocked)
        val threeDay = state.milestones.first { it.id == WellbeingMilestone.ID_THREE_DAY_STREAK }
        assertTrue(threeDay.isUnlocked)
        val weekWarrior = state.milestones.first { it.id == WellbeingMilestone.ID_WEEK_WARRIOR }
        assertTrue(weekWarrior.isUnlocked) // bestStreak is 7

        collectJob.cancel()
    }

    @Test
    fun openAndDismissClearHistoryDialog_updatesState() = runTest(testDispatcher) {
        val collectJob = launch(UnconfinedTestDispatcher()) {
            viewModel.uiState.collect()
        }

        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isClearHistoryDialogOpen)

        viewModel.onOpenClearHistoryDialog()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isClearHistoryDialogOpen)

        viewModel.onDismissClearHistoryDialog()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isClearHistoryDialogOpen)

        collectJob.cancel()
    }

    @Test
    fun confirmClearHistory_invokesRepositoryClearAllHistoryAndResetsState() = runTest(testDispatcher) {
        val collectJob = launch(UnconfinedTestDispatcher()) {
            viewModel.uiState.collect()
        }

        streakFlow.value = StreakRecord(currentStreakDays = 5, bestStreakDays = 5)
        lifetimeSummaryFlow.value = LifetimeUsageSummary(
            totalWatched = 50,
            totalAvoided = 12,
            recordedDaysCount = 1
        )

        advanceUntilIdle()
        viewModel.onOpenClearHistoryDialog()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isClearHistoryDialogOpen)

        viewModel.onConfirmClearHistory()
        advanceUntilIdle()

        assertTrue(fakeUsageRepository.clearAllHistoryCalled)
        assertFalse(viewModel.uiState.value.isClearHistoryDialogOpen)
        assertFalse(viewModel.uiState.value.isClearing)

        // After clearing, repository flows emit empty values
        assertEquals(0, viewModel.uiState.value.totalAvoidedVideos)
        assertEquals(0, viewModel.uiState.value.totalWatchedVideos)
        assertEquals(0, viewModel.uiState.value.streak.currentStreakDays)

        collectJob.cancel()
    }

    @Test
    fun lifetimeQuery_handlesMultiYearAggregatesBeyond365Days() = runTest(testDispatcher) {
        val collectJob = launch(UnconfinedTestDispatcher()) {
            viewModel.uiState.collect()
        }

        streakFlow.value = StreakRecord(currentStreakDays = 500, bestStreakDays = 500)
        lifetimeSummaryFlow.value = LifetimeUsageSummary(
            totalWatched = 15000,
            totalAvoided = 3500,
            recordedDaysCount = 450 // Over 365 days of retained records!
        )

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(3500, state.totalAvoidedVideos)
        assertEquals(15000, state.totalWatchedVideos)
        assertEquals(15000.0 / 450.0, state.averageDailyWatched, 0.001)
        assertEquals(3500L * 35L, state.reclaimedTime.estimatedSecondsSaved)
        assertTrue(state.hasAnyHistory)

        collectJob.cancel()
    }

    private class FakeUsageRepository(
        private val streakFlow: MutableStateFlow<StreakRecord>,
        private val lifetimeSummaryFlow: MutableStateFlow<LifetimeUsageSummary>
    ) : UsageRepository {

        var clearAllHistoryCalled = false

        override suspend fun recordView(app: ShortVideoApp, eventId: String, timestamp: Long): RecordEventResult {
            throw UnsupportedOperationException()
        }

        override fun observeDailyUsage(dateKey: String): Flow<DailyUsageSummary> {
            throw UnsupportedOperationException()
        }

        override suspend fun getDailyUsage(dateKey: String): DailyUsageSummary {
            throw UnsupportedOperationException()
        }

        override fun observeRecentDailyUsage(limitDays: Int): Flow<List<DailyUsageSummary>> = kotlinx.coroutines.flow.emptyFlow()

        override suspend fun getRecentDailyUsage(limitDays: Int): List<DailyUsageSummary> = emptyList()

        override fun observeLifetimeSummary(): Flow<LifetimeUsageSummary> = lifetimeSummaryFlow

        override suspend fun getLifetimeSummary(): LifetimeUsageSummary = lifetimeSummaryFlow.value

        override fun observeEvents(dateKey: String): Flow<List<UsageRecord>> {
            throw UnsupportedOperationException()
        }

        override suspend fun rebuildDailyStats(dateKey: String) {}

        override suspend fun purgeEventsOlderThan(cutoffTimestamp: Long): Int = 0

        override suspend fun clearAllHistory() {
            clearAllHistoryCalled = true
            streakFlow.value = StreakRecord()
            lifetimeSummaryFlow.value = LifetimeUsageSummary()
        }

        override fun observeStreak(): Flow<StreakRecord> = streakFlow

        override suspend fun getStreak(): StreakRecord = streakFlow.value

        override suspend fun updateStreak(streak: StreakRecord) {
            streakFlow.value = streak
        }
    }
}
