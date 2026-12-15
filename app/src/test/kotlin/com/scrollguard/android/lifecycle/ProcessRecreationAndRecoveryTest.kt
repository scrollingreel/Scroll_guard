package com.scrollguard.android.lifecycle

import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.scrollguard.android.MainActivity
import com.scrollguard.android.accessibility.AccessibilityEventRouter
import com.scrollguard.android.accessibility.ScrollGuardAccessibilityService
import com.scrollguard.android.detector.CompositeShortVideoDetector
import com.scrollguard.android.detector.DetectorHealthManager
import com.scrollguard.android.detector.FacebookReelsDetector
import com.scrollguard.android.detector.InstagramReelsDetector
import com.scrollguard.android.detector.ShortVideoDetectionPipeline
import com.scrollguard.android.detector.YouTubeShortsDetector
import com.scrollguard.android.overlay.OverlayCoordinator
import com.scrollguard.core.data.diagnostic.DiagnosticEventRingBuffer
import com.scrollguard.core.domain.model.AccessibilityServiceState
import com.scrollguard.core.domain.model.DailyUsageSummary
import com.scrollguard.core.domain.model.PlatformDetectionConfig
import com.scrollguard.core.domain.model.QuotaState
import com.scrollguard.core.domain.model.RecordEventResult
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.model.StreakRecord
import com.scrollguard.core.domain.model.UsageLimit
import com.scrollguard.core.domain.model.UsageRecord
import com.scrollguard.core.domain.overlay.OverlayManager
import com.scrollguard.core.domain.overlay.OverlayPresentationState
import com.scrollguard.core.domain.repository.AccessibilityStateRepository
import com.scrollguard.core.domain.repository.ConsentRepository
import com.scrollguard.core.domain.repository.DiagnosticDevModeRepository
import com.scrollguard.core.domain.repository.UsageRepository
import com.scrollguard.core.domain.usecase.IncrementUsageUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProcessRecreationAndRecoveryTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun waitForTag(tag: String) {
        composeRule.waitUntil(timeoutMillis = 8_000L) {
            composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun activityRecreation_preservesPersistedSettingsAndSkipsCompletedOnboarding() {
        waitForTag("Onboarding_SkipButton")
        composeRule.onNodeWithTag("Onboarding_SkipButton").performClick()

        waitForTag("DashboardScreen")
        composeRule.onNodeWithTag("BottomNav_Settings").performClick()
        waitForTag("SettingsScreen")

        composeRule.onNodeWithTag("DiagnosticDevModeSwitch").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onNodeWithTag("DiagnosticDevModeSwitch")
                .fetchSemanticsNode().config[SemanticsProperties.ToggleableState] == ToggleableState.On
        }
        composeRule.onNodeWithTag("DiagnosticDevModeSwitch").assertIsOn()

        // Simulate Android Activity configuration/process recreation
        composeRule.activityRule.scenario.recreate()
        composeRule.waitForIdle()

        // Completed onboarding does not reappear; persisted Diagnostic switch remains ON
        assertTrue(composeRule.onAllNodesWithTag("OnboardingScreenContent").fetchSemanticsNodes().isEmpty())
        waitForTag("BottomNav_Settings")
        composeRule.onNodeWithTag("BottomNav_Settings").performClick()
        waitForTag("SettingsScreen")
        composeRule.onNodeWithTag("DiagnosticDevModeSwitch").performScrollTo()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onNodeWithTag("DiagnosticDevModeSwitch")
                .fetchSemanticsNode().config[SemanticsProperties.ToggleableState] == ToggleableState.On
        }
        composeRule.onNodeWithTag("DiagnosticDevModeSwitch").assertIsOn()
    }

    @Test
    @Suppress("DEPRECATION")
    fun accessibilityService_disconnectAndReconnectCapturesBaselineWithZeroSpuriousCount() {
        val testScope = TestScope(UnconfinedTestDispatcher())
        val consentFlow = MutableStateFlow(true)
        var connectedFlag = false
        val stateRepo = object : AccessibilityStateRepository {
            private val flow = MutableStateFlow<AccessibilityServiceState>(AccessibilityServiceState.Disconnected)
            override fun observeServiceState(): Flow<AccessibilityServiceState> = flow
            override suspend fun getServiceState() = flow.value
            override fun updateConnectionState(isConnected: Boolean) {
                connectedFlag = isConnected
                flow.value = if (isConnected) AccessibilityServiceState.Connected else AccessibilityServiceState.Disconnected
            }
        }
        val consentRepo = object : ConsentRepository {
            override fun observeConsentState(): Flow<Boolean> = consentFlow
            override suspend fun isConsentGranted() = consentFlow.value
            override suspend fun grantConsent(timestamp: Long) { consentFlow.value = true }
            override suspend fun revokeConsent() { consentFlow.value = false }
        }
        val ringBuffer = DiagnosticEventRingBuffer(capacity = 50)
        val recordedIds = mutableListOf<String>()
        val usageRepo = object : UsageRepository {
            override suspend fun recordView(app: ShortVideoApp, eventId: String, timestamp: Long): RecordEventResult {
                val dup = recordedIds.contains(eventId)
                if (!dup) recordedIds.add(eventId)
                val q = QuotaState.evaluate(app, recordedIds.size, 20, recordedIds.size, UsageLimit())
                return if (dup) RecordEventResult.Duplicate(q) else RecordEventResult.Success(q)
            }
            override fun observeDailyUsage(dateKey: String) = flowOf(DailyUsageSummary(dateKey))
            override suspend fun getDailyUsage(dateKey: String) = DailyUsageSummary(dateKey)
            override fun observeEvents(dateKey: String) = flowOf(emptyList<UsageRecord>())
            override suspend fun rebuildDailyStats(dateKey: String) {}
            override suspend fun purgeEventsOlderThan(cutoffTimestamp: Long) = 0
            override suspend fun clearAllHistory() {}
            override fun observeStreak() = flowOf(StreakRecord(0, 0, ""))
            override suspend fun getStreak() = StreakRecord(0, 0, "")
            override suspend fun updateStreak(streak: StreakRecord) {}
        }
        val noopOverlay = object : OverlayManager {
            override val presentationState = MutableStateFlow<OverlayPresentationState>(OverlayPresentationState.Hidden)
            override fun showPill(app: ShortVideoApp, currentCount: Int, dailyLimit: Int, isBlocked: Boolean) {}
            override fun showIntervention(app: ShortVideoApp, currentCount: Int, dailyLimit: Int, isGlobal: Boolean) {}
            override fun hidePill() {}
            override fun hideIntervention() {}
            override fun hideAll() {}
        }
        val healthManager = DetectorHealthManager()

        fun buildReelsWindow(itemId: String): AccessibilityWindowInfo {
            val root = AccessibilityNodeInfo.obtain().apply {
                packageName = "com.instagram.android"
                className = "androidx.viewpager2.widget.ViewPager2"
                viewIdResourceName = "com.instagram.android:id/clips_viewer"
                isScrollable = true
                isVisibleToUser = true
            }
            val child = AccessibilityNodeInfo.obtain().apply {
                packageName = "com.instagram.android"
                className = "android.view.ViewGroup"
                viewIdResourceName = itemId
                isVisibleToUser = true
            }
            Shadows.shadowOf(root).addChild(child)
            return AccessibilityWindowInfo.obtain().apply {
                Shadows.shadowOf(this).setType(AccessibilityWindowInfo.TYPE_APPLICATION)
                Shadows.shadowOf(this).setRoot(root)
            }
        }

        fun createBoundService(pipeline: ShortVideoDetectionPipeline): ScrollGuardAccessibilityService {
            val controller = Robolectric.buildService(ScrollGuardAccessibilityService::class.java)
            return controller.create().get().apply {
                accessibilityStateRepository = stateRepo
                eventRouter = AccessibilityEventRouter(pipeline)
                detectionPipeline = pipeline
                overlayManager = noopOverlay
                overlayCoordinator = OverlayCoordinator.createNoOp(testScope)
                consentRepository = consentRepo
                this.ringBuffer = ringBuffer
                devModeRepository = object : DiagnosticDevModeRepository {
                    override val isDevModeEnabled: Flow<Boolean> = flowOf(false)
                    override suspend fun setDevModeEnabled(enabled: Boolean) {}
                }
                applicationScope = testScope
            }
        }

        // First service lifecycle: cold baseline -> 1 swipe -> interrupt/destroy
        val igDetector1 = InstagramReelsDetector(PlatformDetectionConfig.Default)
        val pipeline1 = ShortVideoDetectionPipeline(
            CompositeShortVideoDetector(igDetector1, YouTubeShortsDetector(PlatformDetectionConfig.Default), FacebookReelsDetector(PlatformDetectionConfig.Default)),
            IncrementUsageUseCase(usageRepo),
            healthManager,
            ringBuffer,
            OverlayCoordinator.createNoOp(testScope),
            testScope
        )
        val onServiceConnected = ScrollGuardAccessibilityService::class.java
            .getDeclaredMethod("onServiceConnected")
            .apply { isAccessible = true }

        val service1 = createBoundService(pipeline1)
        Shadows.shadowOf(service1).setWindows(listOf(buildReelsWindow("reel_item_1")))
        onServiceConnected.invoke(service1)
        val swipeEv = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
            packageName = "com.instagram.android"
        }
        // First observation establishes baseline cleanly (0 counts)
        service1.handleAccessibilityEvent(swipeEv)
        testScope.advanceUntilIdle()
        assertTrue(connectedFlag)
        assertEquals(0, recordedIds.size)

        // Swipe to reel_item_2 -> recorded count becomes 1
        Shadows.shadowOf(service1).setWindows(listOf(buildReelsWindow("reel_item_2")))
        service1.handleAccessibilityEvent(swipeEv)
        testScope.advanceUntilIdle()
        assertEquals(1, recordedIds.size)

        // Service disconnect -> resets pipeline state & connection status cleanly
        service1.onInterrupt()
        assertFalse(connectedFlag)
        service1.onDestroy()

        // New service reconnects while active on reel_item_2 -> captures baseline cleanly with 0 phantom increments
        val igDetector2 = InstagramReelsDetector(PlatformDetectionConfig.Default)
        val pipeline2 = ShortVideoDetectionPipeline(
            CompositeShortVideoDetector(igDetector2, YouTubeShortsDetector(PlatformDetectionConfig.Default), FacebookReelsDetector(PlatformDetectionConfig.Default)),
            IncrementUsageUseCase(usageRepo),
            healthManager,
            ringBuffer,
            OverlayCoordinator.createNoOp(testScope),
            testScope
        )
        val service2 = createBoundService(pipeline2)
        Shadows.shadowOf(service2).setWindows(listOf(buildReelsWindow("reel_item_2")))
        onServiceConnected.invoke(service2)
        service2.handleAccessibilityEvent(swipeEv)
        testScope.advanceUntilIdle()
        assertTrue(connectedFlag)
        assertEquals(1, recordedIds.size)

        // Subsequent swipe on reconnected service records cleanly (total = 2)
        Shadows.shadowOf(service2).setWindows(listOf(buildReelsWindow("reel_item_3")))
        service2.handleAccessibilityEvent(swipeEv)
        testScope.advanceUntilIdle()
        assertEquals(2, recordedIds.size)

        service2.onDestroy()
    }
}
