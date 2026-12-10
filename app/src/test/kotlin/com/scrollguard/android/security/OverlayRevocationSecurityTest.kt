package com.scrollguard.android.security

import android.content.Context
import android.net.Uri
import android.os.Bundle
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
import com.scrollguard.android.overlay.AccessibilityOverlayManager
import com.scrollguard.android.overlay.OverlayCoordinator
import com.scrollguard.core.data.diagnostic.DiagnosticEventRingBuffer
import com.scrollguard.core.domain.model.DailyUsageSummary
import com.scrollguard.core.domain.model.DetectionConfidence
import com.scrollguard.core.domain.model.DetectionResult
import com.scrollguard.core.domain.model.QuotaState
import com.scrollguard.core.domain.model.RecordEventResult
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.model.StreakRecord
import com.scrollguard.core.domain.model.UsageLimit
import com.scrollguard.core.domain.model.UsageRecord
import com.scrollguard.core.domain.overlay.OverlayManager
import com.scrollguard.core.domain.overlay.OverlayPresentationState
import com.scrollguard.core.domain.repository.PreferencesRepository
import com.scrollguard.core.domain.repository.UsageRepository
import com.scrollguard.core.domain.time.TimeProvider
import com.scrollguard.core.domain.usecase.IncrementUsageUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
class OverlayRevocationSecurityTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun nonTargetPackages_exitBeforeRootAcquisitionOrPipelineEvaluation() {
        val fakeOverlay = RecordingOverlayManager()
        val scope = TestScope(UnconfinedTestDispatcher())
        val coordinator = createCoordinator(fakeOverlay, scope)
        val usageRepo = RecordingUsageRepository()
        val pipeline = ShortVideoDetectionPipeline(
            compositeDetector = CompositeShortVideoDetector(
                InstagramReelsDetector(),
                YouTubeShortsDetector(),
                FacebookReelsDetector()
            ),
            incrementUsageUseCase = IncrementUsageUseCase(usageRepo),
            healthManager = DetectorHealthManager(),
            ringBuffer = DiagnosticEventRingBuffer(50),
            overlayCoordinator = coordinator,
            applicationScope = scope
        )

        val service = Robolectric.buildService(ScrollGuardAccessibilityService::class.java).get().apply {
            ringBuffer = DiagnosticEventRingBuffer(50)
            overlayCoordinator = coordinator
            overlayManager = fakeOverlay
            detectionPipeline = pipeline
            eventRouter = AccessibilityEventRouter(pipeline)
            setConsentGrantedForTest(true)
        }

        val nonTargetPackages = listOf(
            "com.android.chrome",
            "com.whatsapp",
            "com.android.settings",
            null
        )

