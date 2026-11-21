package com.scrollguard.android.overlay

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import androidx.test.core.app.ApplicationProvider
import com.scrollguard.android.accessibility.AccessibilityEventRouter
import com.scrollguard.android.detector.CompositeShortVideoDetector
import com.scrollguard.android.detector.DetectorHealthManager
import com.scrollguard.android.detector.FacebookReelsDetector
import com.scrollguard.android.detector.InstagramReelsDetector
import com.scrollguard.android.detector.ShortVideoDetectionPipeline
import com.scrollguard.android.detector.SyntheticTreeFixtures
import com.scrollguard.android.detector.YouTubeShortsDetector
import com.scrollguard.core.data.diagnostic.DiagnosticEventRingBuffer
import com.scrollguard.core.domain.model.DailyUsageSummary
import com.scrollguard.core.domain.model.DetectionResult
import com.scrollguard.core.domain.model.QuotaState
import com.scrollguard.core.domain.model.RecordEventResult
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.model.StreakRecord
import com.scrollguard.core.domain.model.UsageLimit
import com.scrollguard.core.domain.model.UsageRecord
import com.scrollguard.core.domain.overlay.OverlayPresentationState
import com.scrollguard.core.domain.repository.PreferencesRepository
import com.scrollguard.core.domain.repository.UsageRepository
import com.scrollguard.core.domain.time.TimeProvider
import com.scrollguard.core.domain.usecase.IncrementUsageUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * End-to-end integration test suite verifying the full ScrollGuard pipeline:
 * [AccessibilityEvent] -> [AccessibilityEventRouter] -> [ShortVideoDetectionPipeline]
 * -> [CompositeShortVideoDetector] -> [IncrementUsageUseCase] -> [UsageRepository]
 * -> [OverlayCoordinator] -> [AccessibilityOverlayManager] -> WindowManager Compose host.
 *
 * VALIDATION CRITERIA:
 * 1. View transition updates persistence and streams reactively to the floating counter pill.
 * 2. Replay protection: Duplicate accessibility callbacks for the same observation epoch
 *    do not increment counts twice.
 * 3. Daily limit exhaustion flips presentation from counter pill to [DailyLimitBlockingScreen].
 * 4. Comments sheet / negative exclusion immediately dismisses active overlays.
 * 5. Global limit cap coordinates total usage across Instagram, YouTube, and Facebook.
 * 6. Midnight reset automatically dismisses intervention and restores the pill at zero.
 * 7. External app exit immediately dismisses all active overlays.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OverlayEndToEndIntegrationTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private lateinit var context: Context
    private lateinit var fakeTimeProvider: FakeTimeProvider
    private lateinit var fakePreferencesRepository: FakePreferencesRepository
    private lateinit var usageRepository: InMemoryReactiveUsageRepository
    private lateinit var incrementUsageUseCase: IncrementUsageUseCase
    private lateinit var fakeWindowManager: FakeWindowManager
    private lateinit var overlayManager: AccessibilityOverlayManager
    private lateinit var overlayCoordinator: OverlayCoordinator
    private lateinit var compositeDetector: CompositeShortVideoDetector
    private lateinit var healthManager: DetectorHealthManager
    private lateinit var ringBuffer: DiagnosticEventRingBuffer
    private lateinit var pipeline: ShortVideoDetectionPipeline
    private lateinit var router: AccessibilityEventRouter

    private class FakeWindowManager : WindowManager {
        val addedViews = mutableListOf<Pair<View, ViewGroup.LayoutParams>>()
        val removedViews = mutableListOf<View>()
        var addViewCallCount = 0
        var removeViewCallCount = 0

        @Deprecated("Deprecated in Java")
        override fun getDefaultDisplay() = null

        override fun removeViewImmediate(view: View?) {
            if (view != null) removedViews.add(view)
        }

        override fun addView(view: View?, params: ViewGroup.LayoutParams?) {
            if (view != null && params != null) {
                addViewCallCount++
                addedViews.add(view to params)
            }
        }

        override fun updateViewLayout(view: View?, params: ViewGroup.LayoutParams?) {}

        override fun removeView(view: View?) {
            if (view != null) {
                removeViewCallCount++
                removedViews.add(view)
            }
        }
    }

    private class InMemoryReactiveUsageRepository : UsageRepository {
        val recordedEvents = mutableListOf<UsageRecord>()
        private val _usageFlow = MutableStateFlow(DailyUsageSummary(dateKey = "2026-11-21"))

        fun setDailySummary(summary: DailyUsageSummary) {
            _usageFlow.value = summary
        }

        override suspend fun recordView(app: ShortVideoApp, eventId: String, timestamp: Long): RecordEventResult {
            val isDuplicate = recordedEvents.any { it.eventId == eventId }
            val currentSummary = _usageFlow.value

            if (isDuplicate) {
                val quota = QuotaState(
                    app = app,
                    currentCount = currentSummary.countFor(app),
                    dailyLimit = 20,
                    remainingCount = (20 - currentSummary.countFor(app)).coerceAtLeast(0),
                    totalCount = currentSummary.totalCount,
                    globalLimit = null,
                    isBlocked = false,
                    urgency = QuotaState.Urgency.Normal,
                    blockReason = QuotaState.BlockReason.None
                )
                return RecordEventResult.Duplicate(quota)
            }

            recordedEvents.add(
                UsageRecord(
                    eventId = eventId,
                    app = app,
                    timestamp = timestamp,
                    dateKey = currentSummary.dateKey
                )
            )

            val newInsta = if (app == ShortVideoApp.INSTAGRAM) currentSummary.instagramCount + 1 else currentSummary.instagramCount
            val newYt = if (app == ShortVideoApp.YOUTUBE) currentSummary.youtubeCount + 1 else currentSummary.youtubeCount
            val newFb = if (app == ShortVideoApp.FACEBOOK) currentSummary.facebookCount + 1 else currentSummary.facebookCount
            val newTotal = currentSummary.totalCount + 1

            val updatedSummary = currentSummary.copy(
                instagramCount = newInsta,
                youtubeCount = newYt,
                facebookCount = newFb,
                totalCount = newTotal,
                lastUpdatedTimestamp = timestamp
            )
            _usageFlow.value = updatedSummary

            val quota = QuotaState(
                app = app,
                currentCount = updatedSummary.countFor(app),
                dailyLimit = 20,
                remainingCount = (20 - updatedSummary.countFor(app)).coerceAtLeast(0),
                totalCount = updatedSummary.totalCount,
                globalLimit = null,
                isBlocked = false,
                urgency = QuotaState.Urgency.Normal,
                blockReason = QuotaState.BlockReason.None
            )
            return RecordEventResult.Success(quota)
        }

        override fun observeDailyUsage(dateKey: String): Flow<DailyUsageSummary> = _usageFlow
        override suspend fun getDailyUsage(dateKey: String): DailyUsageSummary = _usageFlow.value
        override fun observeEvents(dateKey: String): Flow<List<UsageRecord>> = MutableStateFlow(recordedEvents)
        override suspend fun rebuildDailyStats(dateKey: String) {}
        override suspend fun purgeEventsOlderThan(cutoffTimestamp: Long): Int = 0
        override suspend fun clearAllHistory() {
            recordedEvents.clear()
            _usageFlow.value = DailyUsageSummary(dateKey = _usageFlow.value.dateKey)
        }
        override fun observeStreak(): Flow<StreakRecord> = MutableStateFlow(StreakRecord())
        override suspend fun getStreak(): StreakRecord = StreakRecord()
        override suspend fun updateStreak(streak: StreakRecord) {}
    }

    private class FakePreferencesRepository : PreferencesRepository {
        val limitsFlow = MutableStateFlow(UsageLimit())

        override fun observeLimits(): Flow<UsageLimit> = limitsFlow
        override suspend fun getLimits(): UsageLimit = limitsFlow.value
        override suspend fun setAppLimit(app: ShortVideoApp, limit: Int) {
            val current = limitsFlow.value
            limitsFlow.value = when (app) {
                ShortVideoApp.INSTAGRAM -> current.copy(instagramLimit = limit)
                ShortVideoApp.YOUTUBE -> current.copy(youtubeLimit = limit)
                ShortVideoApp.FACEBOOK -> current.copy(facebookLimit = limit)
            }
        }
        override suspend fun setGlobalLimit(enabled: Boolean, limit: Int) {
            limitsFlow.value = limitsFlow.value.copy(globalLimitEnabled = enabled, globalLimitCount = limit)
        }
        override suspend fun getLastKnownTimezone(): String = "UTC"
        override suspend fun setLastKnownTimezone(zoneId: String) {}
        override suspend fun getLastReconciledDate(): String = "2026-11-21"
        override suspend fun setLastReconciledDate(dateKey: String) {}
        override suspend fun resetToDefaults() {
            limitsFlow.value = UsageLimit()
        }
    }

    private class FakeTimeProvider : TimeProvider {
        var currentDate: String = "2026-11-21"
        var currentTime: Long = 1000000L

        override fun currentTimeMillis(): Long = currentTime
        override fun currentZoneId(): ZoneId = ZoneOffset.UTC
        override fun currentDateKey(): String = currentDate
        override fun dateKeyFor(epochMillis: Long, zoneId: ZoneId): String = currentDate
        override fun millisUntilNextMidnight(): Long = 3600000L
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()

        fakeTimeProvider = FakeTimeProvider()
        fakePreferencesRepository = FakePreferencesRepository()
        usageRepository = InMemoryReactiveUsageRepository()
        incrementUsageUseCase = IncrementUsageUseCase(usageRepository)

        // Overlay system
        fakeWindowManager = FakeWindowManager()
        overlayManager = AccessibilityOverlayManager(context)
        overlayManager.setWindowManager(fakeWindowManager)

        overlayCoordinator = OverlayCoordinator(
            overlayManager = overlayManager,
            usageRepository = usageRepository,
            preferencesRepository = fakePreferencesRepository,
            timeProvider = fakeTimeProvider,
            applicationScope = testScope
        )

        // Detection pipeline
        compositeDetector = CompositeShortVideoDetector(
            InstagramReelsDetector(),
            YouTubeShortsDetector(),
            FacebookReelsDetector()
        )
        healthManager = DetectorHealthManager()
        ringBuffer = DiagnosticEventRingBuffer(50)

        pipeline = ShortVideoDetectionPipeline(
            compositeDetector = compositeDetector,
            incrementUsageUseCase = incrementUsageUseCase,
            healthManager = healthManager,
            ringBuffer = ringBuffer,
            overlayCoordinator = overlayCoordinator,
            applicationScope = testScope
        )

        pipeline.establishBaseline(ShortVideoApp.INSTAGRAM, null)
        pipeline.establishBaseline(ShortVideoApp.YOUTUBE, null)
        pipeline.establishBaseline(ShortVideoApp.FACEBOOK, null)

        router = AccessibilityEventRouter(pipeline)
    }

    @After
    fun tearDown() {
        overlayCoordinator.stop()
        overlayManager.hideAll()
    }

    @Test
    fun endToEnd_reelTransition_updatesRoomAndDisplaysPill() = runTest(testDispatcher) {
        // Configure limits: Instagram limit = 20
        fakePreferencesRepository.setAppLimit(ShortVideoApp.INSTAGRAM, 20)

        val event = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
            packageName = "com.instagram.android"
            eventTime = 5000L
        }
        val tree = SyntheticTreeFixtures.createInstagramReelsTree(itemId = 1)

        // Dispatch through accessibility router
        val result = router.onAccessibilityEvent(event, tree)

        assertTrue("Expected Confirmed detection, got $result", result is DetectionResult.Confirmed)

        // Verify repository persistence: DailyStat count incremented to 1
        val dailySummary = usageRepository.getDailyUsage(fakeTimeProvider.currentDateKey())
        assertEquals(1, dailySummary.instagramCount)
        assertEquals(1, dailySummary.totalCount)

        // Verify OverlayCoordinator and AccessibilityOverlayManager: Pill is displayed
        assertTrue(overlayManager.isPillVisible)
        assertFalse(overlayManager.isInterventionVisible)
        assertEquals(1, overlayManager.pillState.value?.currentCount)
        assertEquals(20, overlayManager.pillState.value?.dailyLimit)
        assertEquals("Instagram Reels", overlayManager.pillState.value?.appName)
        assertEquals(1, fakeWindowManager.addViewCallCount)

        // Swipe to reel #2
        fakeTimeProvider.currentTime = 10000L
        val event2 = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
            packageName = "com.instagram.android"
            eventTime = 10000L
        }
        val tree2 = SyntheticTreeFixtures.createInstagramReelsTree(itemId = 2)

        val result2 = router.onAccessibilityEvent(event2, tree2)
        assertTrue(result2 is DetectionResult.Confirmed)

        // Verify repository persistence incremented to 2
        val dailySummary2 = usageRepository.getDailyUsage(fakeTimeProvider.currentDateKey())
        assertEquals(2, dailySummary2.instagramCount)

        // Verify reactive pill update without window recreation
        assertEquals(1, fakeWindowManager.addViewCallCount) // Window was reused!
        assertEquals(2, overlayManager.pillState.value?.currentCount)
    }

    @Test
    fun endToEnd_duplicateEvent_isRejectedByIdempotencyAndDoesNotIncrementTwice() = runTest(testDispatcher) {
        fakePreferencesRepository.setAppLimit(ShortVideoApp.INSTAGRAM, 20)

        val event = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
            packageName = "com.instagram.android"
            eventTime = 5000L
        }
        val tree = SyntheticTreeFixtures.createInstagramReelsTree(itemId = 5)

        // First event
        val result1 = router.onAccessibilityEvent(event, tree)
        assertTrue(result1 is DetectionResult.Confirmed)

        // Exact same event replayed (same epoch/tree)
        val eventDuplicate = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
            packageName = "com.instagram.android"
            eventTime = 5200L
        }
        val result2 = router.onAccessibilityEvent(eventDuplicate, tree)

        // Repository should strictly contain 1 event and count = 1
        val summary = usageRepository.getDailyUsage(fakeTimeProvider.currentDateKey())
        assertEquals(1, summary.instagramCount)
        assertEquals(1, overlayManager.pillState.value?.currentCount)
    }

    @Test
    fun endToEnd_quotaExceeded_flipsOverlayFromPillToIntervention() = runTest(testDispatcher) {
        // Set Instagram limit to 2
        fakePreferencesRepository.setAppLimit(ShortVideoApp.INSTAGRAM, 2)

        // 1st Reel
        val event1 = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
            packageName = "com.instagram.android"
            eventTime = 1000L
        }
        router.onAccessibilityEvent(event1, SyntheticTreeFixtures.createInstagramReelsTree(itemId = 1))
        assertTrue(overlayManager.isPillVisible)
        assertFalse(overlayManager.isInterventionVisible)
        assertEquals(1, overlayManager.pillState.value?.currentCount)

        // 2nd Reel (Limit Reached: 2 / 2)
        val event2 = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
            packageName = "com.instagram.android"
            eventTime = 5000L
        }
        router.onAccessibilityEvent(event2, SyntheticTreeFixtures.createInstagramReelsTree(itemId = 2))

        // Presentation must immediately flip to Intervention screen
        assertFalse("Pill must be hidden when limit is reached", overlayManager.isPillVisible)
        assertTrue("Intervention screen must be visible when limit is reached", overlayManager.isInterventionVisible)

        val presentation = overlayManager.presentationState.value
        assertTrue(presentation is OverlayPresentationState.Intervention)
        val intervention = presentation as OverlayPresentationState.Intervention
        assertEquals(ShortVideoApp.INSTAGRAM, intervention.app)
        assertEquals(2, intervention.currentCount)
        assertEquals(2, intervention.dailyLimit)
        assertFalse(intervention.isGlobal)

        val screenState = overlayManager.interventionState.value
        assertNotNull(screenState)
        assertEquals("Daily Instagram Reels Limit Reached", screenState?.headline)
        assertEquals(2, screenState?.consumedCount)
        assertEquals(2, screenState?.dailyLimit)
    }

    @Test
    fun endToEnd_commentsSheetNegativeOverride_dismissesPillImmediately() = runTest(testDispatcher) {
        fakePreferencesRepository.setAppLimit(ShortVideoApp.INSTAGRAM, 20)

        // 1. Enter reel player: pill appears
        val event = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
            packageName = "com.instagram.android"
            eventTime = 1000L
        }
        router.onAccessibilityEvent(event, SyntheticTreeFixtures.createInstagramReelsTree(itemId = 1))
        assertTrue(overlayManager.isPillVisible)

        // 2. User opens comments sheet: negative exclusion triggers Ignored
        val commentsEvent = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
            packageName = "com.instagram.android"
            eventTime = 2000L
        }
        val commentsTree = SyntheticTreeFixtures.createInstagramConflictingTree()
        val result = router.onAccessibilityEvent(commentsEvent, commentsTree)

        assertTrue(result is DetectionResult.Ignored)

        // Pill must be dismissed immediately
        assertFalse(overlayManager.isPillVisible)
        assertFalse(overlayManager.isAttached)
        assertEquals(OverlayPresentationState.Hidden, overlayManager.presentationState.value)
    }

    @Test
    fun endToEnd_globalLimitCap_triggersGlobalInterventionAcrossPlatforms() = runTest(testDispatcher) {
        // High per-app limits, but global cap = 2
        fakePreferencesRepository.setAppLimit(ShortVideoApp.INSTAGRAM, 50)
        fakePreferencesRepository.setAppLimit(ShortVideoApp.YOUTUBE, 50)
        fakePreferencesRepository.setGlobalLimit(enabled = true, limit = 2)

        // 1. View 1 Instagram Reel
        val instaEvent = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
            packageName = "com.instagram.android"
            eventTime = 1000L
        }
        router.onAccessibilityEvent(instaEvent, SyntheticTreeFixtures.createInstagramReelsTree(itemId = 1))
        assertTrue(overlayManager.isPillVisible)
        assertEquals(1, overlayManager.pillState.value?.currentCount)

        // 2. Switch to YouTube and view 1 YouTube Short (Total = 2 -> Global limit hit!)
        val ytEvent = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
            packageName = "com.google.android.youtube"
            eventTime = 5000L
        }
        router.onAccessibilityEvent(ytEvent, SyntheticTreeFixtures.createYouTubeShortsTree(itemId = 1))

        // Global intervention must be triggered
        assertFalse(overlayManager.isPillVisible)
        assertTrue(overlayManager.isInterventionVisible)

        val presentation = overlayManager.presentationState.value as OverlayPresentationState.Intervention
        assertTrue(presentation is OverlayPresentationState.Intervention)
        val intervention = presentation
        assertTrue(intervention.isGlobal)
        assertEquals(2, intervention.currentCount)
        assertEquals(2, intervention.dailyLimit)

        val screenState = overlayManager.interventionState.value
        assertEquals("Daily Short Video Limit Reached", screenState?.headline)
        assertTrue(screenState?.subheadline?.contains("watched 2 short videos across all apps today") == true)
    }

    @Test
    fun endToEnd_midnightReset_clearsInterventionAndRestoresCounterPill() = runTest(testDispatcher) {
        // Set limit to 2
        fakePreferencesRepository.setAppLimit(ShortVideoApp.FACEBOOK, 2)

        // View 1st reel on Day 1 (1 / 2)
        val event1 = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
            packageName = "com.facebook.katana"
            eventTime = 1000L
        }
        router.onAccessibilityEvent(event1, SyntheticTreeFixtures.createFacebookReelsTree(itemId = 1))
        assertTrue(overlayManager.isPillVisible)
        assertEquals(1, overlayManager.pillState.value?.currentCount)

        // View 2nd reel on Day 1 (2 / 2 -> Limit Exhausted)
        val event2 = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
            packageName = "com.facebook.katana"
            eventTime = 5000L
        }
        router.onAccessibilityEvent(event2, SyntheticTreeFixtures.createFacebookReelsTree(itemId = 2))
        assertTrue(overlayManager.isInterventionVisible)
        assertFalse(overlayManager.isPillVisible)

        // Midnight arrives: date rolls over and daily summary resets to 0
        fakeTimeProvider.currentDate = "2026-11-22"
        fakeTimeProvider.currentTime = 86400000L
        usageRepository.setDailySummary(DailyUsageSummary(dateKey = "2026-11-22"))

        // Daily limit immediately unblocked at midnight! Intervention dismissed and Pill restored with count = 0
        assertFalse(overlayManager.isInterventionVisible)
        assertTrue(overlayManager.isPillVisible)
        assertEquals(0, overlayManager.pillState.value?.currentCount)
        assertEquals(2, overlayManager.pillState.value?.dailyLimit)

        // Simulate new reel viewed on new day (itemId = 3)
        val eventNextDay = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
            packageName = "com.facebook.katana"
            eventTime = 86500000L
        }
        router.onAccessibilityEvent(eventNextDay, SyntheticTreeFixtures.createFacebookReelsTree(itemId = 3))

        // Count increments to 1 on Day 2; Pill remains visible with 1 / 2
        assertTrue(overlayManager.isPillVisible)
        assertFalse(overlayManager.isInterventionVisible)
        assertEquals(1, overlayManager.pillState.value?.currentCount)
        assertEquals(2, overlayManager.pillState.value?.dailyLimit)
    }

    @Test
    fun endToEnd_appExited_immediatelyDismissesOverlay() = runTest(testDispatcher) {
        fakePreferencesRepository.setAppLimit(ShortVideoApp.INSTAGRAM, 10)

        val event = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
            packageName = "com.instagram.android"
            eventTime = 1000L
        }
        router.onAccessibilityEvent(event, SyntheticTreeFixtures.createInstagramReelsTree(itemId = 1))
        assertTrue(overlayManager.isPillVisible)

        // User navigates away to home screen / external app
        overlayCoordinator.onAppExited()

        assertFalse(overlayManager.isPillVisible)
        assertFalse(overlayManager.isAttached)
        assertEquals(OverlayPresentationState.Hidden, overlayManager.presentationState.value)
    }
}
