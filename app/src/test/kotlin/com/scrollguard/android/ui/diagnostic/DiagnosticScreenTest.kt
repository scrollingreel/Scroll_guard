package com.scrollguard.android.ui.diagnostic

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.scrollguard.android.detector.DetectorHealthManager
import com.scrollguard.core.data.diagnostic.DiagnosticEventRingBuffer
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.domain.model.DiagnosticDetectorEvent
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.repository.DiagnosticDevModeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DiagnosticScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun diagnosticScreen_rendersPipelineCountersAndClearsOnButtonOrToggleOff() {
        val devModeRepo = FakeDiagnosticDevModeRepository(initialEnabled = true)
        val healthManager = DetectorHealthManager()
        val ringBuffer = DiagnosticEventRingBuffer(capacity = 50).apply {
            setDiagnosticsEnabled(true)
            recordAccessibilityEvent(eventType = 2048, isTargetPackage = true, rootObtained = true)
            recordExtractionMetrics(nodesInspected = 88, structuralFieldsPopulated = 34, scrollableNodesFound = 2)
            recordEvaluationMetrics(
                outcome = "Confirmed",
                confidenceScore = 1.0f,
                resourceIdsMatched = 2,
                classNamesMatched = 1,
                zeroConfidenceReason = null
            )
            record(
                DiagnosticDetectorEvent(
                    app = ShortVideoApp.INSTAGRAM,
                    timestamp = 1_700_000_000_000L,
                    eventType = 2048,
                    state = "InShortMode",
                    confidenceScore = 1.0f,
                    outcome = "Confirmed",
                    reasonCode = "REEL_TRANSITION",
                    matchedContainerId = "com.instagram.android:id/clips_viewer",
                    nodesInspected = 88,
                    structuralFieldsPopulated = 34,
                    resourceIdsMatched = 2,
                    classNamesMatched = 1,
                    scrollableNodesFound = 2
                )
            )
        }

        val viewModel = DiagnosticViewModel(devModeRepo, healthManager, ringBuffer)
        var backClicked = false

        composeRule.setContent {
            ScrollGuardTheme {
                DiagnosticScreen(
                    onNavigateBack = { backClicked = true },
                    viewModel = viewModel
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Diagnostics").assertIsDisplayed()
        composeRule.onNodeWithText("Diagnostic Developer Mode").assertIsDisplayed()
        composeRule.onNode(isToggleable()).assertIsOn()
        composeRule.onNodeWithText("Pipeline Telemetry Counters").assertExists()
        composeRule.onNodeWithText("Recent Evaluations (1)").assertExists()

        composeRule.onNodeWithText("Clear Events").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Recent Evaluations (0)").assertExists()

        // Toggle DevMode off clears ringBuffer and returns switch to off state
        composeRule.onNode(isToggleable()).performClick()
        composeRule.waitForIdle()
        composeRule.onNode(isToggleable()).assertIsOff()
        assertFalse(ringBuffer.isDiagnosticsEnabled())

        composeRule.onNodeWithText("Back").performClick()
        assertTrue(backClicked)
    }

    private class FakeDiagnosticDevModeRepository(initialEnabled: Boolean) : DiagnosticDevModeRepository {
        private val flow = MutableStateFlow(initialEnabled)
        override val isDevModeEnabled: Flow<Boolean> = flow
        override suspend fun setDevModeEnabled(enabled: Boolean) {
            flow.value = enabled
        }
    }
}