        nonTargetPackages.forEachIndexed { idx, pkg ->
            val event = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
                packageName = pkg
                eventTime = 1000L + idx
            }
            service.handleAccessibilityEvent(event)
        }

        assertEquals(0, service.rootAcquisitionCountForTest)
        assertEquals(0, usageRepo.recordedCount)
        assertNull(coordinator.activeApp)
    }

    @Test
    fun unconsentedState_ignoresTargetPackageEventsCompletely() {
        val fakeOverlay = RecordingOverlayManager()
        val scope = TestScope(UnconfinedTestDispatcher())
        val coordinator = createCoordinator(fakeOverlay, scope)
        val usageRepo = RecordingUsageRepository()
        val pipeline = ShortVideoDetectionPipeline(
            compositeDetector = CompositeShortVideoDetector(
                InstagramReelsDetector(),
                YouTubeShortsDetector(),
                FacebookReelsDetector()
            ),
            incrementUsageUseCase = IncrementUsageUseCase(usageRepo),
            healthManager = DetectorHealthManager(),
            ringBuffer = DiagnosticEventRingBuffer(50),
            overlayCoordinator = coordinator,
            applicationScope = scope
        )

        val service = Robolectric.buildService(ScrollGuardAccessibilityService::class.java).get().apply {
            ringBuffer = DiagnosticEventRingBuffer(50)
            overlayCoordinator = coordinator
            overlayManager = fakeOverlay
            detectionPipeline = pipeline
            eventRouter = AccessibilityEventRouter(pipeline)
            setConsentGrantedForTest(false)
        }

        val event = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
            packageName = "com.instagram.android"
            eventTime = 5000L
        }
        service.handleAccessibilityEvent(event)

        assertEquals(0, service.rootAcquisitionCountForTest)
        assertEquals(0, usageRepo.recordedCount)
    }

    @Test
    fun queuedShowPillAndIntervention_abortedAfterHideAllOrDetachService() {
        val overlayManager = AccessibilityOverlayManager(context)
        val fakeWm = FakeWindowManager()
        overlayManager.setWindowManager(fakeWm)
        overlayManager.attachService(context)

        val mainShadow = Shadows.shadowOf(Looper.getMainLooper())
        mainShadow.pause()

        // Queue showPill and showIntervention from a worker thread so mainHandler.post enqueues them
        val t = Thread {
            overlayManager.showPill(
                app = ShortVideoApp.INSTAGRAM,
                currentCount = 5,
                dailyLimit = 20,
                isBlocked = false
            )
            overlayManager.showIntervention(
                app = ShortVideoApp.INSTAGRAM,
                currentCount = 20,
                dailyLimit = 20,
                isGlobal = false
            )
        }
        t.start()
        t.join()

        // Simulate immediate consent revocation + service teardown before queued runnables execute
        overlayManager.detachService()
        mainShadow.idle()

        assertFalse(overlayManager.isPillVisible)
        assertFalse(overlayManager.isInterventionVisible)
        assertEquals(OverlayPresentationState.Hidden, overlayManager.presentationState.value)
        assertEquals(0, fakeWm.addViewCallCount)
    }

    @Test
    fun stoppedOverlayCoordinator_ignoresSubsequentConfirmedResultsUntilRestarted() {
        val fakeOverlay = RecordingOverlayManager()
        val job = Job()
        val scope = CoroutineScope(UnconfinedTestDispatcher() + job)
        val coordinator = createCoordinator(fakeOverlay, scope)

        coordinator.stop()
        coordinator.onDetectionResult(
            DetectionResult.Confirmed(
                app = ShortVideoApp.YOUTUBE,
                eventId = "revoked-evt-1",
                confidence = DetectionConfidence.MAX,
                timestamp = 1000L
            )
        )

        assertNull(coordinator.activeApp)
        assertEquals(0, fakeOverlay.showPillCalls)

        coordinator.start()
        coordinator.onDetectionResult(
            DetectionResult.Confirmed(
                app = ShortVideoApp.YOUTUBE,
                eventId = "resumed-evt-2",
                confidence = DetectionConfidence.MAX,
                timestamp = 2000L
            )
        )

        assertEquals(ShortVideoApp.YOUTUBE, coordinator.activeApp)
        assertTrue(fakeOverlay.showPillCalls >= 1)
        job.cancel()
    }

    private fun createCoordinator(overlay: OverlayManager, scope: CoroutineScope): OverlayCoordinator {
        return OverlayCoordinator(
            overlayManager = overlay,
            usageRepository = RecordingUsageRepository(),
            preferencesRepository = object : PreferencesRepository {
                override fun observeLimits(): Flow<UsageLimit> = flowOf(UsageLimit())
                override suspend fun getLimits(): UsageLimit = UsageLimit()
                override suspend fun setAppLimit(app: ShortVideoApp, limit: Int) {}
                override suspend fun setGlobalLimit(enabled: Boolean, limit: Int) {}
                override suspend fun getLastKnownTimezone(): String = "UTC"
                override suspend fun setLastKnownTimezone(zoneId: String) {}
                override suspend fun getLastReconciledDate(): String = "2026-12-10"
                override suspend fun setLastReconciledDate(dateKey: String) {}
                override suspend fun resetToDefaults() {}
            },
            timeProvider = object : TimeProvider {
                override fun currentTimeMillis(): Long = 1000L
                override fun currentZoneId(): ZoneId = ZoneOffset.UTC
                override fun currentDateKey(): String = "2026-12-10"
                override fun dateKeyFor(epochMillis: Long, zoneId: ZoneId): String = "2026-12-10"
                override fun millisUntilNextMidnight(): Long = 1000L
            },
            applicationScope = scope
        )
    }

    private class RecordingOverlayManager : OverlayManager {
        private val _state = MutableStateFlow<OverlayPresentationState>(OverlayPresentationState.Hidden)
        override val presentationState = _state.asStateFlow()
        var showPillCalls = 0

        override fun showPill(app: ShortVideoApp, currentCount: Int, dailyLimit: Int, isBlocked: Boolean) {
            showPillCalls++
            _state.value = OverlayPresentationState.Pill(app, currentCount, dailyLimit, isBlocked)
        }

        override fun showIntervention(app: ShortVideoApp, currentCount: Int, dailyLimit: Int, isGlobal: Boolean) {
            _state.value = OverlayPresentationState.Intervention(app, currentCount, dailyLimit, isGlobal)
        }

        override fun hidePill() {
            _state.value = OverlayPresentationState.Hidden
        }

        override fun hideIntervention() {
            _state.value = OverlayPresentationState.Hidden
        }

        override fun hideAll() {
            _state.value = OverlayPresentationState.Hidden
        }
    }

    private class RecordingUsageRepository : UsageRepository {
        var recordedCount = 0

        override suspend fun recordView(app: ShortVideoApp, eventId: String, timestamp: Long): RecordEventResult {
            recordedCount++
            val quota = QuotaState(app, recordedCount, 10, 9, recordedCount, null, false, QuotaState.Urgency.Normal, QuotaState.BlockReason.None)
            return RecordEventResult.Success(quota)
        }

        override fun observeDailyUsage(dateKey: String): Flow<DailyUsageSummary> = flowOf(DailyUsageSummary(dateKey))
        override suspend fun getDailyUsage(dateKey: String): DailyUsageSummary = DailyUsageSummary(dateKey)
        override fun observeEvents(dateKey: String): Flow<List<UsageRecord>> = emptyFlow()
        override suspend fun rebuildDailyStats(dateKey: String) {}
        override suspend fun purgeEventsOlderThan(cutoffTimestamp: Long): Int = 0
        override suspend fun clearAllHistory() {}
        override fun observeStreak(): Flow<StreakRecord> = emptyFlow()
        override suspend fun getStreak(): StreakRecord = StreakRecord()
        override suspend fun updateStreak(streak: StreakRecord) {}
    }

    private class FakeWindowManager : WindowManager {
        var addViewCallCount = 0
        @Deprecated("Deprecated in Java")
        override fun getDefaultDisplay() = null
        override fun removeViewImmediate(view: View?) {}
        override fun addView(view: View?, params: ViewGroup.LayoutParams?) {
            addViewCallCount++
        }
        override fun updateViewLayout(view: View?, params: ViewGroup.LayoutParams?) {}
        override fun removeView(view: View?) {}
    }
}
