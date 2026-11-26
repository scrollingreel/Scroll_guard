package com.scrollguard.android.ui.onboarding

import com.scrollguard.core.domain.model.ShortVideoApp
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val onboardingCompletedFlow = MutableStateFlow(false)
    private val consentGrantedFlow = MutableStateFlow(false)

    private lateinit var fakePreferencesRepository: FakePreferencesRepository
    private lateinit var fakeConsentRepository: FakeConsentRepository
    private lateinit var viewModel: OnboardingViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakePreferencesRepository = FakePreferencesRepository(onboardingCompletedFlow)
        fakeConsentRepository = FakeConsentRepository(consentGrantedFlow)
        viewModel = OnboardingViewModel(fakePreferencesRepository, fakeConsentRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialState_startsAtPageZeroWithCorrectPageModels() = runTest(testDispatcher) {
        val collectJob = launch(UnconfinedTestDispatcher()) {
            viewModel.uiState.collect()
        }

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(0, state.currentPageIndex)
        assertEquals(OnboardingPage.WELCOME, state.currentPage)
        assertTrue(state.isFirstPage)
        assertFalse(state.isLastPage)
        assertEquals(4, state.totalPages)
        assertFalse(state.isOnboardingCompleted)
        assertFalse(state.isConsentGranted)

        collectJob.cancel()
    }

    @Test
    fun nextAndPreviousPage_progressesThroughAllPages() = runTest(testDispatcher) {
        val collectJob = launch(UnconfinedTestDispatcher()) {
            viewModel.uiState.collect()
        }

        advanceUntilIdle()

        // Page 0 -> Page 1
        viewModel.onNextPage()
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.currentPageIndex)
        assertEquals(OnboardingPage.SUPPORTED_APPS, viewModel.uiState.value.currentPage)

        // Page 1 -> Page 2
        viewModel.onNextPage()
        advanceUntilIdle()
        assertEquals(2, viewModel.uiState.value.currentPageIndex)
        assertEquals(OnboardingPage.LIMITS_AND_COUNTER, viewModel.uiState.value.currentPage)

        // Page 2 -> Page 3 (Final page)
        viewModel.onNextPage()
        advanceUntilIdle()
        assertEquals(3, viewModel.uiState.value.currentPageIndex)
        assertEquals(OnboardingPage.ACCESSIBILITY_DISCLOSURE, viewModel.uiState.value.currentPage)
        assertTrue(viewModel.uiState.value.isLastPage)

        // Cannot advance past page 3
        viewModel.onNextPage()
        advanceUntilIdle()
        assertEquals(3, viewModel.uiState.value.currentPageIndex)

        // Page 3 -> Page 2
        viewModel.onPreviousPage()
        advanceUntilIdle()
        assertEquals(2, viewModel.uiState.value.currentPageIndex)

        collectJob.cancel()
    }

    @Test
    fun onPageSelected_updatesCurrentPageWithinBounds() = runTest(testDispatcher) {
        val collectJob = launch(UnconfinedTestDispatcher()) {
            viewModel.uiState.collect()
        }

        advanceUntilIdle()

        viewModel.onPageSelected(2)
        advanceUntilIdle()
        assertEquals(2, viewModel.uiState.value.currentPageIndex)

        // Invalid bounds are ignored
        viewModel.onPageSelected(10)
        advanceUntilIdle()
        assertEquals(2, viewModel.uiState.value.currentPageIndex)

        viewModel.onPageSelected(-1)
        advanceUntilIdle()
        assertEquals(2, viewModel.uiState.value.currentPageIndex)

        collectJob.cancel()
    }

    @Test
    fun skipOnboarding_persistsCompletedWithoutModifyingConsent() = runTest(testDispatcher) {
        val collectJob = launch(UnconfinedTestDispatcher()) {
            viewModel.uiState.collect()
        }

        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isOnboardingCompleted)
        assertFalse(viewModel.uiState.value.isConsentGranted)

        viewModel.onSkipOnboarding()
        advanceUntilIdle()

        assertTrue(fakePreferencesRepository.onboardingCompleted)
        assertTrue(viewModel.uiState.value.isOnboardingCompleted)
        // Accessibility consent must remain false
        assertFalse(fakeConsentRepository.consentGranted)
        assertFalse(viewModel.uiState.value.isConsentGranted)

        collectJob.cancel()
    }

    @Test
    fun completeOnboarding_persistsCompletedWithoutModifyingConsent() = runTest(testDispatcher) {
        val collectJob = launch(UnconfinedTestDispatcher()) {
            viewModel.uiState.collect()
        }

        advanceUntilIdle()
        viewModel.onCompleteOnboarding()
        advanceUntilIdle()

        assertTrue(fakePreferencesRepository.onboardingCompleted)
        assertTrue(viewModel.uiState.value.isOnboardingCompleted)
        // Accessibility consent must NOT be granted by onboarding completion alone
        assertFalse(fakeConsentRepository.consentGranted)
        assertFalse(viewModel.uiState.value.isConsentGranted)

        collectJob.cancel()
    }

    @Test
    fun existingInstallation_withPreviousConsent_reflectsCompletedState() = runTest(testDispatcher) {
        onboardingCompletedFlow.value = true
        consentGrantedFlow.value = true

        val collectJob = launch(UnconfinedTestDispatcher()) {
            viewModel.uiState.collect()
        }

        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isOnboardingCompleted)
        assertTrue(viewModel.uiState.value.isConsentGranted)

        collectJob.cancel()
    }

    private class FakePreferencesRepository(
        private val completedFlow: MutableStateFlow<Boolean>
    ) : PreferencesRepository {

        var onboardingCompleted = false

        override fun observeOnboardingCompleted(): Flow<Boolean> = completedFlow

        override suspend fun isOnboardingCompleted(): Boolean = completedFlow.value

        override suspend fun setOnboardingCompleted(completed: Boolean) {
            onboardingCompleted = completed
            completedFlow.value = completed
        }

        override fun observeLimits(): Flow<UsageLimit> = throw UnsupportedOperationException()
        override suspend fun getLimits(): UsageLimit = UsageLimit()
        override suspend fun setAppLimit(app: ShortVideoApp, limit: Int) {}
        override suspend fun setGlobalLimit(enabled: Boolean, limit: Int) {}
        override suspend fun getLastKnownTimezone(): String = "UTC"
        override suspend fun setLastKnownTimezone(zoneId: String) {}
        override suspend fun getLastReconciledDate(): String = "2026-11-27"
        override suspend fun setLastReconciledDate(dateKey: String) {}
        override suspend fun resetToDefaults() {}
    }

    private class FakeConsentRepository(
        private val consentFlow: MutableStateFlow<Boolean>
    ) : ConsentRepository {

        var consentGranted = false

        override fun observeConsentState(): Flow<Boolean> = consentFlow

        override suspend fun isConsentGranted(): Boolean = consentFlow.value

        override suspend fun grantConsent(timestamp: Long) {
            consentGranted = true
            consentFlow.value = true
        }

        override suspend fun revokeConsent() {
            consentGranted = false
            consentFlow.value = false
        }
    }
}
