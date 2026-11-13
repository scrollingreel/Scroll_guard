package com.scrollguard.android.ui.diagnostic

import com.scrollguard.android.detector.DetectorHealthManager
import com.scrollguard.core.data.diagnostic.DiagnosticEventRingBuffer
import com.scrollguard.core.domain.model.DetectorHealth
import com.scrollguard.core.domain.model.DiagnosticDetectorEvent
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.repository.DiagnosticDevModeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.StandardTestDispatcher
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
class DiagnosticViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeDevModeRepository: FakeDiagnosticDevModeRepository
    private lateinit var healthManager: DetectorHealthManager
    private lateinit var ringBuffer: DiagnosticEventRingBuffer
    private lateinit var viewModel: DiagnosticViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeDevModeRepository = FakeDiagnosticDevModeRepository()
        healthManager = DetectorHealthManager()
        ringBuffer = DiagnosticEventRingBuffer(50)
        viewModel = DiagnosticViewModel(
            devModeRepository = fakeDevModeRepository,
            healthManager = healthManager,
            ringBuffer = ringBuffer
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialDevModeStateMatchesRepository() = runTest(testDispatcher) {
        advanceUntilIdle()
        assertFalse(viewModel.isDevModeEnabled.value)
    }

    @Test
    fun toggleDevModeUpdatesRepositoryAndState() = runTest(testDispatcher) {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.isDevModeEnabled.collect()
        }
        advanceUntilIdle()
        viewModel.toggleDevMode(true)
        advanceUntilIdle()
        assertTrue(viewModel.isDevModeEnabled.value)
        assertTrue(fakeDevModeRepository.isEnabled)
        collectJob.cancel()
    }

    @Test
    fun healthMapReflectsHealthManagerStates() = runTest(testDispatcher) {
        val healthMap = viewModel.healthMap.value
        assertEquals(DetectorHealth.Unknown, healthMap[ShortVideoApp.INSTAGRAM])
        assertEquals(DetectorHealth.Unknown, healthMap[ShortVideoApp.YOUTUBE])
        assertEquals(DetectorHealth.Unknown, healthMap[ShortVideoApp.FACEBOOK])
    }

    @Test
    fun refreshAndClearEventsUpdatesRecentEventsFlow() = runTest(testDispatcher) {
        ringBuffer.record(
            DiagnosticDetectorEvent(
                app = ShortVideoApp.INSTAGRAM,
                timestamp = 1000L,
                eventType = 32,
                state = "InShortMode",
                confidenceScore = 0.95f,
                outcome = "Confirmed",
                reasonCode = "REEL_TRANSITION",
                matchedContainerId = "clips_viewer"
            )
        )

        viewModel.refreshEvents()
        assertEquals(1, viewModel.recentEvents.value.size)

        viewModel.clearEvents()
        assertEquals(0, viewModel.recentEvents.value.size)
        assertEquals(0, ringBuffer.size())
    }

    private class FakeDiagnosticDevModeRepository : DiagnosticDevModeRepository {
        var isEnabled = false
        private val _flow = MutableStateFlow(false)

        override val isDevModeEnabled: Flow<Boolean> = _flow.asStateFlow()

        override suspend fun setDevModeEnabled(enabled: Boolean) {
            isEnabled = enabled
            _flow.value = enabled
        }
    }
}
