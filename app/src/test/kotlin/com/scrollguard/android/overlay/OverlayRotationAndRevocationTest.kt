package com.scrollguard.android.overlay

import android.content.Context
import android.content.res.Configuration
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import androidx.test.core.app.ApplicationProvider
import com.scrollguard.android.accessibility.AccessibilityEventRouter
import com.scrollguard.android.accessibility.ScrollGuardAccessibilityService
import com.scrollguard.android.detector.CompositeShortVideoDetector
import com.scrollguard.android.detector.DetectorHealthManager
import com.scrollguard.android.detector.FacebookReelsDetector
import com.scrollguard.android.detector.InstagramReelsDetector
import com.scrollguard.android.detector.ShortVideoDetectionPipeline
import com.scrollguard.android.detector.YouTubeShortsDetector
import com.scrollguard.core.data.diagnostic.DiagnosticEventRingBuffer
import com.scrollguard.core.domain.model.AccessibilityServiceState
import com.scrollguard.core.domain.model.DailyUsageSummary
import com.scrollguard.core.domain.model.DetectionConfidence
import com.scrollguard.core.domain.model.DetectionResult
import com.scrollguard.core.domain.model.PlatformDetectionConfig
import com.scrollguard.core.domain.model.QuotaState
import com.scrollguard.core.domain.model.RecordEventResult
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.model.StreakRecord
import com.scrollguard.core.domain.model.UsageLimit
import com.scrollguard.core.domain.model.UsageRecord
import com.scrollguard.core.domain.overlay.OverlayPresentationState
import com.scrollguard.core.domain.repository.AccessibilityStateRepository
import com.scrollguard.core.domain.repository.ConsentRepository
import com.scrollguard.core.domain.repository.DiagnosticDevModeRepository
import com.scrollguard.core.domain.repository.PreferencesRepository
import com.scrollguard.core.domain.repository.UsageRepository
import com.scrollguard.core.domain.time.TimeProvider
import com.scrollguard.core.domain.usecase.IncrementUsageUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OverlayRotationAndRevocationTest {

    private class RecordingWindowManager : WindowManager {
        val activeViews = mutableListOf<View>()
        var addCount = 0
        var removeCount = 0

        override fun getDefaultDisplay() = null
        override fun addView(view: View?, params: ViewGroup.LayoutParams?) {
            if (view != null) {
                addCount++
                activeViews.add(view)
            }
        }
        override fun updateViewLayout(view: View?, params: ViewGroup.LayoutParams?) {}
        override fun removeView(view: View?) {
            if (view != null && activeViews.remove(view)) {
                removeCount++
            }
        }
        override fun removeViewImmediate(view: View?) {
            removeView(view)
        }
    }

    private lateinit var context: Context
    private lateinit var windowManager: RecordingWindowManager
    private lateinit var overlayManager: AccessibilityOverlayManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        windowManager = RecordingWindowManager()
        overlayManager = AccessibilityOverlayManager(context).apply {
            setWindowManager(windowManager)
        }
    }

    @After
    fun tearDown() {
        overlayManager.hideAll()
        overlayManager.detachService()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun midIntervention_consentRevocationTearsDownOverlayImmediatelyAndPreservesHistory() {
        val testScope = TestScope(UnconfinedTestDispatcher())
        val consentFlow = MutableStateFlow(true)
        val usageSummaryFlow = MutableStateFlow(
            DailyUsageSummary(dateKey = "2026-10-12", instagramCount = 5, totalCount = 5)
        )
        val limitsFlow = MutableStateFlow(UsageLimit(instagramLimit = 5))

        val usageRepo = object : UsageRepository {
            override suspend fun recordView(app: ShortVideoApp, eventId: String, timestamp: Long): RecordEventResult {
                val next = usageSummaryFlow.value.instagramCount + 1
                usageSummaryFlow.value = DailyUsageSummary("2026-10-12", instagramCount = next, totalCount = next)
                return RecordEventResult.Success(
                    QuotaState.evaluate(app, next, 5, next, limitsFlow.value)
                )
            }
            override fun observeDailyUsage(dateKey: String): Flow<DailyUsageSummary> = usageSummaryFlow
            override suspend fun getDailyUsage(dateKey: String) = usageSummaryFlow.value
            override fun observeEvents(dateKey: String) = flowOf(emptyList<UsageRecord>())
            override suspend fun rebuildDailyStats(dateKey: String) {}
            override suspend fun purgeEventsOlderThan(cutoffTimestamp: Long) = 0
            override suspend fun clearAllHistory() {}
            override fun observeStreak() = flowOf(StreakRecord(0, 0, ""))
            override suspend fun getStreak() = StreakRecord(0, 0, "")
            override suspend fun updateStreak(streak: StreakRecord) {}
        }
        val prefsRepo = object : PreferencesRepository {
            override fun observeLimits(): Flow<UsageLimit> = limitsFlow
            override suspend fun getLimits() = limitsFlow.value
            override suspend fun setAppLimit(app: ShortVideoApp, limit: Int) {}
            override suspend fun setGlobalLimit(enabled: Boolean, limit: Int) {}
            override suspend fun getLastKnownTimezone() = "UTC"
            override suspend fun setLastKnownTimezone(zoneId: String) {}
            override suspend fun getLastReconciledDate() = "2026-10-12"
            override suspend fun setLastReconciledDate(dateKey: String) {}
            override suspend fun resetToDefaults() {}
        }
        val timeProvider = object : TimeProvider {
            override fun currentTimeMillis() = 1_760_000_000_000L
            override fun currentZoneId(): ZoneId = ZoneOffset.UTC
            override fun currentDateKey() = "2026-10-12"
            override fun dateKeyFor(epochMillis: Long, zoneId: ZoneId) = "2026-10-12"
            override fun millisUntilNextMidnight() = 10_000L
        }
        val coordinator = OverlayCoordinator(
            overlayManager = overlayManager,
            usageRepository = usageRepo,
            preferencesRepository = prefsRepo,
            timeProvider = timeProvider,
            applicationScope = testScope
        )
        val consentRepo = object : ConsentRepository {
            override fun observeConsentState(): Flow<Boolean> = consentFlow
            override suspend fun isConsentGranted() = consentFlow.value
            override suspend fun grantConsent(timestamp: Long) { consentFlow.value = true }
            override suspend fun revokeConsent() { consentFlow.value = false }
        }
        val ringBuffer = DiagnosticEventRingBuffer(capacity = 50)
        val pipeline = ShortVideoDetectionPipeline(
            CompositeShortVideoDetector(
                InstagramReelsDetector(PlatformDetectionConfig.Default),
                YouTubeShortsDetector(PlatformDetectionConfig.Default),
                FacebookReelsDetector(PlatformDetectionConfig.Default)
            ),
            IncrementUsageUseCase(usageRepo),
            DetectorHealthManager(),
            ringBuffer,
            coordinator,
            testScope
        )

        val serviceController = Robolectric.buildService(ScrollGuardAccessibilityService::class.java)
        val service = serviceController.create().get().apply {
            accessibilityStateRepository = object : AccessibilityStateRepository {
                override fun observeServiceState() = flowOf<AccessibilityServiceState>(AccessibilityServiceState.Connected)
                override suspend fun getServiceState() = AccessibilityServiceState.Connected
                override fun updateConnectionState(isConnected: Boolean) {}
            }
            eventRouter = AccessibilityEventRouter()
            detectionPipeline = pipeline
            this.overlayManager = this@OverlayRotationAndRevocationTest.overlayManager
            this.overlayCoordinator = coordinator
            consentRepository = consentRepo
            this.ringBuffer = ringBuffer
            devModeRepository = object : DiagnosticDevModeRepository {
                override val isDevModeEnabled: Flow<Boolean> = flowOf(false)
                override suspend fun setDevModeEnabled(enabled: Boolean) {}
            }
            applicationScope = testScope
        }

        ScrollGuardAccessibilityService::class.java
            .getDeclaredMethod("onServiceConnected")
            .apply { isAccessible = true }
            .invoke(service)
        testScope.advanceUntilIdle()

        // Enter blocked Reels surface -> triggers DailyLimitBlockingScreen intervention overlay
        coordinator.onDetectionResult(
            DetectionResult.Confirmed(
                app = ShortVideoApp.INSTAGRAM,
                eventId = "ig_blocked_1",
                confidence = DetectionConfidence.of(1.0f),
                timestamp = 1_760_000_001_000L
            )
        )
        testScope.advanceUntilIdle()
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        assertTrue(overlayManager.isInterventionVisible)
        assertTrue(overlayManager.presentationState.value is OverlayPresentationState.Intervention)
        assertTrue(windowManager.activeViews.isNotEmpty())

        // Revoke consent mid-intervention -> overlay must disappear cleanly without crashing & history preserved
        consentFlow.value = false
        testScope.advanceUntilIdle()
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        assertFalse(overlayManager.isInterventionVisible)
        assertFalse(overlayManager.isPillVisible)
        assertFalse(overlayManager.isAttached)
        assertEquals(OverlayPresentationState.Hidden, overlayManager.presentationState.value)
        assertTrue(windowManager.activeViews.isEmpty())
        assertTrue(windowManager.removeCount >= 1)
        assertEquals(5, usageSummaryFlow.value.totalCount)

        service.onDestroy()
        serviceController.destroy()
    }

    @Test
    fun orientationAndDensityChanges_recomputeOverlayLayoutParamsSafelyWithoutWindowLeaks() {
        val portraitConfig = Configuration(context.resources.configuration).apply {
            orientation = Configuration.ORIENTATION_PORTRAIT
            densityDpi = 320
        }
        val landscapeConfig = Configuration(context.resources.configuration).apply {
            orientation = Configuration.ORIENTATION_LANDSCAPE
            densityDpi = 480
        }
        val portraitContext = context.createConfigurationContext(portraitConfig)
        val landscapeContext = context.createConfigurationContext(landscapeConfig)

        val portraitPill = AccessibilityOverlayManager.createPillLayoutParams(portraitContext)
        val landscapePill = AccessibilityOverlayManager.createPillLayoutParams(landscapeContext)
        val landscapeIntervention = AccessibilityOverlayManager.createInterventionLayoutParams(landscapeContext)

        assertTrue(landscapePill.x > portraitPill.x)
        assertEquals(WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, landscapePill.type)
        assertEquals(WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, landscapeIntervention.type)
        assertEquals(WindowManager.LayoutParams.MATCH_PARENT, landscapeIntervention.width)

        // Show pill in portrait, detach on config rotation, attach in landscape, then hideAll
        overlayManager.attachService(portraitContext)
        overlayManager.showPill(ShortVideoApp.YOUTUBE, currentCount = 12, dailyLimit = 50)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals(1, windowManager.activeViews.size)

        overlayManager.hideAll()
        overlayManager.attachService(landscapeContext)
        overlayManager.showPill(ShortVideoApp.YOUTUBE, currentCount = 13, dailyLimit = 50)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals(1, windowManager.activeViews.size)
        assertTrue(overlayManager.isPillVisible)

        overlayManager.hideAll()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals(0, windowManager.activeViews.size)
        assertFalse(overlayManager.isAttached)
    }
}
