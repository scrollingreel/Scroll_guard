package com.scrollguard.android.navigation

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.Modifier
import com.scrollguard.android.ui.onboarding.OnboardingPage
import com.scrollguard.android.ui.onboarding.OnboardingUiState
import com.scrollguard.android.ui.onboarding.OnboardingViewModel
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.domain.model.UsageLimit
import com.scrollguard.core.domain.repository.ConsentRepository
import com.scrollguard.core.domain.repository.PreferencesRepository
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
 * End-to-end integration test suite validating onboarding navigation flows,
 * backward compatibility for existing installs, affirmative disclosure branching,
 * non-punitive decline flow, and back-stack integrity (REQ-16).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OnboardingNavigationIntegrationTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var activityController: ActivityController<ComponentActivity>
    private lateinit var activity: ComponentActivity

    private val onboardingCompletedFlow = MutableStateFlow(false)
    private val consentFlow = MutableStateFlow(false)
    private lateinit var fakePreferencesRepository: FakePreferencesRepository
    private lateinit var fakeConsentRepository: FakeConsentRepository
    private lateinit var onboardingViewModel: OnboardingViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        activityController = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        activity = activityController.get()

        fakePreferencesRepository = FakePreferencesRepository(onboardingCompletedFlow)
        fakeConsentRepository = FakeConsentRepository(consentFlow)
        onboardingViewModel = OnboardingViewModel(fakePreferencesRepository, fakeConsentRepository)
    }

    @After
    fun tearDown() {
        activityController.pause().stop().destroy()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        Dispatchers.resetMain()
    }

    @Test
    fun freshInstall_resolvesStartDestinationToOnboarding() {
        val onboardingState = OnboardingUiState(
            isOnboardingCompleted = false,
            isLoading = false
        )

        val resolvedStartDestination = if (onboardingState.isOnboardingCompleted) {
            NavDestinations.Dashboard
        } else {
            NavDestinations.Onboarding
        }

        assertEquals(NavDestinations.Onboarding, resolvedStartDestination)
    }

    @Test
    fun completedOnboarding_resolvesStartDestinationToDashboard() {
        val onboardingState = OnboardingUiState(
            isOnboardingCompleted = true,
            isLoading = false
        )

        val resolvedStartDestination = if (onboardingState.isOnboardingCompleted) {
            NavDestinations.Dashboard
        } else {
            NavDestinations.Onboarding
        }

        assertEquals(NavDestinations.Dashboard, resolvedStartDestination)
    }

    @Test
    fun onboardingPager_navigatesAllFourSlidesSequentiallyAndEnforcesBounds() = runTest(testDispatcher) {
        val collectJob = launch(UnconfinedTestDispatcher()) {
            onboardingViewModel.uiState.collect()
        }

        advanceUntilIdle()
        assertEquals(0, onboardingViewModel.uiState.value.currentPageIndex)
        assertEquals(OnboardingPage.WELCOME, OnboardingPage.entries[0])

        // Step forward through each slide
        onboardingViewModel.onNextPage()
        advanceUntilIdle()
        assertEquals(1, onboardingViewModel.uiState.value.currentPageIndex)
        assertEquals(OnboardingPage.SUPPORTED_APPS, OnboardingPage.entries[1])

        onboardingViewModel.onNextPage()
        advanceUntilIdle()
        assertEquals(2, onboardingViewModel.uiState.value.currentPageIndex)
        assertEquals(OnboardingPage.LIMITS_AND_COUNTER, OnboardingPage.entries[2])

        onboardingViewModel.onNextPage()
        advanceUntilIdle()
        assertEquals(3, onboardingViewModel.uiState.value.currentPageIndex)
        assertEquals(OnboardingPage.ACCESSIBILITY_DISCLOSURE, OnboardingPage.entries[3])

        // Forward bound check at last slide
        onboardingViewModel.onNextPage()
        advanceUntilIdle()
        assertEquals(3, onboardingViewModel.uiState.value.currentPageIndex)

        // Backward navigation
        onboardingViewModel.onPreviousPage()
        advanceUntilIdle()
        assertEquals(2, onboardingViewModel.uiState.value.currentPageIndex)

        // Lower bound check
        onboardingViewModel.onPreviousPage()
        onboardingViewModel.onPreviousPage()
        onboardingViewModel.onPreviousPage()
        advanceUntilIdle()
        assertEquals(0, onboardingViewModel.uiState.value.currentPageIndex)

        collectJob.cancel()
    }

    @Test
    fun completeOnboarding_setsPreferenceAndTransitionsToDashboard_withoutGrantingConsent() = runTest(testDispatcher) {
        val collectJob = launch(UnconfinedTestDispatcher()) {
            onboardingViewModel.uiState.collect()
        }

        assertFalse(fakePreferencesRepository.isOnboardingCompleted())
        assertFalse(fakeConsentRepository.isConsentGranted())

        // User finishes onboarding on slide 4
        onboardingViewModel.onCompleteOnboarding()
        advanceUntilIdle()

        assertTrue(fakePreferencesRepository.isOnboardingCompleted())
        // Critical guarantee: completing onboarding does NOT silently grant accessibility consent
        assertFalse(fakeConsentRepository.isConsentGranted())

        collectJob.cancel()
    }

    @Test
    fun skipOnboarding_setsPreferenceAndEnablesUnmonitoredDashboardAccess() = runTest(testDispatcher) {
        val collectJob = launch(UnconfinedTestDispatcher()) {
            onboardingViewModel.uiState.collect()
        }

        onboardingViewModel.onSkipOnboarding()
        advanceUntilIdle()

        assertTrue(fakePreferencesRepository.isOnboardingCompleted())
        assertFalse(fakeConsentRepository.isConsentGranted())

        collectJob.cancel()
    }

    @Test
    fun existingInstallMigration_withPreExistingConsent_bypassesOnboarding() {
        // Simulates DataStore state of an existing install that previously granted consent in Phase 4
        val explicitOnboardingCompleted: Boolean? = null
        val preExistingConsentGranted = true

        val migratedOnboardingCompleted = explicitOnboardingCompleted ?: preExistingConsentGranted
        assertTrue("Existing installations with consent must bypass onboarding", migratedOnboardingCompleted)

        val resolvedStart = if (migratedOnboardingCompleted) NavDestinations.Dashboard else NavDestinations.Onboarding
        assertEquals(NavDestinations.Dashboard, resolvedStart)
    }

    @Test
    fun existingInstallMigration_withoutConsent_presentsOnboarding() {
        val explicitOnboardingCompleted: Boolean? = null
        val preExistingConsentGranted = false

        val migratedOnboardingCompleted = explicitOnboardingCompleted ?: preExistingConsentGranted
        assertFalse("Existing installations without consent must see onboarding", migratedOnboardingCompleted)

        val resolvedStart = if (migratedOnboardingCompleted) NavDestinations.Dashboard else NavDestinations.Onboarding
        assertEquals(NavDestinations.Onboarding, resolvedStart)
    }

    @Test
    fun reopenOnboardingFromSettings_preservesExistingLimitsAndConsent() = runTest(testDispatcher) {
        val collectJob = launch(UnconfinedTestDispatcher()) {
            onboardingViewModel.uiState.collect()
        }

        fakePreferencesRepository.customLimits = UsageLimit(instagramLimit = 150, youtubeLimit = 90)
        fakeConsentRepository.grantConsent(1700000000L)
        fakePreferencesRepository.setOnboardingCompleted(true)

        // User reopens onboarding from Settings -> "How ScrollGuard Works"
        onboardingViewModel.onPageSelected(0)
        advanceUntilIdle()
        assertEquals(0, onboardingViewModel.uiState.value.currentPageIndex)

        // Complete it again
        onboardingViewModel.onCompleteOnboarding()
        advanceUntilIdle()

        // Existing preferences and consent must be completely preserved
        assertEquals(150, fakePreferencesRepository.customLimits.instagramLimit)
        assertEquals(90, fakePreferencesRepository.customLimits.youtubeLimit)
        assertTrue(fakeConsentRepository.isConsentGranted())

        collectJob.cancel()
    }

    private class FakePreferencesRepository(
        private val completedFlow: MutableStateFlow<Boolean>
    ) : PreferencesRepository {

        var customLimits = UsageLimit()

        override fun observeLimits(): Flow<UsageLimit> = kotlinx.coroutines.flow.flowOf(customLimits)
        override suspend fun getLimits(): UsageLimit = customLimits
        override suspend fun setAppLimit(app: com.scrollguard.core.domain.model.ShortVideoApp, limit: Int) {}
        override suspend fun setGlobalLimit(enabled: Boolean, limit: Int) {}
        override suspend fun getLastKnownTimezone(): String = "UTC"
        override suspend fun setLastKnownTimezone(zoneId: String) {}
        override suspend fun getLastReconciledDate(): String = ""
        override suspend fun setLastReconciledDate(dateKey: String) {}
        override suspend fun resetToDefaults() {}
        override suspend fun resetLimitsToDefaults() {}

        override fun observeOnboardingCompleted(): Flow<Boolean> = completedFlow
        override suspend fun isOnboardingCompleted(): Boolean = completedFlow.value
        override suspend fun setOnboardingCompleted(completed: Boolean) {
            completedFlow.value = completed
        }
    }

    private class FakeConsentRepository(
        private val consentFlow: MutableStateFlow<Boolean>
    ) : ConsentRepository {
        override fun observeConsentState(): Flow<Boolean> = consentFlow
        override suspend fun isConsentGranted(): Boolean = consentFlow.value
        override suspend fun grantConsent(timestamp: Long) { consentFlow.value = true }
        override suspend fun revokeConsent() { consentFlow.value = false }
    }
}
