package com.scrollguard.android.accessibility

import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import com.scrollguard.android.detector.CompositeShortVideoDetector
import com.scrollguard.android.detector.DetectorHealthManager
import com.scrollguard.android.detector.FacebookReelsDetector
import com.scrollguard.android.detector.InstagramReelsDetector
import com.scrollguard.android.detector.ShortVideoDetectionPipeline
import com.scrollguard.android.detector.StructuralMatcher
import com.scrollguard.android.detector.YouTubeShortsDetector
import com.scrollguard.android.overlay.OverlayCoordinator
import com.scrollguard.core.data.diagnostic.DiagnosticEventRingBuffer
import com.scrollguard.core.domain.model.AccessibilityServiceState
import com.scrollguard.core.domain.model.DetectionResult
import com.scrollguard.core.domain.model.PlatformDetectionConfig
import com.scrollguard.core.domain.model.QuotaState
import com.scrollguard.core.domain.model.RecordEventResult
import com.scrollguard.core.domain.model.DailyUsageSummary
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DeepTraversalAndRootResolutionTest {

    @Suppress("DEPRECATION")
    private fun obtainNode(
        pkg: String,
        className: String = "android.widget.FrameLayout",
        viewId: String? = null,
        isScrollable: Boolean = false,
        isVisibleToUser: Boolean = true,
        text: CharSequence? = null,
        contentDescription: CharSequence? = null
    ): AccessibilityNodeInfo = AccessibilityNodeInfo.obtain().apply {
        this.packageName = pkg
        this.className = className
        if (viewId != null) this.viewIdResourceName = viewId
        this.isScrollable = isScrollable
        this.isVisibleToUser = isVisibleToUser
        if (text != null) this.text = text
        if (contentDescription != null) this.contentDescription = contentDescription
    }

    @Test
    fun extractStructure_reachesDepth18InsideDefaultMaxDepth20AndDetectsReels() {
        var current = obtainNode(pkg = "com.instagram.android", className = "android.widget.FrameLayout")
        val root = current

        for (depth in 1..17) {
            val isTarget = depth == 17
            val child = obtainNode(
                pkg = "com.instagram.android",
                className = if (isTarget) "androidx.viewpager2.widget.ViewPager2" else "android.widget.FrameLayout",
                viewId = if (isTarget) "com.instagram.android:id/clips_viewer" else "com.instagram.android:id/wrapper_$depth",
                isScrollable = isTarget
            )
            Shadows.shadowOf(current).addChild(child)
            current = child
        }
        val leaf = obtainNode(
            pkg = "com.instagram.android",
            viewId = "com.instagram.android:id/clips_video_container"
        )
        Shadows.shadowOf(current).addChild(leaf)

        val evidence = ShortLivedNodeProcessor.extractStructure(root)
        assertNotNull(evidence)
        assertEquals(19, StructuralMatcher.countNodes(evidence))
        assertTrue(StructuralMatcher.hasAnyVisibleViewIdSubstring(evidence, "clips_viewer"))
        assertTrue(StructuralMatcher.hasAnyVisibleClassName(evidence, "ViewPager2"))

        val detector = InstagramReelsDetector(PlatformDetectionConfig.Default)
        val eval = detector.onNodeHierarchyChanged(evidence, 32, 1000L)
        assertTrue(eval is DetectionResult.Evaluating)
        assertEquals(1.0f, (eval as DetectionResult.Evaluating).confidence.score, 0.001f)
    }

    @Test
    fun extractStructure_andProbeDeepStructure_enforceMaxNodesAndZeroPiiGuarantee() {
        val root = obtainNode(
            pkg = "com.google.android.youtube",
            viewId = "com.google.android.youtube:id/root",
            text = "PRIVATE_TEXT_SHOULD_NEVER_APPEAR",
            contentDescription = "SECRET_CAPTION_NEVER_CAPTURED"
        )

        // Build 15 parent containers each with 40 children (600+ nodes > 450 & 500 caps)
        for (groupIdx in 0 until 15) {
            val group = obtainNode(
                pkg = "com.google.android.youtube",
                className = "android.widget.LinearLayout",
                viewId = "com.google.android.youtube:id/group_$groupIdx",
                isScrollable = groupIdx == 0,
                text = "Sensitive comment #$groupIdx",
                contentDescription = "Author name #$groupIdx"
            )
            Shadows.shadowOf(root).addChild(group)
            for (leafIdx in 0 until 40) {
                val leaf = obtainNode(
                    pkg = "com.google.android.youtube",
                    className = "android.widget.TextView",
                    viewId = "com.google.android.youtube:id/leaf_${groupIdx}_$leafIdx",
                    text = "Sensitive body $leafIdx",
                    contentDescription = "Private DM $leafIdx"
                )
                Shadows.shadowOf(group).addChild(leaf)
            }
        }

        val evidence = ShortLivedNodeProcessor.extractStructure(root)
        assertNotNull(evidence)
        assertEquals(450, StructuralMatcher.countNodes(evidence))

        val probe = ShortLivedNodeProcessor.probeDeepStructure(root)
        assertEquals(500, probe.totalNodes)
        val serializedProbe = (probe.viewIdsByDepth + probe.scrollableSignatures).joinToString(" ")
        assertFalse(serializedProbe.contains("PRIVATE_TEXT"))
        assertFalse(serializedProbe.contains("SECRET_CAPTION"))
        assertFalse(serializedProbe.contains("Sensitive"))
        assertFalse(serializedProbe.contains("Author"))
        assertFalse(serializedProbe.contains("Private DM"))
    }

    @Test
    @Suppress("DEPRECATION")
    fun resolveRootForEvent_fallsBackToTargetApplicationWindowWhenOverlayOrImeActive() {
        val serviceController = Robolectric.buildService(ScrollGuardAccessibilityService::class.java)
        val service = serviceController.create().get()

        val imeRoot = obtainNode(pkg = "com.google.android.inputmethod.latin", viewId = "ime:id/keyboard")
        val imeWindow = AccessibilityWindowInfo.obtain().apply {
            Shadows.shadowOf(this).setType(AccessibilityWindowInfo.TYPE_INPUT_METHOD)
            Shadows.shadowOf(this).setActive(true)
            Shadows.shadowOf(this).setFocused(true)
            Shadows.shadowOf(this).setRoot(imeRoot)
        }

        val ytRoot = obtainNode(
            pkg = "com.google.android.youtube",
            viewId = "com.google.android.youtube:id/reel_recycler",
            isScrollable = true
        )
        val ytAppWindow = AccessibilityWindowInfo.obtain().apply {
            Shadows.shadowOf(this).setType(AccessibilityWindowInfo.TYPE_APPLICATION)
            Shadows.shadowOf(this).setRoot(ytRoot)
        }

        Shadows.shadowOf(service).setWindows(listOf(imeWindow, ytAppWindow))

        val method = ScrollGuardAccessibilityService::class.java.getDeclaredMethod(
            "resolveRootForEvent",
            String::class.java,
            AccessibilityNodeInfo::class.java
        )
        method.isAccessible = true

        val resolvedFromWindow = method.invoke(service, "com.google.android.youtube", null) as AccessibilityNodeInfo?
        assertNotNull(resolvedFromWindow)
        assertEquals("com.google.android.youtube", resolvedFromWindow?.packageName?.toString())
        assertEquals("com.google.android.youtube:id/reel_recycler", resolvedFromWindow?.viewIdResourceName)

        // When no window matches, falls back cleanly to eventSource
        Shadows.shadowOf(service).setWindows(emptyList())
        val igChild = obtainNode(pkg = "com.instagram.android", viewId = "com.instagram.android:id/clips_viewer")

        val resolvedFromSource = method.invoke(service, "com.instagram.android", igChild) as AccessibilityNodeInfo?
        assertNotNull(resolvedFromSource)
        assertEquals("com.instagram.android:id/clips_viewer", resolvedFromSource?.viewIdResourceName)

        // When no window, active root, or source matches, returns null cleanly
        assertNull(method.invoke(service, "com.instagram.android", null))
        serviceController.destroy()
    }

    @Test
    @Suppress("DEPRECATION")
    fun handleAccessibilityEvent_revokedConsentBlocksAllPipelineAndRingBufferProcessing() {
        val serviceController = Robolectric.buildService(ScrollGuardAccessibilityService::class.java)
        val service = serviceController.create().get()

        val testScope = TestScope(UnconfinedTestDispatcher())
        val ringBuffer = DiagnosticEventRingBuffer(capacity = 50).apply { setDiagnosticsEnabled(true) }
        val healthManager = DetectorHealthManager()
        val fakeUsageRepo = object : UsageRepository {
            var recorded = 0
            override suspend fun recordView(app: ShortVideoApp, eventId: String, timestamp: Long): RecordEventResult {
                recorded++
                val q = QuotaState.evaluate(app = app, appCount = recorded, appLimit = 20, totalCount = recorded, limits = UsageLimit())
                return RecordEventResult.Success(quotaState = q)
            }
            override fun observeDailyUsage(dateKey: String): Flow<DailyUsageSummary> = flowOf(DailyUsageSummary(dateKey))
            override suspend fun getDailyUsage(dateKey: String) = DailyUsageSummary(dateKey)
            override fun observeEvents(dateKey: String): Flow<List<UsageRecord>> = flowOf(emptyList())
            override suspend fun rebuildDailyStats(dateKey: String) {}
            override suspend fun purgeEventsOlderThan(cutoffTimestamp: Long) = 0
            override suspend fun clearAllHistory() {}
            override fun observeStreak(): Flow<StreakRecord> = flowOf(StreakRecord(0, 0, ""))
            override suspend fun getStreak() = StreakRecord(0, 0, "")
            override suspend fun updateStreak(streak: StreakRecord) {}
        }

        service.accessibilityStateRepository = object : AccessibilityStateRepository {
            private val flow = MutableStateFlow<AccessibilityServiceState>(AccessibilityServiceState.ConsentPending)
            override fun observeServiceState(): Flow<AccessibilityServiceState> = flow
            override suspend fun getServiceState() = flow.value
            override fun updateConnectionState(isConnected: Boolean) {}
        }
        service.eventRouter = AccessibilityEventRouter()
        service.overlayManager = object : OverlayManager {
            override val presentationState = MutableStateFlow<OverlayPresentationState>(OverlayPresentationState.Hidden)
            override fun showPill(app: ShortVideoApp, currentCount: Int, dailyLimit: Int, isBlocked: Boolean) {}
            override fun showIntervention(app: ShortVideoApp, currentCount: Int, dailyLimit: Int, isGlobal: Boolean) {}
            override fun hidePill() {}
            override fun hideIntervention() {}
            override fun hideAll() {}
        }
        service.overlayCoordinator = OverlayCoordinator.createNoOp(testScope)
        service.consentRepository = object : ConsentRepository {
            override fun observeConsentState(): Flow<Boolean> = flowOf(false)
            override suspend fun isConsentGranted() = false
            override suspend fun grantConsent(timestamp: Long) {}
            override suspend fun revokeConsent() {}
        }
        service.ringBuffer = ringBuffer
        service.devModeRepository = object : DiagnosticDevModeRepository {
            override val isDevModeEnabled: Flow<Boolean> = flowOf(true)
            override suspend fun setDevModeEnabled(enabled: Boolean) {}
        }
        service.applicationScope = testScope
        service.detectionPipeline = ShortVideoDetectionPipeline(
            compositeDetector = CompositeShortVideoDetector(
                InstagramReelsDetector(PlatformDetectionConfig.Default),
                YouTubeShortsDetector(PlatformDetectionConfig.Default),
                FacebookReelsDetector(PlatformDetectionConfig.Default)
            ),
            incrementUsageUseCase = IncrementUsageUseCase(fakeUsageRepo),
            healthManager = healthManager,
            ringBuffer = ringBuffer,
            overlayCoordinator = service.overlayCoordinator,
            applicationScope = testScope
        )
        service.eventRouter.setConsumer(service.detectionPipeline)

        service.setConsentGrantedForTest(false)
        val igRoot = obtainNode(
            pkg = "com.instagram.android",
            className = "androidx.viewpager2.widget.ViewPager2",
            viewId = "com.instagram.android:id/clips_viewer",
            isScrollable = true
        )
        val window = AccessibilityWindowInfo.obtain().apply {
            Shadows.shadowOf(this).setType(AccessibilityWindowInfo.TYPE_APPLICATION)
            Shadows.shadowOf(this).setRoot(igRoot)
        }
        Shadows.shadowOf(service).setWindows(listOf(window))

        val event = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
            packageName = "com.instagram.android"
        }
        service.handleAccessibilityEvent(event)

        assertEquals(1L, ringBuffer.counters.value.accessibilityEventsReceived)
        assertEquals(0L, ringBuffer.counters.value.rootNodesObtained)
        assertEquals(0L, ringBuffer.counters.value.detectorEvaluations)
        assertEquals(0, fakeUsageRepo.recorded)
        assertTrue(ringBuffer.eventsFlow.value.isEmpty())

        // Now grant consent -> service extracts root, populates extraction counters, and runs detector pipeline
        service.setConsentGrantedForTest(true)
        service.handleAccessibilityEvent(event)
        assertEquals(2L, ringBuffer.counters.value.accessibilityEventsReceived)
        assertEquals(1L, ringBuffer.counters.value.rootNodesObtained)
        assertTrue(ringBuffer.counters.value.nodesInspected >= 1L)
        assertEquals(1L, ringBuffer.counters.value.detectorEvaluations)

        service.onDestroy()
        serviceController.destroy()
    }
}
