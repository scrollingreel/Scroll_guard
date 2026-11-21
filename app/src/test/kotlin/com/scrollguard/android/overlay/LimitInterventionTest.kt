package com.scrollguard.android.overlay

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.test.core.app.ApplicationProvider
import com.scrollguard.android.MainActivity
import com.scrollguard.core.domain.model.DailyUsageSummary
import com.scrollguard.core.domain.model.DetectionConfidence
import com.scrollguard.core.domain.model.DetectionResult
import com.scrollguard.core.domain.model.RecordEventResult
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.model.StreakRecord
import com.scrollguard.core.domain.model.UsageLimit
import com.scrollguard.core.domain.model.UsageRecord
import com.scrollguard.core.domain.overlay.OverlayPresentationState
import com.scrollguard.core.domain.repository.PreferencesRepository
import com.scrollguard.core.domain.repository.UsageRepository
import com.scrollguard.core.domain.time.TimeProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LimitInterventionTest {

    private lateinit var context: Context
    private lateinit var overlayManager: AccessibilityOverlayManager
    private lateinit var fakeWindowManager: FakeWindowManager
    private lateinit var fakeUsageRepository: FakeUsageRepository
    private lateinit var fakePreferencesRepository: FakePreferencesRepository
    private lateinit var fakeTimeProvider: FakeTimeProvider
    private var coordinator: OverlayCoordinator? = null
    private var coordinatorJob: Job? = null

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

    private class FakeUsageRepository : UsageRepository {
        val usageFlow = MutableStateFlow(DailyUsageSummary(dateKey = "2026-11-21"))

        override suspend fun recordView(app: ShortVideoApp, eventId: String, timestamp: Long): RecordEventResult {
            return RecordEventResult.Duplicate(
                com.scrollguard.core.domain.model.QuotaState(
                    app, 0, 0, 0, 0, null, false,
                    com.scrollguard.core.domain.model.QuotaState.Urgency.Normal,
                    com.scrollguard.core.domain.model.QuotaState.BlockReason.None
                )
            )
        }

        override fun observeDailyUsage(dateKey: String): Flow<DailyUsageSummary> = usageFlow
        override suspend fun getDailyUsage(dateKey: String): DailyUsageSummary = usageFlow.value
        override fun observeEvents(dateKey: String): Flow<List<UsageRecord>> = MutableStateFlow(emptyList())
        override suspend fun rebuildDailyStats(dateKey: String) {}
        override suspend fun purgeEventsOlderThan(cutoffTimestamp: Long): Int = 0
        override suspend fun clearAllHistory() {}
        override fun observeStreak(): Flow<StreakRecord> = MutableStateFlow(StreakRecord(0, 0, ""))
        override suspend fun getStreak(): StreakRecord = StreakRecord(0, 0, "")
        override suspend fun updateStreak(streak: StreakRecord) {}
    }

    private class FakePreferencesRepository : PreferencesRepository {
        val limitsFlow = MutableStateFlow(UsageLimit())

        override fun observeLimits(): Flow<UsageLimit> = limitsFlow
        override suspend fun getLimits(): UsageLimit = limitsFlow.value
        override suspend fun setAppLimit(app: ShortVideoApp, limit: Int) {}
        override suspend fun setGlobalLimit(enabled: Boolean, limit: Int) {}
        override suspend fun getLastKnownTimezone(): String = "UTC"
        override suspend fun setLastKnownTimezone(zoneId: String) {}
        override suspend fun getLastReconciledDate(): String = "2026-11-21"
        override suspend fun setLastReconciledDate(dateKey: String) {}
        override suspend fun resetToDefaults() {}
    }

    private class FakeTimeProvider : TimeProvider {
        var currentDate: String = "2026-11-21"

        override fun currentTimeMillis(): Long = 1000000L
        override fun currentZoneId(): ZoneId = ZoneOffset.UTC
        override fun currentDateKey(): String = currentDate
        override fun dateKeyFor(epochMillis: Long, zoneId: ZoneId): String = currentDate
        override fun millisUntilNextMidnight(): Long = 3600000L
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        overlayManager = AccessibilityOverlayManager(context)
        fakeWindowManager = FakeWindowManager()
        overlayManager.setWindowManager(fakeWindowManager)

        fakeUsageRepository = FakeUsageRepository()
        fakePreferencesRepository = FakePreferencesRepository()
        fakeTimeProvider = FakeTimeProvider()
    }

    @After
    fun tearDown() {
        coordinator?.stop()
        coordinatorJob?.cancel()
        coordinator = null
        coordinatorJob = null
    }

    private fun createCoordinator(scope: CoroutineScope): OverlayCoordinator {
        val c = OverlayCoordinator(
            overlayManager = overlayManager,
            usageRepository = fakeUsageRepository,
            preferencesRepository = fakePreferencesRepository,
            timeProvider = fakeTimeProvider,
            applicationScope = scope
        )
        coordinator = c
        return c
    }

    @Test
    fun createInterventionLayoutParams_declaresPolicyCompliantFlags() {
        val params = AccessibilityOverlayManager.createInterventionLayoutParams(context)

        assertEquals(WindowManager.LayoutParams.MATCH_PARENT, params.width)
        assertEquals(WindowManager.LayoutParams.MATCH_PARENT, params.height)
        assertEquals(WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, params.type)
        assertEquals(PixelFormat.TRANSLUCENT, params.format)
        assertEquals(Gravity.CENTER, params.gravity)

        // Policy-critical verification:
        // FLAG_NOT_FOCUSABLE ensures Android OS navigation (Back gesture, Home, Recents) passes unobstructed
        val hasNotFocusable = (params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE) != 0
        assertTrue("Intervention must declare FLAG_NOT_FOCUSABLE so system navigation is unobstructed", hasNotFocusable)

        // FLAG_NOT_TOUCHABLE must NOT be set so that Compose buttons ('Back to Feed', 'Open Dashboard') are clickable
        val hasNotTouchable = (params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE) != 0
        assertFalse("Intervention must NOT declare FLAG_NOT_TOUCHABLE so interactive buttons work", hasNotTouchable)

        val hasLayoutInScreen = (params.flags and WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN) != 0
        assertTrue(hasLayoutInScreen)
    }

    @Test
    fun perAppLimitReached_triggersInterventionDisplayAndHidesPill() = runTest {
        val job = Job()
        coordinatorJob = job
        val coord = createCoordinator(CoroutineScope(UnconfinedTestDispatcher(testScheduler) + job))

        // Set Instagram limit to 20
        fakePreferencesRepository.limitsFlow.value = UsageLimit(instagramLimit = 20)
        // Set usage to 20 (limit reached)
        fakeUsageRepository.usageFlow.value = DailyUsageSummary(
            dateKey = "2026-11-21",
            instagramCount = 20,
            totalCount = 20
        )

        // User enters Instagram Reels
        coord.onDetectionResult(
            DetectionResult.Confirmed(
                app = ShortVideoApp.INSTAGRAM,
                eventId = "evt_1",
                confidence = DetectionConfidence.MAX,
                timestamp = 1000L
            )
        )

        // Intervention should be visible, Pill should not be visible
        assertTrue(overlayManager.isInterventionVisible)
        assertFalse(overlayManager.isPillVisible)
        assertTrue(overlayManager.isAttached)

        // Verify presentation state
        val presentation = overlayManager.presentationState.value
        assertTrue(presentation is OverlayPresentationState.Intervention)
        val intervention = presentation as OverlayPresentationState.Intervention
        assertEquals(ShortVideoApp.INSTAGRAM, intervention.app)
        assertEquals(20, intervention.currentCount)
        assertEquals(20, intervention.dailyLimit)
        assertFalse(intervention.isGlobal)

        // Verify BlockingScreenState UI model
        val screenState = overlayManager.interventionState.value
        assertNotNull(screenState)
        assertEquals("Instagram Reels", screenState?.appName)
        assertEquals(20, screenState?.dailyLimit)
        assertEquals(20, screenState?.consumedCount)
        assertFalse(screenState!!.isGlobalLimit)
        assertEquals("Daily Instagram Reels Limit Reached", screenState.headline)
        assertEquals(
            "You've watched 20 Instagram Reels videos today. Your daily limit is complete.",
            screenState.subheadline
        )
    }

    @Test
    fun globalLimitReached_triggersGlobalInterventionDisplay() = runTest {
        val job = Job()
        coordinatorJob = job
        val coord = createCoordinator(CoroutineScope(UnconfinedTestDispatcher(testScheduler) + job))

        // Set per-app limits high (100) but global limit enabled at 30
        fakePreferencesRepository.limitsFlow.value = UsageLimit(
            instagramLimit = 100,
            youtubeLimit = 100,
            facebookLimit = 100,
            globalLimitEnabled = true,
            globalLimitCount = 30
        )
        // Total count reached 30 across apps (e.g. 15 Insta, 15 YouTube)
        fakeUsageRepository.usageFlow.value = DailyUsageSummary(
            dateKey = "2026-11-21",
            instagramCount = 15,
            youtubeCount = 15,
            totalCount = 30
        )

        // User views Instagram Reels
        coord.onDetectionResult(
            DetectionResult.Confirmed(
                app = ShortVideoApp.INSTAGRAM,
                eventId = "evt_global",
                confidence = DetectionConfidence.MAX,
                timestamp = 2000L
            )
        )

        assertTrue(overlayManager.isInterventionVisible)
        assertFalse(overlayManager.isPillVisible)

        val presentation = overlayManager.presentationState.value as OverlayPresentationState.Intervention
        assertTrue(presentation.isGlobal)
        assertEquals(30, presentation.currentCount)
        assertEquals(30, presentation.dailyLimit)

        val screenState = overlayManager.interventionState.value
        assertNotNull(screenState)
        assertTrue(screenState!!.isGlobalLimit)
        assertEquals("Daily Short Video Limit Reached", screenState.headline)
        assertEquals(
            "You've watched 30 short videos across all apps today. Take a mindful pause.",
            screenState.subheadline
        )
    }

    @Test
    fun belowLimit_showsPillAndHidesIntervention() = runTest {
        val job = Job()
        coordinatorJob = job
        val coord = createCoordinator(CoroutineScope(UnconfinedTestDispatcher(testScheduler) + job))

        fakePreferencesRepository.limitsFlow.value = UsageLimit(youtubeLimit = 50)
        fakeUsageRepository.usageFlow.value = DailyUsageSummary(
            dateKey = "2026-11-21",
            youtubeCount = 10,
            totalCount = 10
        )

        coord.onDetectionResult(
            DetectionResult.Confirmed(
                app = ShortVideoApp.YOUTUBE,
                eventId = "evt_yt",
                confidence = DetectionConfidence.MAX,
                timestamp = 1000L
            )
        )

        assertTrue(overlayManager.isPillVisible)
        assertFalse(overlayManager.isInterventionVisible)
        assertTrue(overlayManager.presentationState.value is OverlayPresentationState.Pill)
    }

    @Test
    fun midnightReset_clearsBlockedStateAndRestoresPill() = runTest {
        val job = Job()
        coordinatorJob = job
        val coord = createCoordinator(CoroutineScope(UnconfinedTestDispatcher(testScheduler) + job))

        // Start blocked
        fakePreferencesRepository.limitsFlow.value = UsageLimit(facebookLimit = 10)
        fakeUsageRepository.usageFlow.value = DailyUsageSummary(
            dateKey = "2026-11-21",
            facebookCount = 10,
            totalCount = 10
        )

        coord.onDetectionResult(
            DetectionResult.Confirmed(
                app = ShortVideoApp.FACEBOOK,
                eventId = "evt_fb",
                confidence = DetectionConfidence.MAX,
                timestamp = 1000L
            )
        )
        assertTrue(overlayManager.isInterventionVisible)

        // Midnight reset occurs: new dateKey and counts reset to 0
        fakeTimeProvider.currentDate = "2026-11-22"
        fakeUsageRepository.usageFlow.value = DailyUsageSummary(
            dateKey = "2026-11-22",
            facebookCount = 0,
            totalCount = 0
        )

        // Intervention should now be hidden, and Pill restored with count = 0
        assertFalse(overlayManager.isInterventionVisible)
        assertTrue(overlayManager.isPillVisible)
        val pill = overlayManager.presentationState.value as OverlayPresentationState.Pill
        assertEquals(0, pill.currentCount)
        assertEquals(10, pill.dailyLimit)
        assertFalse(pill.isBlocked)
    }

    @Test
    fun backToFeedDismissAction_dismissesInterventionOverlay() {
        overlayManager.showIntervention(
            app = ShortVideoApp.INSTAGRAM,
            currentCount = 25,
            dailyLimit = 20,
            isGlobal = false
        )
        assertTrue(overlayManager.isInterventionVisible)
        assertEquals(1, fakeWindowManager.addViewCallCount)

        // User taps "Back to Feed"
        overlayManager.hideIntervention()

        assertFalse(overlayManager.isInterventionVisible)
        assertEquals(1, fakeWindowManager.removeViewCallCount)
        assertEquals(OverlayPresentationState.Hidden, overlayManager.presentationState.value)
        assertNull(overlayManager.interventionState.value)
    }

    @Test
    fun openDashboardAction_launchesMainActivityAndDismissesIntervention() {
        overlayManager.showIntervention(
            app = ShortVideoApp.YOUTUBE,
            currentCount = 30,
            dailyLimit = 30,
            isGlobal = false
        )
        assertTrue(overlayManager.isInterventionVisible)

        // Invoke openDashboard
        overlayManager.openDashboard(context)

        // Verify dashboard activity was started
        val shadowApp = Shadows.shadowOf(ApplicationProvider.getApplicationContext<Application>())
        val startedIntent = shadowApp.nextStartedActivity
        assertNotNull(startedIntent)
        assertEquals(MainActivity::class.java.name, startedIntent.component?.className)
        val hasNewTask = (startedIntent.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0
        assertTrue("Dashboard intent must declare FLAG_ACTIVITY_NEW_TASK", hasNewTask)

        // Verify intervention overlay was dismissed
        assertFalse(overlayManager.isInterventionVisible)
    }

    @Test
    fun appExited_dismissesInterventionOverlay() = runTest {
        val job = Job()
        coordinatorJob = job
        val coord = createCoordinator(CoroutineScope(UnconfinedTestDispatcher(testScheduler) + job))

        fakePreferencesRepository.limitsFlow.value = UsageLimit(instagramLimit = 15)
        fakeUsageRepository.usageFlow.value = DailyUsageSummary(
            dateKey = "2026-11-21",
            instagramCount = 15,
            totalCount = 15
        )

        coord.onDetectionResult(
            DetectionResult.Confirmed(
                app = ShortVideoApp.INSTAGRAM,
                eventId = "evt_exit",
                confidence = DetectionConfidence.MAX,
                timestamp = 1000L
            )
        )
        assertTrue(overlayManager.isInterventionVisible)

        // User exits application
        coord.onAppExited()

        assertNull(coord.activeApp)
        assertFalse(overlayManager.isInterventionVisible)
        assertFalse(overlayManager.isPillVisible)
        assertEquals(OverlayPresentationState.Hidden, overlayManager.presentationState.value)
    }

    @Test
    fun reclaimedTimeCalculation_formatsAccuratelyForVariousAvoidanceLevels() {
        // 18 avoided videos: 18 * 35 = 630s -> 10m 30s
        overlayManager.showIntervention(
            app = ShortVideoApp.INSTAGRAM,
            currentCount = 100,
            dailyLimit = 100,
            isGlobal = false,
            avoidedCount = 18
        )
        assertEquals("10m 30s", overlayManager.interventionState.value?.reclaimedTimeFormatted)
        assertEquals(18, overlayManager.interventionState.value?.avoidedCountToday)

        // 6 avoided videos: 6 * 35 = 210s -> 3m 30s
        overlayManager.showIntervention(
            app = ShortVideoApp.FACEBOOK,
            currentCount = 50,
            dailyLimit = 50,
            isGlobal = false,
            avoidedCount = 6
        )
        assertEquals("3m 30s", overlayManager.interventionState.value?.reclaimedTimeFormatted)

        // 0 avoided videos -> 0m
        overlayManager.showIntervention(
            app = ShortVideoApp.YOUTUBE,
            currentCount = 75,
            dailyLimit = 75,
            isGlobal = false,
            avoidedCount = 0
        )
        assertEquals("0m", overlayManager.interventionState.value?.reclaimedTimeFormatted)

        // 200 avoided videos: 200 * 35 = 7000s -> 1h 56m
        overlayManager.showIntervention(
            app = ShortVideoApp.INSTAGRAM,
            currentCount = 200,
            dailyLimit = 100,
            isGlobal = false,
            avoidedCount = 200
        )
        assertEquals("1h 56m", overlayManager.interventionState.value?.reclaimedTimeFormatted)
    }
}
