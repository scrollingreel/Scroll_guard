package com.scrollguard.android.detector

import android.view.accessibility.AccessibilityEvent
import com.scrollguard.android.accessibility.AccessibilityEventRouter
import com.scrollguard.core.data.diagnostic.DiagnosticEventRingBuffer
import com.scrollguard.core.domain.model.DailyUsageSummary
import com.scrollguard.core.domain.model.DetectionResult
import com.scrollguard.core.domain.model.DetectorHealth
import com.scrollguard.core.domain.model.QuotaState
import com.scrollguard.core.domain.model.RecordEventResult
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.model.StreakRecord
import com.scrollguard.core.domain.model.UsageRecord
import com.scrollguard.core.domain.repository.UsageRepository
import com.scrollguard.core.domain.usecase.IncrementUsageUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DetectorServiceIntegrationTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private lateinit var fakeUsageRepository: FakeUsageRepository
    private lateinit var incrementUsageUseCase: IncrementUsageUseCase
    private lateinit var healthManager: DetectorHealthManager
    private lateinit var ringBuffer: DiagnosticEventRingBuffer
    private lateinit var compositeDetector: CompositeShortVideoDetector
    private lateinit var pipeline: ShortVideoDetectionPipeline
    private lateinit var router: AccessibilityEventRouter

    @Before
    fun setUp() {
        fakeUsageRepository = FakeUsageRepository()
        incrementUsageUseCase = IncrementUsageUseCase(fakeUsageRepository)
        healthManager = DetectorHealthManager()
        ringBuffer = DiagnosticEventRingBuffer(50).apply {
            setDiagnosticsEnabled(true)
        }
        compositeDetector = CompositeShortVideoDetector(
            InstagramReelsDetector(),
            YouTubeShortsDetector(),
            FacebookReelsDetector()
        )
        pipeline = ShortVideoDetectionPipeline(
            compositeDetector = compositeDetector,
            incrementUsageUseCase = incrementUsageUseCase,
            healthManager = healthManager,
            ringBuffer = ringBuffer,
            applicationScope = testScope
        )
        // Establish initial idle baseline for tests
        pipeline.establishBaseline(ShortVideoApp.INSTAGRAM, null)
        pipeline.establishBaseline(ShortVideoApp.YOUTUBE, null)
        pipeline.establishBaseline(ShortVideoApp.FACEBOOK, null)

        router = AccessibilityEventRouter(pipeline)
    }

    @Test
    fun routesConfirmedEventThroughPipelineToUsageRepositoryAndRingBuffer() {
        val event = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
            packageName = "com.instagram.android"
            eventTime = 5000L
        }
        val tree = SyntheticTreeFixtures.createInstagramReelsTree(itemId = 3)

        val result = router.onAccessibilityEvent(event, tree)

        assertNotNull(result)
        assertTrue("Expected Confirmed, got $result", result is DetectionResult.Confirmed)
        val confirmed = result as DetectionResult.Confirmed
        assertEquals(ShortVideoApp.INSTAGRAM, confirmed.app)

        // Verify invocation reached usage repository
        assertEquals(1, fakeUsageRepository.recordedViews.size)
        val recorded = fakeUsageRepository.recordedViews.first()
        assertEquals(ShortVideoApp.INSTAGRAM, recorded.first)
        assertEquals(confirmed.eventId, recorded.second)

        // Verify diagnostic event stored in ring buffer with zero PII
        val events = ringBuffer.getEvents()
        assertEquals(1, events.size)
        val diag = events.first()
        assertEquals(ShortVideoApp.INSTAGRAM, diag.app)
        assertEquals("Confirmed", diag.outcome)
        assertEquals("com.instagram.android:id/clips_viewer", diag.matchedContainerId)
    }

    @Test
    fun repeatedCallbacksWithinSameEpochReuseEventIdAndAreDeduplicatedByRepository() {
        val event1 = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
            packageName = "com.instagram.android"
            eventTime = 5000L
        }
        val event2 = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
            packageName = "com.instagram.android"
            eventTime = 5100L
        }
        val tree = SyntheticTreeFixtures.createInstagramReelsTree(itemId = 3)

        val result1 = router.onAccessibilityEvent(event1, tree) as DetectionResult.Confirmed
        val result2 = router.onAccessibilityEvent(event2, tree) as DetectionResult.Confirmed

        // Must reuse identical eventId for replay protection
        assertEquals(result1.eventId, result2.eventId)

        // Repository must have processed duplicate without inserting a second distinct record
        assertEquals(1, fakeUsageRepository.recordedViews.size)
    }

    @Test
    fun negativeExclusionDoesNotTriggerUsageIncrement() {
        val event = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
            packageName = "com.instagram.android"
            eventTime = 5000L
        }
        val commentsTree = SyntheticTreeFixtures.createInstagramConflictingTree()

        val result = router.onAccessibilityEvent(event, commentsTree)

        assertNotNull(result)
        assertTrue("Expected Ignored, got $result", result is DetectionResult.Ignored)

        // Usage repository must NOT be called
        assertEquals(0, fakeUsageRepository.recordedViews.size)

        // Diagnostic buffer captures Ignored event
        val events = ringBuffer.getEvents()
        assertEquals(1, events.size)
        assertEquals("Ignored", events.first().outcome)
    }

    @Test
    fun pipelineUpdatesPlatformHealthObserver() {
        val tree = SyntheticTreeFixtures.createYouTubeShortsTree(itemId = 3)

        // Feed 15 events to exceed minimum sample size and hysteresis
        repeat(15) { i ->
            val e = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
                packageName = "com.google.android.youtube"
                eventTime = 5000L + i * 100
            }
            router.onAccessibilityEvent(e, tree)
        }

        val ytHealth = healthManager.getObserver(ShortVideoApp.YOUTUBE).health.value
        assertEquals(DetectorHealth.Healthy, ytHealth)
    }

    private class FakeUsageRepository : UsageRepository {
        val recordedViews = mutableListOf<Triple<ShortVideoApp, String, Long>>()

        override suspend fun recordView(app: ShortVideoApp, eventId: String, timestamp: Long): RecordEventResult {
            val quota = QuotaState(
                app = app,
                currentCount = recordedViews.size,
                dailyLimit = 10,
                remainingCount = (10 - recordedViews.size).coerceAtLeast(0),
                totalCount = recordedViews.size,
                globalLimit = null,
                isBlocked = false,
                urgency = QuotaState.Urgency.Normal,
                blockReason = QuotaState.BlockReason.None
            )
            if (recordedViews.any { it.second == eventId }) {
                return RecordEventResult.Duplicate(quota)
            }
            recordedViews.add(Triple(app, eventId, timestamp))
            return RecordEventResult.Success(quota)
        }

        override fun observeDailyUsage(dateKey: String): Flow<DailyUsageSummary> = emptyFlow()
        override suspend fun getDailyUsage(dateKey: String): DailyUsageSummary = DailyUsageSummary(dateKey = dateKey)
        override fun observeEvents(dateKey: String): Flow<List<UsageRecord>> = emptyFlow()
        override suspend fun rebuildDailyStats(dateKey: String) {}
        override suspend fun purgeEventsOlderThan(cutoffTimestamp: Long): Int = 0
        override suspend fun clearAllHistory() {}
        override fun observeStreak(): Flow<StreakRecord> = emptyFlow()
        override suspend fun getStreak(): StreakRecord = StreakRecord()
        override suspend fun updateStreak(streak: StreakRecord) {}
    }
}
