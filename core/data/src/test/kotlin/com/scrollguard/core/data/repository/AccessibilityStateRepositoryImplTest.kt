package com.scrollguard.core.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.scrollguard.core.domain.model.AccessibilityServiceState
import com.scrollguard.core.domain.repository.ConsentRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AccessibilityStateRepositoryImplTest {

    private lateinit var context: Context
    private lateinit var fakeConsentRepository: FakeConsentRepository
    private lateinit var repository: AccessibilityStateRepositoryImpl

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

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        fakeConsentRepository = FakeConsentRepository()
        repository = AccessibilityStateRepositoryImpl(context, fakeConsentRepository)
    }

    @Test
    fun initialStateWithNoConsentIsConsentPending() = runTest {
        val state = repository.observeServiceState().first()
        assertEquals(AccessibilityServiceState.ConsentPending, state)
        assertFalse(state.isOperational)

        val getState = repository.getServiceState()
        assertEquals(AccessibilityServiceState.ConsentPending, getState)
    }

    @Test
    fun consentGrantedWithoutServiceEnabledEmitsDisabledInSettings() = runTest {
        fakeConsentRepository.grantConsent(System.currentTimeMillis())

        val state = repository.observeServiceState().first()
        assertEquals(AccessibilityServiceState.DisabledInSettings, state)
        assertFalse(state.isOperational)
    }

    @Test
    fun serviceConnectedEmitsConnectedState() = runTest {
        fakeConsentRepository.grantConsent(System.currentTimeMillis())
        repository.updateConnectionState(true)

        val state = repository.observeServiceState().first()
        assertEquals(AccessibilityServiceState.Connected, state)
        assertTrue(state.isOperational)
    }

    @Test
    fun serviceDisconnectedAfterConnectEmitsDisabledOrDisconnected() = runTest {
        fakeConsentRepository.grantConsent(System.currentTimeMillis())
        repository.updateConnectionState(true)
        assertEquals(AccessibilityServiceState.Connected, repository.getServiceState())

        repository.updateConnectionState(false)
        val state = repository.getServiceState()
        // In Robolectric test context without enabled services in settings, it resolves to DisabledInSettings
        assertEquals(AccessibilityServiceState.DisabledInSettings, state)
        assertFalse(state.isOperational)
    }
}
