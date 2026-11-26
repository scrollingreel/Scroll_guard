package com.scrollguard.android.ui.dashboard

import com.scrollguard.android.detector.DetectorHealthManager
import com.scrollguard.core.domain.model.AccessibilityServiceState
import com.scrollguard.core.domain.model.DailyUsageSummary
import com.scrollguard.core.domain.model.DetectorHealth
import com.scrollguard.core.domain.model.RecordEventResult
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.model.StreakRecord
import com.scrollguard.core.domain.model.UsageLimit
import com.scrollguard.core.domain.model.UsageRecord
import com.scrollguard.core.domain.repository.AccessibilityStateRepository
import com.scrollguard.core.domain.repository.DiagnosticDevModeRepository
import com.scrollguard.core.domain.repository.PreferencesRepository
import com.scrollguard.core.domain.repository.UsageRepository
import com.scrollguard.core.domain.time.TimeProvider
import com.scrollguard.core.domain.usecase.GetUsageStatsUseCase
import com.scrollguard.core.domain.usecase.SetGlobalLimitUseCase
import com.scrollguard.core.domain.usecase.UpdateAppLimitUseCase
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

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val todayFlow = MutableStateFlow(DailyUsageSummary(dateKey = "2026-11-26"))
    private val limitsFlow = MutableStateFlow(UsageLimit())
    private val streakFlow = MutableStateFlow(StreakRecord())
    private val serviceStateFlow = MutableStateFlow<AccessibilityServiceState>(AccessibilityServiceState.DisabledInSettings)
    private val devModeFlow = MutableStateFlow(false)

    private lateinit var fakeUsageRepository: FakeUsageRepository
    private lateinit var fakePreferencesRepository: FakePreferencesRepository
    private lateinit var fakeAccessibilityStateRepository: FakeAccessibilityStateRepository
    private lateinit var fakeDevModeRepository: FakeDiagnosticDevModeRepository
    private lateinit var healthManager: DetectorHealthManager
    private lateinit var timeProvider: FakeTimeProvider
    private lateinit var viewModel: DashboardViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        fakeUsageRepository = FakeUsageRepository(todayFlow, streakFlow)
        fakePreferencesRepository = FakePreferencesRepository(limitsFlow)
        fakeAccessibilityStateRepository = FakeAccessibilityStateRepository(serviceStateFlow)
        fakeDevModeRepository = FakeDiagnosticDevModeRepository(devModeFlow)
        healthManager = DetectorHealthManager()
        timeProvider = FakeTimeProvider("2026-11-26")

        val getUsageStatsUseCase = GetUsageStatsUseCase(fakeUsageRepository, timeProvider)
        val updateAppLimitUseCase = UpdateAppLimitUseCase(fakePreferencesRepository)
        val setGlobalLimitUseCase = SetGlobalLimitUseCase(fakePreferencesRepository)

        viewModel = DashboardViewModel(
            getUsageStatsUseCase = getUsageStatsUseCase,
            preferencesRepository = fakePreferencesRepository,
            usageRepository = fakeUsageRepository,
            accessibilityStateRepository = fakeAccessibilityStateRepository,
            diagnosticDevModeRepository = fakeDevModeRepository,
            detectorHealthManager = healthManager,
            updateAppLimitUseCase = updateAppLimitUseCase,
            setGlobalLimitUseCase = setGlobalLimitUseCase,
            timeProvider = timeProvider
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialStateEmitsDefaultValues() = runTest(testDispatcher) {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(0, state.totalWatched)
        assertEquals(0, state.reclaimedTime.avoidedVideosCount)
        assertEquals(0, state.streak.currentStreakDays)
        assertEquals(AccessibilityServiceState.DisabledInSettings, state.serviceState)
        assertFalse(state.isAnyLimitExceeded)
        assertEquals(1.0f, (state.remainingAllowance.toFloat() / state.effectiveTargetLimit), 0.01f)

        collectJob.cancel()
    }

    @Test
    fun reactiveDailyUsageIncrementUpdatesTotalsAndAllowance() = runTest(testDispatcher) {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        advanceUntilIdle()

        todayFlow.value = DailyUsageSummary(
            dateKey = "2026-11-26",
            instagramCount = 20,
            youtubeCount = 15,
            facebookCount = 5,
            totalCount = 40,
            blockedAttempts = 2
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(40, state.totalWatched)
        assertEquals(20, state.todaySummary.instagramCount)
        assertEquals(15, state.todaySummary.youtubeCount)
        assertEquals(5, state.todaySummary.facebookCount)
        assertEquals(2, state.reclaimedTime.avoidedVideosCount)
        assertEquals(70, state.reclaimedTime.estimatedSecondsSaved)
        assertEquals("1m", state.reclaimedTime.formattedTimeSaved)

        collectJob.cancel()
    }

    @Test
    fun limitExceededCalculatesCorrectlyForPerAppAndGlobal() = runTest(testDispatcher) {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        advanceUntilIdle()

        // Below limit
        todayFlow.value = DailyUsageSummary(
            dateKey = "2026-11-26",
            instagramCount = 99,
            totalCount = 99
        )
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isAnyLimitExceeded)

        // Hit Instagram limit (default 100)
        todayFlow.value = DailyUsageSummary(
            dateKey = "2026-11-26",
            instagramCount = 100,
            totalCount = 100
        )
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isAnyLimitExceeded)

        // Switch to global limit (e.g. 50 enabled)
        limitsFlow.value = UsageLimit(
            globalLimitEnabled = true,
            globalLimitCount = 50
        )
        todayFlow.value = DailyUsageSummary(
            dateKey = "2026-11-26",
            instagramCount = 20,
            youtubeCount = 20,
            facebookCount = 10,
            totalCount = 50
        )
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isAnyLimitExceeded)
        assertEquals(0, viewModel.uiState.value.remainingAllowance)

        collectJob.cancel()
    }

    @Test
    fun openAndDismissQuickLimitDialog() = runTest(testDispatcher) {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.quickLimitDialogState.collect()
        }
        advanceUntilIdle()
        assertNull(viewModel.quickLimitDialogState.value)

        viewModel.onOpenLimitAdjustment(ShortVideoApp.INSTAGRAM)
        advanceUntilIdle()

        val dialogState = viewModel.quickLimitDialogState.value
        assertNotNull(dialogState)
        assertEquals(ShortVideoApp.INSTAGRAM, dialogState?.app)
        assertEquals(100, dialogState?.currentLimit)

        viewModel.onDismissLimitAdjustment()
        advanceUntilIdle()
        assertNull(viewModel.quickLimitDialogState.value)

        collectJob.cancel()
    }

    @Test
    fun saveLimitUpdatesPreferencesAndDismissesDialog() = runTest(testDispatcher) {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        advanceUntilIdle()

        viewModel.onOpenLimitAdjustment(ShortVideoApp.YOUTUBE)
        advanceUntilIdle()
        assertNotNull(viewModel.quickLimitDialogState.value)

        viewModel.onSaveLimit(ShortVideoApp.YOUTUBE, 60)
        advanceUntilIdle()

        assertNull(viewModel.quickLimitDialogState.value)
        assertEquals(60, fakePreferencesRepository.getLimits().youtubeLimit)

        collectJob.cancel()
    }

    @Test
    fun saveLimitCoercesToValidBounds() = runTest(testDispatcher) {
        // Minimum boundary test
        viewModel.onSaveLimit(ShortVideoApp.FACEBOOK, 1)
        advanceUntilIdle()
        assertEquals(DashboardViewModel.MIN_LIMIT, fakePreferencesRepository.getLimits().facebookLimit)

        // Maximum boundary test
        viewModel.onSaveLimit(ShortVideoApp.FACEBOOK, 1000)
        advanceUntilIdle()
        assertEquals(DashboardViewModel.MAX_LIMIT, fakePreferencesRepository.getLimits().facebookLimit)
    }

    @Test
    fun serviceStateChangesReflectReactively() = runTest(testDispatcher) {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        advanceUntilIdle()
        assertEquals(AccessibilityServiceState.DisabledInSettings, viewModel.uiState.value.serviceState)

        serviceStateFlow.value = AccessibilityServiceState.Connected
        advanceUntilIdle()
        assertEquals(AccessibilityServiceState.Connected, viewModel.uiState.value.serviceState)

        serviceStateFlow.value = AccessibilityServiceState.Disconnected
        advanceUntilIdle()
        assertEquals(AccessibilityServiceState.Disconnected, viewModel.uiState.value.serviceState)

        collectJob.cancel()
    }

    // --- Fakes ---

    private class FakeUsageRepository(
        private val todayFlow: MutableStateFlow<DailyUsageSummary>,
        private val streakFlow: MutableStateFlow<StreakRecord>
    ) : UsageRepository {
        override suspend fun recordView(app: ShortVideoApp, eventId: String, timestamp: Long): RecordEventResult {
            return RecordEventResult.Duplicate(com.scrollguard.core.domain.model.QuotaState.evaluate(app, 1, 100, 1, UsageLimit()))
        }
        override fun observeDailyUsage(dateKey: String): Flow<DailyUsageSummary> = todayFlow
        override suspend fun getDailyUsage(dateKey: String): DailyUsageSummary = todayFlow.value
        override fun observeEvents(dateKey: String): Flow<List<UsageRecord>> = MutableStateFlow(emptyList())
        override suspend fun rebuildDailyStats(dateKey: String) {}
        override suspend fun purgeEventsOlderThan(cutoffTimestamp: Long): Int = 0
        override suspend fun clearAllHistory() {}
        override fun observeStreak(): Flow<StreakRecord> = streakFlow
        override suspend fun getStreak(): StreakRecord = streakFlow.value
        override suspend fun updateStreak(streak: StreakRecord) { streakFlow.value = streak }
    }

    private class FakePreferencesRepository(
        private val limitsFlow: MutableStateFlow<UsageLimit>
    ) : PreferencesRepository {
        override fun observeLimits(): Flow<UsageLimit> = limitsFlow
        override suspend fun getLimits(): UsageLimit = limitsFlow.value
        override suspend fun setAppLimit(app: ShortVideoApp, limit: Int) {
            val current = limitsFlow.value
            limitsFlow.value = when (app) {
                ShortVideoApp.INSTAGRAM -> current.copy(instagramLimit = limit)
                ShortVideoApp.YOUTUBE -> current.copy(youtubeLimit = limit)
                ShortVideoApp.FACEBOOK -> current.copy(facebookLimit = limit)
            }
        }
        override suspend fun setGlobalLimit(enabled: Boolean, limit: Int) {
            limitsFlow.value = limitsFlow.value.copy(globalLimitEnabled = enabled, globalLimitCount = limit)
        }
        override suspend fun getLastKnownTimezone(): String = "UTC"
        override suspend fun setLastKnownTimezone(zoneId: String) {}
        override suspend fun getLastReconciledDate(): String = "2026-11-26"
        override suspend fun setLastReconciledDate(dateKey: String) {}
        override suspend fun resetToDefaults() { limitsFlow.value = UsageLimit() }
    }

    private class FakeAccessibilityStateRepository(
        private val stateFlow: MutableStateFlow<AccessibilityServiceState>
    ) : AccessibilityStateRepository {
        override fun observeServiceState(): Flow<AccessibilityServiceState> = stateFlow
        override suspend fun getServiceState(): AccessibilityServiceState = stateFlow.value
        override fun updateConnectionState(isConnected: Boolean) {}
    }

    private class FakeDiagnosticDevModeRepository(
        private val devModeFlow: MutableStateFlow<Boolean>
    ) : DiagnosticDevModeRepository {
        override val isDevModeEnabled: Flow<Boolean> = devModeFlow
        override suspend fun setDevModeEnabled(enabled: Boolean) { devModeFlow.value = enabled }
    }

    private class FakeTimeProvider(private val dateKey: String) : TimeProvider {
        override fun currentTimeMillis(): Long = 1732665600000L
        override fun currentZoneId(): java.time.ZoneId = java.time.ZoneId.of("UTC")
        override fun currentDateKey(): String = dateKey
        override fun dateKeyFor(epochMillis: Long, zoneId: java.time.ZoneId): String = dateKey
        override fun millisUntilNextMidnight(): Long = 3600000L
    }
}
