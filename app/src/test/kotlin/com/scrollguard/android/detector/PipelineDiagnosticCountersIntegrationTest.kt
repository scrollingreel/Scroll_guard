package com.scrollguard.android.detector

import android.view.accessibility.AccessibilityEvent
import com.scrollguard.android.overlay.OverlayCoordinator
import com.scrollguard.core.data.diagnostic.DiagnosticEventRingBuffer
import com.scrollguard.core.domain.model.DailyUsageSummary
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PipelineDiagnosticCountersIntegrationTest {

    private class RecordingUsageRepository : UsageRepository {
        val recordedEventIds = mutableListOf<String>()

        override suspend fun recordView(app: ShortVideoApp, eventId: String, timestamp: Long): RecordEventResult {
            val isDup = recordedEventIds.contains(eventId)
            if (!isDup) recordedEventIds.add(eventId)
            val quota = QuotaState.evaluate(
                app = app,
                appCount = recordedEventIds.size,
                appLimit = 20,
                totalCount = recordedEventIds.size,
                limits = UsageLimit()
            )
            return if (isDup) {
                RecordEventResult.Duplicate(quotaState = quota)
            } else {
                RecordEventResult.Success(quotaState = quota)
            }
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

    private fun reelTree(itemId: String): NodeStructureEvidence = NodeStructureEvidence(
        className = "android.widget.FrameLayout",
        viewIdResourceName = "com.instagram.android:id/root",
        childCount = 1,
        depth = 0,
        children = listOf(
            NodeStructureEvidence(
                className = "androidx.viewpager2.widget.ViewPager2",
                viewIdResourceName = "com.instagram.android:id/clips_viewer",
                childCount = 1,
                isScrollable = true,
                depth = 1,
                children = listOf(
                    NodeStructureEvidence(
                        className = "android.view.ViewGroup",
                        viewIdResourceName = itemId,
                        childCount = 0,
                        depth = 2
                    )
                )
            )
        )
    )

    @Test
    fun pipeline_updatesCountersHistogramAndRingBufferCapWhenDevModeEnabled() {
        val testScope = TestScope(UnconfinedTestDispatcher())
        val usageRepo = RecordingUsageRepository()
        val ringBuffer = DiagnosticEventRingBuffer(capacity = 50).apply {
            setDiagnosticsEnabled(true)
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
            overlayCoordinator = OverlayCoordinator.createNoOp(testScope),
            applicationScope = testScope
        )

        // 1. Cold start -> Evaluating (0 DB writes)
        pipeline.onEvent(ShortVideoApp.INSTAGRAM, AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED, 1000L, reelTree("item_0"))
        // 2. First swipe -> Confirmed (1 DB write)
        pipeline.onEvent(ShortVideoApp.INSTAGRAM, AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED, 1500L, reelTree("item_1"))
        // 3. Static replay -> Confirmed with same eventId (still 1 DB write)
        pipeline.onEvent(ShortVideoApp.INSTAGRAM, AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED, 1700L, reelTree("item_1"))
        // 4. Partial ambiguous tree (0.50f container only, < 0.75f) -> Unknown
        val partialAmbiguous = NodeStructureEvidence(
            className = "android.widget.FrameLayout",
            viewIdResourceName = "com.instagram.android:id/clips_viewer",
            childCount = 0,
            isScrollable = false,
            depth = 0
        )
        pipeline.onEvent(ShortVideoApp.INSTAGRAM, AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED, 2000L, partialAmbiguous)
        // 5. Feed / unrelated screen -> Ignored (0% confidence)
        val unrelatedTree = NodeStructureEvidence(
            className = "android.widget.FrameLayout",
            viewIdResourceName = "com.instagram.android:id/feed_recycler_view",
            childCount = 0,
            depth = 0
        )
        pipeline.onEvent(ShortVideoApp.INSTAGRAM, AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED, 2500L, unrelatedTree)
        // 6. Null while Idle -> Ignored (0% confidence)
        pipeline.onEvent(ShortVideoApp.INSTAGRAM, AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED, 3000L, null)

        testScope.advanceUntilIdle()

        assertEquals(1, usageRepo.recordedEventIds.size)
        val counters = ringBuffer.counters.value
        assertEquals(6L, counters.detectorEvaluations)
        assertEquals(2L, counters.confirmedCount)
        assertEquals(1L, counters.evaluatingCount)
        assertEquals(1L, counters.unknownCount)
        assertEquals(2L, counters.ignoredCount)
        assertTrue(counters.resourceIdsMatched > 0L)
        assertEquals(2L, counters.zeroConfidenceReasons.values.sum())
        assertTrue(counters.zeroConfidenceReasons.containsKey("Instagram feed active"))
        assertTrue(counters.zeroConfidenceReasons.containsKey("Empty hierarchy evidence"))

        // Confirmed x2, Unknown x1, Ignored x2 -> 5 recorded ringBuffer events (Evaluating updates counters only)
        val events = ringBuffer.eventsFlow.value
        assertEquals(5, events.size)
        assertTrue(events.first().nodesInspected > 0)
        assertEquals("REEL_ACTIVE_EPOCH", events.first { it.reasonCode == "REEL_ACTIVE_EPOCH" }.reasonCode)

        // Burst 60 distinct transitions -> ring buffer must stay capped at <= 50
        for (i in 10..70) {
            val childCountTree = NodeStructureEvidence(
                className = "androidx.viewpager2.widget.ViewPager2",
                viewIdResourceName = "com.instagram.android:id/clips_viewer",
                childCount = i,
                isScrollable = true,
                depth = 0,
                children = (1..minOf(i, 12)).map {
                    NodeStructureEvidence("android.view.View", "id_$i", 0, depth = 1)
                }
            )
            pipeline.onEvent(ShortVideoApp.INSTAGRAM, 4096, 4000L + i * 100L, childCountTree)
        }
        assertEquals(50, ringBuffer.eventsFlow.value.size)
    }

    @Test
    fun pipeline_skipsRingBufferAndCountersWhenDevModeDisabledWhileStillRecordingUsage() {
        val testScope = TestScope(UnconfinedTestDispatcher())
        val usageRepo = RecordingUsageRepository()
        val ringBuffer = DiagnosticEventRingBuffer(capacity = 50).apply {
            setDiagnosticsEnabled(false)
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
            overlayCoordinator = OverlayCoordinator.createNoOp(testScope),
            applicationScope = testScope
        )

        pipeline.onEvent(ShortVideoApp.INSTAGRAM, 32, 1000L, reelTree("item_a"))
        val swipeB = NodeStructureEvidence(
            className = "androidx.viewpager2.widget.ViewPager2",
            viewIdResourceName = "com.instagram.android:id/clips_viewer",
            childCount = 2,
            isScrollable = true,
            depth = 0,
            children = listOf(
                NodeStructureEvidence("android.view.View", "b1", 0, depth = 1),
                NodeStructureEvidence("android.view.View", "b2", 0, depth = 1)
            )
        )
        pipeline.onEvent(ShortVideoApp.INSTAGRAM, 4096, 2000L, swipeB)
        testScope.advanceUntilIdle()

        assertEquals(1, usageRepo.recordedEventIds.size)
        assertTrue(ringBuffer.eventsFlow.value.isEmpty())
        assertEquals(0L, ringBuffer.counters.value.detectorEvaluations)
    }
}
