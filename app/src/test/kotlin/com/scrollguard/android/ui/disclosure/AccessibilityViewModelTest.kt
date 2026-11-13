package com.scrollguard.android.ui.disclosure

import com.scrollguard.core.domain.model.AccessibilityServiceState
import com.scrollguard.core.domain.repository.AccessibilityStateRepository
import com.scrollguard.core.domain.repository.ConsentRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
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
class AccessibilityViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var fakeConsentRepository: FakeConsentRepository
    private lateinit var fakeAccessibilityStateRepository: FakeAccessibilityStateRepository
    private lateinit var viewModel: AccessibilityViewModel

    private class FakeConsentRepository : ConsentRepository {
        val consentFlow = MutableStateFlow(false)

        override fun observeConsentState(): Flow<Boolean> = consentFlow
        override suspend fun isConsentGranted(): Boolean = consentFlow.value
        override suspend fun grantConsent(timestamp: Long) {
            consentFlow.value = true
        }
        override suspend fun revokeConsent() {
            consentFlow.value = false
        }
    }

    private class FakeAccessibilityStateRepository : AccessibilityStateRepository {
        val stateFlow = MutableStateFlow<AccessibilityServiceState>(AccessibilityServiceState.ConsentPending)

        override fun observeServiceState(): Flow<AccessibilityServiceState> = stateFlow
        override suspend fun getServiceState(): AccessibilityServiceState = stateFlow.value
        override fun updateConnectionState(isConnected: Boolean) {
            stateFlow.value = if (isConnected) AccessibilityServiceState.Connected else AccessibilityServiceState.Disconnected
        }
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeConsentRepository = FakeConsentRepository()
        fakeAccessibilityStateRepository = FakeAccessibilityStateRepository()
        viewModel = AccessibilityViewModel(fakeConsentRepository, fakeAccessibilityStateRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialStateReflectsConsentPending() = runTest {
        assertEquals(AccessibilityServiceState.ConsentPending, viewModel.serviceState.value)
        assertFalse(viewModel.isConsentGranted.value)
    }

    @Test
    fun onConsentGrantedRecordsAffirmativeConsent() = runTest {
        val allowed = viewModel.onConsentGranted(12345678L)
        assertTrue(allowed)

        advanceUntilIdle()

        assertTrue(fakeConsentRepository.isConsentGranted())
    }

    @Test
    fun onConsentDeclinedLeavesConsentPending() = runTest {
        viewModel.onConsentDeclined()
        advanceUntilIdle()

        assertFalse(fakeConsentRepository.isConsentGranted())
    }

    @Test
    fun onRevokeConsentResetsState() = runTest {
        viewModel.onConsentGranted(12345678L)
        advanceUntilIdle()
        assertTrue(fakeConsentRepository.isConsentGranted())

        viewModel.onRevokeConsent()
        advanceUntilIdle()
        assertFalse(fakeConsentRepository.isConsentGranted())
    }

    @Test
    fun serviceStateReflectsUnderlyingRepositoryUpdates() = runTest {
        val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.serviceState.collect()
        }

        fakeAccessibilityStateRepository.stateFlow.value = AccessibilityServiceState.Connected
        advanceUntilIdle()

        assertEquals(AccessibilityServiceState.Connected, viewModel.serviceState.value)
        assertTrue(viewModel.serviceState.value.isOperational)

        collectJob.cancel()
    }
}
