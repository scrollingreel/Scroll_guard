package com.scrollguard.android.security

import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.scrollguard.android.accessibility.AccessibilityEventRouter
import com.scrollguard.android.accessibility.PrivacySafeLogger
import com.scrollguard.android.accessibility.ScrollGuardAccessibilityService
import com.scrollguard.android.accessibility.ShortLivedNodeProcessor
import com.scrollguard.android.detector.CompositeShortVideoDetector
import com.scrollguard.android.detector.DetectorHealthManager
import com.scrollguard.android.detector.FacebookReelsDetector
import com.scrollguard.android.detector.InstagramReelsDetector
import com.scrollguard.android.detector.ShortVideoDetectionPipeline
import com.scrollguard.android.detector.SyntheticTreeFixtures
import com.scrollguard.android.detector.YouTubeShortsDetector
import com.scrollguard.android.ui.diagnostic.DiagnosticViewModel
import com.scrollguard.core.data.diagnostic.DiagnosticEventRingBuffer
import com.scrollguard.core.domain.model.DailyUsageSummary
import com.scrollguard.core.domain.model.DiagnosticDetectorEvent
import com.scrollguard.core.domain.model.QuotaState
import com.scrollguard.core.domain.model.RecordEventResult
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.model.StreakRecord
import com.scrollguard.core.domain.model.UsageRecord
import com.scrollguard.core.domain.repository.DiagnosticDevModeRepository
import com.scrollguard.core.domain.repository.UsageRepository
import com.scrollguard.core.domain.usecase.IncrementUsageUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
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
import org.robolectric.annotation.Config
import java.io.PrintWriter
import java.io.StringWriter

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PrivacyBoundarySecurityTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        PrivacySafeLogger.setDebugLoggingForTest(null)
        PrivacySafeLogger.configureDebugLogging(false)
    }

    @After
    fun tearDown() {
        PrivacySafeLogger.setDebugLoggingForTest(null)
        PrivacySafeLogger.configureDebugLogging(false)
        Dispatchers.resetMain()
    }

    @Test
    fun privacySafeLogger_redactsHandlesPhoneNumbersPathsAndPreservesSafeStructuralLogs() {
        val raw = "DM from @secret_creator phone +1 555-234-5678 file /data/user/0/com.scrollguard.android/databases/scrollguard.db email me@test.com url https://evil.example.org/x"
        val sanitized = PrivacySafeLogger.sanitize(raw)

        assertFalse(sanitized.contains("@secret_creator"))
        assertFalse(sanitized.contains("555-234-5678"))
        assertFalse(sanitized.contains("/data/user/0/com.scrollguard.android/databases/scrollguard.db"))
        assertFalse(sanitized.contains("me@test.com"))
        assertFalse(sanitized.contains("https://evil.example.org"))
        assertTrue(sanitized.contains("[REDACTED_HANDLE]"))
        assertTrue(sanitized.contains("[REDACTED_NUMBER]"))
        assertTrue(sanitized.contains("[REDACTED_PATH]"))
        assertTrue(sanitized.contains("[REDACTED_EMAIL]"))
        assertTrue(sanitized.contains("[REDACTED_URL]"))
        assertFalse(PrivacySafeLogger.isPrivacySafe(raw))

        val structural = "Event received: app=Instagram, type=TYPE_WINDOW_CONTENT_CHANGED, time=1728500000000, nodes=12"
        assertTrue(PrivacySafeLogger.isPrivacySafe(structural))
        assertEquals(structural, PrivacySafeLogger.sanitize(structural))
    }

    @Test
    fun privacySafeLogger_safeExceptionTagOmitsArbitraryExceptionMessage() {
        val ex = IllegalStateException("Sensitive package content leaked in exception message")
        val tag = PrivacySafeLogger.safeExceptionTag(ex)
        assertEquals("IllegalStateException", tag)
        assertFalse(tag.contains("Sensitive"))
    }

    @Test
    fun shortLivedNodeProcessor_neverExtractsTextOrContentDescription() {
        val secretText = "MySecretPassword987!"
        val secretDescription = "Private message from @alice on https://bank.example.com"

        val child = AccessibilityNodeInfo.obtain().apply {
            className = "androidx.viewpager.widget.ViewPager"
            viewIdResourceName = "com.instagram.android:id/clips_viewer"
            isScrollable = true
            isVisibleToUser = true
            text = secretText
            contentDescription = secretDescription
        }
        val root = AccessibilityNodeInfo.obtain().apply {
            className = "android.widget.FrameLayout"
            viewIdResourceName = "com.instagram.android:id/root_container"
            isVisibleToUser = true
            text = "TopLevelSecretText"
            contentDescription = "TopLevelSecretDesc"
        }

        // Verify extraction & probe directly on nodes containing populated text & contentDescription
        val evidence = ShortLivedNodeProcessor.extractStructure(child)
        assertNotNull(evidence)
        val evidenceString = evidence.toString()
        assertFalse(evidenceString.contains(secretText))
        assertFalse(evidenceString.contains(secretDescription))
        assertFalse(evidenceString.contains("@alice"))
        assertFalse(evidenceString.contains("bank.example.com"))

        val probe = ShortLivedNodeProcessor.probeDeepStructure(child)
        val probeString = probe.toString()
        assertFalse(probeString.contains(secretText))
        assertFalse(probeString.contains(secretDescription))

        val rootEvidence = ShortLivedNodeProcessor.extractStructure(root)
        assertNotNull(rootEvidence)
        assertFalse(rootEvidence.toString().contains("TopLevelSecret"))
    }

    @Test
    fun detectionPipeline_doesNotBufferTelemetryWhenDiagnosticsDisabled() {
        val ringBuffer = DiagnosticEventRingBuffer(50).apply {
            setDiagnosticsEnabled(false)
        }
        val fakeRepo = object : UsageRepository {
            override suspend fun recordView(app: ShortVideoApp, eventId: String, timestamp: Long): RecordEventResult {
                val quota = QuotaState(app, 1, 10, 9, 1, null, false, QuotaState.Urgency.Normal, QuotaState.BlockReason.None)
                return RecordEventResult.Success(quota)
            }
            override fun observeDailyUsage(dateKey: String): Flow<DailyUsageSummary> = emptyFlow()
            override suspend fun getDailyUsage(dateKey: String): DailyUsageSummary = DailyUsageSummary(dateKey)
            override fun observeEvents(dateKey: String): Flow<List<UsageRecord>> = emptyFlow()
            override suspend fun rebuildDailyStats(dateKey: String) {}
            override suspend fun purgeEventsOlderThan(cutoffTimestamp: Long): Int = 0
            override suspend fun clearAllHistory() {}
            override fun observeStreak(): Flow<StreakRecord> = emptyFlow()
            override suspend fun getStreak(): StreakRecord = StreakRecord()
            override suspend fun updateStreak(streak: StreakRecord) {}
        }
        val pipeline = ShortVideoDetectionPipeline(
            compositeDetector = CompositeShortVideoDetector(
                InstagramReelsDetector(),
                YouTubeShortsDetector(),
                FacebookReelsDetector()
            ),
            incrementUsageUseCase = IncrementUsageUseCase(fakeRepo),
            healthManager = DetectorHealthManager(),
            ringBuffer = ringBuffer,
            applicationScope = TestScope(UnconfinedTestDispatcher())
        )
        pipeline.establishBaseline(ShortVideoApp.INSTAGRAM, null)
        val router = AccessibilityEventRouter(pipeline)

        val event = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
            packageName = "com.instagram.android"
            eventTime = 5000L
        }
        router.onAccessibilityEvent(event, SyntheticTreeFixtures.createInstagramReelsTree(itemId = 1))

        assertEquals(0, ringBuffer.size())
        assertTrue(ringBuffer.getEvents().isEmpty())
        assertEquals(0L, ringBuffer.counters.value.detectorEvaluations)
    }

    @Test
    fun diagnosticViewModel_clearingOnDevModeDisableWipesRingBuffer() = runTest(testDispatcher) {
        val ringBuffer = DiagnosticEventRingBuffer(50).apply {
            setDiagnosticsEnabled(true)
            record(
                DiagnosticDetectorEvent(
                    app = ShortVideoApp.INSTAGRAM,
                    timestamp = 1000L,
                    eventType = AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED,
                    state = "InShortMode",
                    confidenceScore = 0.9f,
                    outcome = "Confirmed",
                    reasonCode = "REEL_TRANSITION",
                    matchedContainerId = "clips_viewer"
                )
            )
        }
        val repo = object : DiagnosticDevModeRepository {
            private val flow = MutableStateFlow(true)
            override val isDevModeEnabled: Flow<Boolean> = flow.asStateFlow()
            override suspend fun setDevModeEnabled(enabled: Boolean) {
                flow.value = enabled
            }
        }
        val vm = DiagnosticViewModel(repo, DetectorHealthManager(), ringBuffer)
        advanceUntilIdle()
        assertEquals(1, ringBuffer.size())

        vm.toggleDevMode(false)
        advanceUntilIdle()

        assertFalse(ringBuffer.isDiagnosticsEnabled())
        assertEquals(0, ringBuffer.size())
        assertTrue(vm.recentEvents.value.isEmpty())
    }

    @Test
    fun accessibilityServiceDump_isSuppressedWhenNotDebuggableAndEmitsStructuralOnlyWhenDebuggable() {
        val service = Robolectric.buildService(ScrollGuardAccessibilityService::class.java).get()
        service.ringBuffer = DiagnosticEventRingBuffer(50)

        service.isDebuggableForTest = false
        val releaseWriter = StringWriter()
        service.writeDiagnosticsDump(PrintWriter(releaseWriter))
        assertEquals("", releaseWriter.toString().trim())

        service.isDebuggableForTest = true
        val debugWriter = StringWriter()
        service.writeDiagnosticsDump(PrintWriter(debugWriter))
        assertTrue(debugWriter.toString().contains("ScrollGuard AccessibilityService Diagnostics"))
    }
}
