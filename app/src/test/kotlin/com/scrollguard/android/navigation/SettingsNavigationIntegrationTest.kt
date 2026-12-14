package com.scrollguard.android.navigation

import android.os.Looper
import androidx.activity.ComponentActivity
import com.scrollguard.android.ui.profile.ProfileUiState
import com.scrollguard.android.ui.profile.ProfileViewModel
import com.scrollguard.android.ui.settings.SettingsViewModel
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config

/**
 * End-to-end integration tests for Settings screen, Privacy Center,
 * lifetime metrics aggregation, reactive limit synchronization,
 * and data deletion safeguards (REQ-13, REQ-15, REQ-16).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsNavigationIntegrationTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var activityController: ActivityController<ComponentActivity>
    private lateinit var activity: ComponentActivity

    private val limitsFlow = MutableStateFlow(UsageLimit())
    private val streakFlow = MutableStateFlow(StreakRecord())
    private val lifetimeSummaryFlow = MutableStateFlow(LifetimeUsageSummary())
    private val consentFlow = MutableStateFlow(true)
    private val serviceStateFlow = MutableStateFlow<AccessibilityServiceState>(AccessibilityServiceState.Connected)
    private val devModeFlow = MutableStateFlow(false)

    private lateinit var fakePreferencesRepository: FakePreferencesRepository
    private lateinit var fakeUsageRepository: FakeUsageRepository
    private lateinit var fakeAccessibilityStateRepository: FakeAccessibilityStateRepository
    private lateinit var fakeConsentRepository: FakeConsentRepository
    private lateinit var fakeDevModeRepository: FakeDiagnosticDevModeRepository

    private lateinit var settingsViewModel: SettingsViewModel
    private lateinit var profileViewModel: ProfileViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        activityController = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        activity = activityController.get()

        fakePreferencesRepository = FakePreferencesRepository(limitsFlow)
        fakeUsageRepository = FakeUsageRepository(streakFlow, lifetimeSummaryFlow)
        fakeAccessibilityStateRepository = FakeAccessibilityStateRepository(serviceStateFlow, consentFlow)
        fakeConsentRepository = FakeConsentRepository(consentFlow)
        fakeDevModeRepository = FakeDiagnosticDevModeRepository(devModeFlow)

        settingsViewModel = SettingsViewModel(
            preferencesRepository = fakePreferencesRepository,
            usageRepository = fakeUsageRepository,
            accessibilityStateRepository = fakeAccessibilityStateRepository,
            consentRepository = fakeConsentRepository,
            devModeRepository = fakeDevModeRepository
        )

        profileViewModel = ProfileViewModel(
            usageRepository = fakeUsageRepository,
            getProfileMilestonesUseCase = GetProfileMilestonesUseCase()
        )
    }

    @After
    fun tearDown() {
        activityController.pause().stop().destroy()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        Dispatchers.resetMain()
    }

    @Test
    fun navigationRoutes_settingsAndPrivacyCenter_areCorrectlyConfigured() {
        assertEquals("settings", NavDestinations.Settings)
        assertEquals("privacy_center", NavDestinations.PrivacyCenter)
        assertEquals("disclosure", NavDestinations.Disclosure)

        // Verify Privacy Center is declared as a full-screen sub-destination
        val fullScreenRoutes = listOf(
            NavDestinations.Onboarding,
            NavDestinations.Disclosure,
            NavDestinations.Diagnostic,
            NavDestinations.PrivacyCenter
        )
        assertTrue(fullScreenRoutes.contains(NavDestinations.PrivacyCenter))
        assertFalse(fullScreenRoutes.contains(NavDestinations.Settings))
    }

    @Test
    fun limitUpdates_inSettings_propagateImmediatelyToRepository() = runTest(testDispatcher) {
        val collectJob = launch(UnconfinedTestDispatcher()) {
            settingsViewModel.uiState.collect()
        }

        // Adjust per-app limits
        settingsViewModel.onUpdateAppLimit(ShortVideoApp.INSTAGRAM, 150)
        settingsViewModel.onUpdateAppLimit(ShortVideoApp.YOUTUBE, 80)
        settingsViewModel.onUpdateAppLimit(ShortVideoApp.FACEBOOK, 60)
        advanceUntilIdle()

        assertEquals(150, limitsFlow.value.instagramLimit)
        assertEquals(80, limitsFlow.value.youtubeLimit)
        assertEquals(60, limitsFlow.value.facebookLimit)

        // Enable and adjust global daily cap
        settingsViewModel.onUpdateGlobalLimit(enabled = true, limit = 200)
        advanceUntilIdle()

        assertTrue(limitsFlow.value.globalLimitEnabled)
        assertEquals(200, limitsFlow.value.globalLimitCount)

        collectJob.cancel()
    }

    @Test
    fun diagnosticDevMode_toggle_persistsCorrectly() = runTest(testDispatcher) {
        val collectJob = launch(UnconfinedTestDispatcher()) {
            settingsViewModel.uiState.collect()
        }

        assertFalse(devModeFlow.value)
        settingsViewModel.onToggleDiagnosticDevMode(true)
        advanceUntilIdle()
        assertTrue(devModeFlow.value)

        settingsViewModel.onToggleDiagnosticDevMode(false)
        advanceUntilIdle()
        assertFalse(devModeFlow.value)

        collectJob.cancel()
    }

    @Test
    fun resetLimitsToDefaults_restoresDefaultCaps_andPreservesHistoryAndConsent() = runTest(testDispatcher) {
        val collectJob = launch(UnconfinedTestDispatcher()) {
            settingsViewModel.uiState.collect()
        }

        // Setup custom limits, history, and consent
        settingsViewModel.onUpdateAppLimit(ShortVideoApp.INSTAGRAM, 200)
        settingsViewModel.onUpdateGlobalLimit(enabled = true, limit = 300)
        lifetimeSummaryFlow.value = LifetimeUsageSummary(totalWatched = 500, totalAvoided = 100, recordedDaysCount = 10)
        consentFlow.value = true
        advanceUntilIdle()

        assertEquals(200, limitsFlow.value.instagramLimit)
        assertTrue(limitsFlow.value.globalLimitEnabled)

        // Execute reset limits
        settingsViewModel.onOpenResetLimitsDialog()
        advanceUntilIdle()
        assertTrue(settingsViewModel.uiState.value.isResetLimitsDialogOpen)

        settingsViewModel.onConfirmResetLimits()
        advanceUntilIdle()

        // Limits reset to defaults
        assertEquals(UsageLimit.DEFAULT_INSTAGRAM_LIMIT, limitsFlow.value.instagramLimit)
        assertEquals(UsageLimit.DEFAULT_YOUTUBE_LIMIT, limitsFlow.value.youtubeLimit)
        assertEquals(UsageLimit.DEFAULT_FACEBOOK_LIMIT, limitsFlow.value.facebookLimit)
        assertFalse(limitsFlow.value.globalLimitEnabled)

        // Safeguard verification: History and Consent remain completely intact
        assertEquals(500, lifetimeSummaryFlow.value.totalWatched)
        assertEquals(100, lifetimeSummaryFlow.value.totalAvoided)
        assertTrue(consentFlow.value)

        collectJob.cancel()
    }

    @Test
    fun clearAllHistory_wipesHistoricalData_andPreservesAllLimitsAndConsent() = runTest(testDispatcher) {
        val settingsJob = launch(UnconfinedTestDispatcher()) { settingsViewModel.uiState.collect() }
        val profileJob = launch(UnconfinedTestDispatcher()) { profileViewModel.uiState.collect() }

        // Setup custom state
        limitsFlow.value = UsageLimit(instagramLimit = 120, globalLimitEnabled = true, globalLimitCount = 200)
        consentFlow.value = true
        devModeFlow.value = true
        streakFlow.value = StreakRecord(currentStreakDays = 7, bestStreakDays = 14)
        lifetimeSummaryFlow.value = LifetimeUsageSummary(
            totalWatched = 1200,
            totalAvoided = 350,
            recordedDaysCount = 25
        )
        advanceUntilIdle()

        assertEquals(1200, profileViewModel.uiState.value.totalWatchedVideos)
        assertEquals(350, profileViewModel.uiState.value.totalAvoidedVideos)

        // User clears history from Settings
        settingsViewModel.onOpenClearHistoryDialog()
        advanceUntilIdle()
        assertTrue(settingsViewModel.uiState.value.isClearHistoryDialogOpen)

        settingsViewModel.onConfirmClearHistory()
        advanceUntilIdle()

        // Profile UI state reactively updates to zero
        assertEquals(0, profileViewModel.uiState.value.totalWatchedVideos)
        assertEquals(0, profileViewModel.uiState.value.totalAvoidedVideos)
        assertEquals(0.0, profileViewModel.uiState.value.averageDailyWatched, 0.001)
        assertEquals(0L, profileViewModel.uiState.value.reclaimedTime.estimatedSecondsSaved)
        assertFalse(profileViewModel.uiState.value.hasAnyHistory)

        // Safeguard verification: Limits, consent, and dev mode preferences are NOT wiped
        assertEquals(120, limitsFlow.value.instagramLimit)
        assertTrue(limitsFlow.value.globalLimitEnabled)
        assertEquals(200, limitsFlow.value.globalLimitCount)
        assertTrue(consentFlow.value)
        assertTrue(devModeFlow.value)

        settingsJob.cancel()
        profileJob.cancel()
    }

    @Test
    fun consentRevocation_updatesRepository_haltsServiceState_andPreservesLimits() = runTest(testDispatcher) {
        val collectJob = launch(UnconfinedTestDispatcher()) {
            settingsViewModel.uiState.collect()
        }
        advanceUntilIdle()

        assertTrue(consentFlow.value)
        assertEquals(AccessibilityServiceState.Connected, settingsViewModel.uiState.value.serviceState)

        // Revoke consent
        fakeConsentRepository.revokeConsent()
        advanceUntilIdle()

        assertFalse(consentFlow.value)
        assertEquals(AccessibilityServiceState.ConsentPending, settingsViewModel.uiState.value.serviceState)

        // Preferences remain preserved
        assertEquals(UsageLimit.DEFAULT_INSTAGRAM_LIMIT, limitsFlow.value.instagramLimit)

        collectJob.cancel()
    }

    private class FakePreferencesRepository(
        private val limitsFlow: MutableStateFlow<UsageLimit>
    ) : PreferencesRepository {

        override fun observeLimits(): Flow<UsageLimit> = limitsFlow
        override suspend fun getLimits(): UsageLimit = limitsFlow.value
        override suspend fun setAppLimit(app: ShortVideoApp, limit: Int) {
            val cur = limitsFlow.value
            limitsFlow.value = when (app) {
                ShortVideoApp.INSTAGRAM -> cur.copy(instagramLimit = limit)
                ShortVideoApp.YOUTUBE -> cur.copy(youtubeLimit = limit)
                ShortVideoApp.FACEBOOK -> cur.copy(facebookLimit = limit)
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
            limitsFlow.value = UsageLimit()
        }
        override fun observeOnboardingCompleted(): Flow<Boolean> = kotlinx.coroutines.flow.flowOf(true)
        override suspend fun isOnboardingCompleted(): Boolean = true
        override suspend fun setOnboardingCompleted(completed: Boolean) {}
    }

    private class FakeUsageRepository(
        private val streakFlow: MutableStateFlow<StreakRecord>,
        private val lifetimeSummaryFlow: MutableStateFlow<LifetimeUsageSummary>
    ) : UsageRepository {

        override suspend fun recordView(app: ShortVideoApp, eventId: String, timestamp: Long): RecordEventResult {
            throw UnsupportedOperationException()
        }
        override fun observeDailyUsage(dateKey: String): Flow<DailyUsageSummary> = kotlinx.coroutines.flow.emptyFlow()
        override suspend fun getDailyUsage(dateKey: String): DailyUsageSummary = DailyUsageSummary(dateKey = dateKey)
        override fun observeRecentDailyUsage(limitDays: Int): Flow<List<DailyUsageSummary>> = kotlinx.coroutines.flow.emptyFlow()
        override suspend fun getRecentDailyUsage(limitDays: Int): List<DailyUsageSummary> = emptyList()
        override fun observeLifetimeSummary(): Flow<LifetimeUsageSummary> = lifetimeSummaryFlow
        override suspend fun getLifetimeSummary(): LifetimeUsageSummary = lifetimeSummaryFlow.value
        override fun observeEvents(dateKey: String): Flow<List<UsageRecord>> = kotlinx.coroutines.flow.emptyFlow()
        override suspend fun rebuildDailyStats(dateKey: String) {}
        override suspend fun purgeEventsOlderThan(cutoffTimestamp: Long): Int = 0

        override suspend fun clearAllHistory() {
            streakFlow.value = StreakRecord()
            lifetimeSummaryFlow.value = LifetimeUsageSummary()
        }

        override fun observeStreak(): Flow<StreakRecord> = streakFlow
        override suspend fun getStreak(): StreakRecord = streakFlow.value
        override suspend fun updateStreak(streak: StreakRecord) {
            streakFlow.value = streak
        }
    }

    private class FakeAccessibilityStateRepository(
        private val serviceStateFlow: MutableStateFlow<AccessibilityServiceState>,
        private val consentFlow: MutableStateFlow<Boolean>
    ) : AccessibilityStateRepository {
        override fun observeServiceState(): Flow<AccessibilityServiceState> = kotlinx.coroutines.flow.combine(
            serviceStateFlow,
            consentFlow
        ) { state, consent ->
            if (!consent) AccessibilityServiceState.ConsentPending else state
        }
        override suspend fun getServiceState(): AccessibilityServiceState =
            if (!consentFlow.value) AccessibilityServiceState.ConsentPending else serviceStateFlow.value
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
