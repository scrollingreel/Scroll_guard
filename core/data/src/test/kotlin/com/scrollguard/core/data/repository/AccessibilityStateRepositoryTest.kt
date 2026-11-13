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
class AccessibilityStateRepositoryTest {

    private lateinit var context: Context
    private lateinit var fakeConsentRepository: FakeConsentRepo
    private lateinit var repository: AccessibilityStateRepositoryImpl

    private class FakeConsentRepo : ConsentRepository {
        val flow = MutableStateFlow(false)
        override fun observeConsentState(): Flow<Boolean> = flow
        override suspend fun isConsentGranted(): Boolean = flow.value
        override suspend fun grantConsent(timestamp: Long) { flow.value = true }
        override suspend fun revokeConsent() { flow.value = false }
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        fakeConsentRepository = FakeConsentRepo()
        repository = AccessibilityStateRepositoryImpl(context, fakeConsentRepository)
    }

    @Test
    fun consentPendingByDefault() = runTest {
        val state = repository.observeServiceState().first()
        assertEquals(AccessibilityServiceState.ConsentPending, state)
        assertFalse(state.isOperational)
    }

    @Test
    fun disabledInSettingsWhenConsentGivenButServiceNotRunning() = runTest {
        fakeConsentRepository.grantConsent(1000L)
        val state = repository.observeServiceState().first()
        assertEquals(AccessibilityServiceState.DisabledInSettings, state)
        assertFalse(state.isOperational)
    }

    @Test
    fun connectedWhenServiceConnected() = runTest {
        fakeConsentRepository.grantConsent(1000L)
        repository.updateConnectionState(true)

        val state = repository.observeServiceState().first()
        assertEquals(AccessibilityServiceState.Connected, state)
        assertTrue(state.isOperational)
    }

    @Test
    fun disconnectedOrDisabledWhenInterrupted() = runTest {
        fakeConsentRepository.grantConsent(1000L)
        repository.updateConnectionState(true)
        assertTrue(repository.getServiceState().isOperational)

        repository.updateConnectionState(false)
        val state = repository.getServiceState()
        assertFalse(state.isOperational)
    }
}
