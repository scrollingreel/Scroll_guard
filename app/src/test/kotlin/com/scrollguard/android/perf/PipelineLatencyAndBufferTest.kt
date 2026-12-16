package com.scrollguard.android.perf

import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.scrollguard.android.accessibility.ShortLivedNodeProcessor
import com.scrollguard.android.detector.CompositeShortVideoDetector
import com.scrollguard.android.detector.DetectorHealthManager
import com.scrollguard.android.detector.FacebookReelsDetector
import com.scrollguard.android.detector.InstagramReelsDetector
import com.scrollguard.android.detector.ShortVideoDetectionPipeline
import com.scrollguard.android.detector.StructuralMatcher
import com.scrollguard.android.detector.YouTubeShortsDetector
import com.scrollguard.android.overlay.OverlayCoordinator
import com.scrollguard.core.data.diagnostic.DiagnosticEventRingBuffer
import com.scrollguard.core.domain.model.DailyUsageSummary
import com.scrollguard.core.domain.model.DiagnosticDetectorEvent
import com.scrollguard.core.domain.model.NodeStructureEvidence
import com.scrollguard.core.domain.model.PlatformDetectionConfig
import com.scrollguard.core.domain.model.QuotaState
import com.scrollguard.core.domain.model.RecordEventResult
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.model.StreakRecord
import com.scrollguard.core.domain.model.UsageLimit
import com.scrollguard.core.domain.model.UsageRecord
import com.scrollguard.core.domain.repository.UsageRepository
import com.scrollguard.core.domain.usecase.IncrementUsageUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PipelineLatencyAndBufferTest {

    @Suppress("DEPRECATION")
    private fun build450NodeTree(): AccessibilityNodeInfo {
        val root = AccessibilityNodeInfo.obtain().apply {
            packageName = "com.instagram.android"
            className = "android.widget.FrameLayout"
            viewIdResourceName = "com.instagram.android:id/root"
            isVisibleToUser = true
        }
        var pagerParent = root
        // Nest 8 levels before placing the clips_viewer container
        for (d in 1..8) {
            val container = AccessibilityNodeInfo.obtain().apply {
                packageName = "com.instagram.android"
                className = if (d == 8) "androidx.viewpager2.widget.ViewPager2" else "android.widget.FrameLayout"
                viewIdResourceName = if (d == 8) "com.instagram.android:id/clips_viewer" else "com.instagram.android:id/wrap_$d"
                isScrollable = (d == 8)
                isVisibleToUser = true
            }
            Shadows.shadowOf(pagerParent).addChild(container)
            pagerParent = container
        }
        // Populate 23 * 20 = 460 child nodes so total tree exceeds 450 and saturates DEFAULT_MAX_NODES=450
        for (branch in 0 until 23) {
            val row = AccessibilityNodeInfo.obtain().apply {
                packageName = "com.instagram.android"
                className = "android.view.ViewGroup"
                viewIdResourceName = "com.instagram.android:id/row_$branch"
                isVisibleToUser = true
            }
            Shadows.shadowOf(pagerParent).addChild(row)
            for (leaf in 0 until 19) {
                val item = AccessibilityNodeInfo.obtain().apply {
                    packageName = "com.instagram.android"
                    className = "android.widget.ImageView"
                    viewIdResourceName = "com.instagram.android:id/leaf_${branch}_$leaf"
                    isVisibleToUser = true
                }
                Shadows.shadowOf(row).addChild(item)
            }
        }
        return root
    }

    private fun buildPipeline(devModeEnabled: Boolean): Triple<ShortVideoDetectionPipeline, DiagnosticEventRingBuffer, TestScope> {
        val scope = TestScope(UnconfinedTestDispatcher())
        val usageRepo = object : UsageRepository {
            var count = 0
            override suspend fun recordView(app: ShortVideoApp, eventId: String, timestamp: Long): RecordEventResult {
                count++
                return RecordEventResult.Success(QuotaState.evaluate(app, count, 100, count, UsageLimit()))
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
        val ringBuffer = DiagnosticEventRingBuffer(capacity = 50).apply {
            setDiagnosticsEnabled(devModeEnabled)
        }
        val pipeline = ShortVideoDetectionPipeline(
            compositeDetector = CompositeShortVideoDetector(
                InstagramReelsDetector(PlatformDetectionConfig.Default),
                YouTubeShortsDetector(PlatformDetectionConfig.Default),
                FacebookReelsDetector(PlatformDetectionConfig.Default)
            ),
            incrementUsageUseCase = IncrementUsageUseCase(usageRepo),
            healthManager = DetectorHealthManager(),
            ringBuffer = ringBuffer,
            overlayCoordinator = OverlayCoordinator.createNoOp(scope),
            applicationScope = scope
        )
        return Triple(pipeline, ringBuffer, scope)
    }

    @Test
    fun extractionAndPipelineLatency_across1000Warmed450NodeIterationsRemainsFastAndBounded() {
        val heavyRoot = build450NodeTree()
        val initialEvidence = ShortLivedNodeProcessor.extractStructure(heavyRoot)
        assertNotNull(initialEvidence)
        assertEquals(450, StructuralMatcher.countNodes(initialEvidence))

        // Zero AccessibilityNodeInfo references retained inside extracted evidence or diagnostic event
        val evidenceTypes = NodeStructureEvidence::class.java.declaredFields.map { it.type }
        val eventTypes = DiagnosticDetectorEvent::class.java.declaredFields.map { it.type }
        assertFalse(evidenceTypes.any { AccessibilityNodeInfo::class.java.isAssignableFrom(it) })
        assertFalse(eventTypes.any { AccessibilityNodeInfo::class.java.isAssignableFrom(it) })

        // 1. Benchmark bounded 450-node Robolectric AccessibilityNodeInfo extraction across 15 runs
        // (Kept to 15 iterations because Robolectric's ShadowAccessibilityNodeInfo tracks every getChild() obtain in a global list)
        val extractDurationsNs = LongArray(15)
        repeat(3) {
            ShortLivedNodeProcessor.extractStructure(heavyRoot)
        }
        for (i in 0 until 15) {
            val t0 = System.nanoTime()
            ShortLivedNodeProcessor.extractStructure(heavyRoot)
            extractDurationsNs[i] = System.nanoTime() - t0
        }
        extractDurationsNs.sort()
        val extractP50Ms = extractDurationsNs[7] / 1_000_000.0
        val extractP95Ms = extractDurationsNs[14] / 1_000_000.0
        println("PERF_EXTRACT nodes=450 runs=15 p50=${"%.3f".format(extractP50Ms)}ms p95=${"%.3f".format(extractP95Ms)}ms")

        // 2. Benchmark 450-node StructuralMatcher + Detector + Pipeline across 1,000 warmed runs
        fun benchmarkMode(devMode: Boolean): Triple<Double, Double, Double> {
            val (pipeline, ringBuffer, scope) = buildPipeline(devMode)
            val durationsNs = LongArray(1000)

            // Warmup JIT across 100 iterations
            repeat(100) {
                pipeline.onEvent(ShortVideoApp.INSTAGRAM, AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED, 1_000L + it, initialEvidence)
            }
            ringBuffer.clear()

            for (i in 0 until 1000) {
                val t0 = System.nanoTime()
                pipeline.onEvent(ShortVideoApp.INSTAGRAM, AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED, 10_000L + i, initialEvidence)
                durationsNs[i] = System.nanoTime() - t0
            }
            scope.advanceUntilIdle()
            assertTrue(ringBuffer.eventsFlow.value.size <= 50)
            if (!devMode) {
                assertTrue(ringBuffer.eventsFlow.value.isEmpty())
                assertEquals(0L, ringBuffer.counters.value.detectorEvaluations)
            }

            durationsNs.sort()
            val p50Ms = durationsNs[500] / 1_000_000.0
            val p95Ms = durationsNs[950] / 1_000_000.0
            val p99Ms = durationsNs[990] / 1_000_000.0
            println("PERF_PIPELINE devMode=$devMode p50=${"%.3f".format(p50Ms)}ms p95=${"%.3f".format(p95Ms)}ms p99=${"%.3f".format(p99Ms)}ms")
            return Triple(p50Ms, p95Ms, p99Ms)
        }

        val (p50Off, p95Off, _) = benchmarkMode(devMode = false)
        val (p50On, p95On, _) = benchmarkMode(devMode = true)

        assertTrue("Median 450-node Robolectric extraction exceeded O(N) safety bound: $extractP50Ms", extractP50Ms < 2_500.0)
        assertTrue("Median pipeline with devMode=false exceeded 16ms budget: $p50Off", p50Off < 16.0)
        assertTrue("Median pipeline with devMode=true exceeded 16ms budget: $p50On", p50On < 16.0)
        assertTrue("p95 pipeline upper host guard exceeded: $p95Off / $p95On", p95Off < 100.0 && p95On < 100.0)
    }

    @Test
    fun diagnosticEventRingBuffer_remainsStrictlyBoundedAcross10000ConcurrentWrites() {
        val ringBuffer = DiagnosticEventRingBuffer(capacity = 50).apply {
            setDiagnosticsEnabled(true)
        }
        val threadCount = 4
        val perThread = 2500
        val pool = Executors.newFixedThreadPool(threadCount)
        val latch = CountDownLatch(threadCount)

        val t0 = System.nanoTime()
        for (t in 0 until threadCount) {
            pool.submit {
                try {
                    for (i in 0 until perThread) {
                        ringBuffer.recordAccessibilityEvent(2048, isTargetPackage = true, rootObtained = true)
                        ringBuffer.recordEvaluationMetrics("Confirmed", 1.0f, 1, 1, null)
                        ringBuffer.record(
                            DiagnosticDetectorEvent(
                                app = ShortVideoApp.INSTAGRAM,
                                timestamp = (t * perThread + i).toLong(),
                                eventType = 2048,
                                state = "InShortMode",
                                confidenceScore = 1.0f,
                                outcome = "Confirmed",
                                reasonCode = "REEL_TRANSITION",
                                matchedContainerId = "com.instagram.android:id/clips_viewer",
                                nodesInspected = 450,
                                structuralFieldsPopulated = 120,
                                resourceIdsMatched = 2,
                                classNamesMatched = 1,
                                scrollableNodesFound = 1
                            )
                        )
                    }
                } finally {
                    latch.countDown()
                }
            }
        }
        assertTrue(latch.await(15, TimeUnit.SECONDS))
        pool.shutdown()
        val totalMs = (System.nanoTime() - t0) / 1_000_000.0
        println("PERF_RINGBUFFER 10000_events totalMs=${"%.2f".format(totalMs)}ms size=${ringBuffer.size()}")

        assertEquals(50, ringBuffer.size())
        assertEquals(50, ringBuffer.eventsFlow.value.size)
        assertEquals(10_000L, ringBuffer.counters.value.detectorEvaluations)
    }
}
