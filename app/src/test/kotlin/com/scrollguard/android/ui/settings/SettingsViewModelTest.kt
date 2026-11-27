package com.scrollguard.android.ui.settings

import com.scrollguard.core.domain.model.AccessibilityServiceState
import com.scrollguard.core.domain.model.DailyUsageSummary
import com.scrollguard.core.domain.model.LifetimeUsageSummary
import com.scrollguard.core.domain.model.RecordEventResult
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.model.StreakRecord
import com.scrollguard.core.domain.model.UsageLimit
import com.scrollguard.core.domain.model.UsageRecord
import com.scrollguard.core.domain.repository.AccessibilityStateRepository
import com.scrollguard.core.domain.repository.ConsentRepository
import com.scrollguard.core.domain.repository.DiagnosticDevModeRepository
import com.scrollguard.core.domain.repository.PreferencesRepository
import com.scrollguard.core.domain.repository.UsageRepository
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
class SettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val limitsFlow = MutableStateFlow(UsageLimit())
    private val serviceStateFlow = MutableStateFlow<AccessibilityServiceState>(AccessibilityServiceState.DisabledInSettings)
    private val consentFlow = MutableStateFlow(true)
    private val devModeFlow = MutableStateFlow(false)

    private lateinit var fakePreferencesRepository: FakePreferencesRepository
    private lateinit var fakeUsageRepository: FakeUsageRepository
    private lateinit var fakeAccessibilityStateRepository: FakeAccessibilityStateRepository
    private lateinit var fakeConsentRepository: FakeConsentRepository
    private lateinit var fakeDevModeRepository: FakeDiagnosticDevModeRepository
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        fakePreferencesRepository = FakePreferencesRepository(limitsFlow)
        fakeUsageRepository = FakeUsageRepository()
        fakeAccessibilityStateRepository = FakeAccessibilityStateRepository(serviceStateFlow)
        fakeConsentRepository = FakeConsentRepository(consentFlow)
        fakeDevModeRepository = FakeDiagnosticDevModeRepository(devModeFlow)

        viewModel = SettingsViewModel(
            preferencesRepository = fakePreferencesRepository,
            usageRepository = fakeUsageRepository,
            accessibilityStateRepository = fakeAccessibilityStateRepository,
            consentRepository = fakeConsentRepository,
            devModeRepository = fakeDevModeRepository
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialState_loadsAllPreferencesAndServiceState() = runTest(testDispatcher) {
        val collectJob = launch(UnconfinedTestDispatcher()) {
            viewModel.uiState.collect()
        }

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(UsageLimit.DEFAULT_INSTAGRAM_LIMIT, state.limits.instagramLimit)
        assertEquals(UsageLimit.DEFAULT_YOUTUBE_LIMIT, state.limits.youtubeLimit)
        assertEquals(UsageLimit.DEFAULT_FACEBOOK_LIMIT, state.limits.facebookLimit)
        assertFalse(state.limits.globalLimitEnabled)
        assertEquals(AccessibilityServiceState.DisabledInSettings, state.serviceState)
        assertTrue(state.isConsentGranted)
        assertFalse(state.isDevModeEnabled)
        assertFalse(state.isClearHistoryDialogOpen)
        assertFalse(state.isResetLimitsDialogOpen)
        assertNull(state.feedbackMessage)

        collectJob.cancel()
    }

    @Test
    fun updateAppLimit_updatesSpecificAppLimitInRepository() = runTest(testDispatcher) {
        val collectJob = launch(UnconfinedTestDispatcher()) {
            viewModel.uiState.collect()
        }

        viewModel.onUpdateAppLimit(ShortVideoApp.INSTAGRAM, 120)
        advanceUntilIdle()

        assertEquals(120, viewModel.uiState.value.limits.instagramLimit)
        assertEquals(UsageLimit.DEFAULT_YOUTUBE_LIMIT, viewModel.uiState.value.limits.youtubeLimit)

        viewModel.onUpdateAppLimit(ShortVideoApp.YOUTUBE, 90)
        advanceUntilIdle()

        assertEquals(90, viewModel.uiState.value.limits.youtubeLimit)

        viewModel.onUpdateAppLimit(ShortVideoApp.FACEBOOK, 40)
        advanceUntilIdle()

        assertEquals(40, viewModel.uiState.value.limits.facebookLimit)

        collectJob.cancel()
    }

    @Test
    fun updateGlobalLimit_updatesGlobalLimitInRepository() = runTest(testDispatcher) {
        val collectJob = launch(UnconfinedTestDispatcher()) {
            viewModel.uiState.collect()
        }

        viewModel.onUpdateGlobalLimit(enabled = true, limit = 250)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.limits.globalLimitEnabled)
        assertEquals(250, viewModel.uiState.value.limits.globalLimitCount)

        collectJob.cancel()
    }

    @Test
    fun toggleDevMode_updatesDevModeInRepository() = runTest(testDispatcher) {
        val collectJob = launch(UnconfinedTestDispatcher()) {
            viewModel.uiState.collect()
        }

        viewModel.onToggleDiagnosticDevMode(true)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isDevModeEnabled)

        viewModel.onToggleDiagnosticDevMode(false)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isDevModeEnabled)

        collectJob.cancel()
    }

    @Test
    fun clearHistoryFlow_opensDialog_confirmsAndCallsRepositoryClearAllHistory() = runTest(testDispatcher) {
        val collectJob = launch(UnconfinedTestDispatcher()) {
            viewModel.uiState.collect()
        }

        viewModel.onOpenClearHistoryDialog()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isClearHistoryDialogOpen)

        viewModel.onDismissClearHistoryDialog()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isClearHistoryDialogOpen)

        viewModel.onOpenClearHistoryDialog()
        advanceUntilIdle()
        viewModel.onConfirmClearHistory()
        advanceUntilIdle()

        assertTrue(fakeUsageRepository.clearAllHistoryCalled)
        assertFalse(viewModel.uiState.value.isClearHistoryDialogOpen)
        assertFalse(viewModel.uiState.value.isClearingHistory)
        assertNotNull(viewModel.uiState.value.feedbackMessage)

        viewModel.onClearFeedbackMessage()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.feedbackMessage)

        collectJob.cancel()
    }

    @Test
    fun resetLimitsFlow_opensDialog_confirmsAndCallsResetLimitsToDefaults() = runTest(testDispatcher) {
        val collectJob = launch(UnconfinedTestDispatcher()) {
            viewModel.uiState.collect()
        }

        viewModel.onUpdateAppLimit(ShortVideoApp.INSTAGRAM, 200)
        advanceUntilIdle()
        assertEquals(200, viewModel.uiState.value.limits.instagramLimit)

        viewModel.onOpenResetLimitsDialog()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isResetLimitsDialogOpen)

        viewModel.onDismissResetLimitsDialog()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isResetLimitsDialogOpen)

        viewModel.onOpenResetLimitsDialog()
        advanceUntilIdle()
        viewModel.onConfirmResetLimits()
        advanceUntilIdle()

        assertTrue(fakePreferencesRepository.resetLimitsCalled)
        assertEquals(UsageLimit.DEFAULT_INSTAGRAM_LIMIT, viewModel.uiState.value.limits.instagramLimit)
        assertFalse(viewModel.uiState.value.isResetLimitsDialogOpen)
        assertNotNull(viewModel.uiState.value.feedbackMessage)

        collectJob.cancel()
    }

    private class FakePreferencesRepository(
        private val limitsFlow: MutableStateFlow<UsageLimit>
    ) : PreferencesRepository {

        var resetLimitsCalled = false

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

        override suspend fun getLastReconciledDate(): String = ""

        override suspend fun setLastReconciledDate(dateKey: String) {}

        override suspend fun resetToDefaults() {
            limitsFlow.value = UsageLimit()
        }

        override suspend fun resetLimitsToDefaults() {
            resetLimitsCalled = true
            limitsFlow.value = UsageLimit()
        }

        override fun observeOnboardingCompleted(): Flow<Boolean> = kotlinx.coroutines.flow.flowOf(true)

        override suspend fun isOnboardingCompleted(): Boolean = true

        override suspend fun setOnboardingCompleted(completed: Boolean) {}
    }

    private class FakeUsageRepository : UsageRepository {

        var clearAllHistoryCalled = false

        override suspend fun recordView(app: ShortVideoApp, eventId: String, timestamp: Long): RecordEventResult {
            throw UnsupportedOperationException()
        }

        override fun observeDailyUsage(dateKey: String): Flow<DailyUsageSummary> = kotlinx.coroutines.flow.emptyFlow()

        override suspend fun getDailyUsage(dateKey: String): DailyUsageSummary = DailyUsageSummary(dateKey = dateKey)

        override fun observeRecentDailyUsage(limitDays: Int): Flow<List<DailyUsageSummary>> = kotlinx.coroutines.flow.emptyFlow()

        override suspend fun getRecentDailyUsage(limitDays: Int): List<DailyUsageSummary> = emptyList()

        override fun observeLifetimeSummary(): Flow<LifetimeUsageSummary> = kotlinx.coroutines.flow.flowOf(LifetimeUsageSummary())

        override suspend fun getLifetimeSummary(): LifetimeUsageSummary = LifetimeUsageSummary()

        override fun observeEvents(dateKey: String): Flow<List<UsageRecord>> = kotlinx.coroutines.flow.emptyFlow()

        override suspend fun rebuildDailyStats(dateKey: String) {}

        override suspend fun purgeEventsOlderThan(cutoffTimestamp: Long): Int = 0

        override suspend fun clearAllHistory() {
            clearAllHistoryCalled = true
        }

        override fun observeStreak(): Flow<StreakRecord> = kotlinx.coroutines.flow.emptyFlow()

        override suspend fun getStreak(): StreakRecord = StreakRecord()

        override suspend fun updateStreak(streak: StreakRecord) {}
    }

    private class FakeAccessibilityStateRepository(
        private val stateFlow: MutableStateFlow<AccessibilityServiceState>
    ) : AccessibilityStateRepository {
        override fun observeServiceState(): Flow<AccessibilityServiceState> = stateFlow
        override suspend fun getServiceState(): AccessibilityServiceState = stateFlow.value
        override fun updateConnectionState(isConnected: Boolean) {}
    }

    private class FakeConsentRepository(
        private val consentFlow: MutableStateFlow<Boolean>
    ) : ConsentRepository {
        override fun observeConsentState(): Flow<Boolean> = consentFlow
        override suspend fun isConsentGranted(): Boolean = consentFlow.value
        override suspend fun grantConsent(timestamp: Long) { consentFlow.value = true }
        override suspend fun revokeConsent() { consentFlow.value = false }
    }

    private class FakeDiagnosticDevModeRepository(
        private val devModeFlow: MutableStateFlow<Boolean>
    ) : DiagnosticDevModeRepository {
        override val isDevModeEnabled: Flow<Boolean> = devModeFlow
        override suspend fun setDevModeEnabled(enabled: Boolean) { devModeFlow.value = enabled }
    }
}
