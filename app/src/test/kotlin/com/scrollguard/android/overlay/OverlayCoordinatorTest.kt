package com.scrollguard.android.overlay

import com.scrollguard.core.domain.model.DailyUsageSummary
import com.scrollguard.core.domain.model.DetectionConfidence
import com.scrollguard.core.domain.model.DetectionResult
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class OverlayCoordinatorTest {

    private lateinit var fakeOverlayManager: FakeOverlayManager
    private lateinit var fakeUsageRepository: FakeUsageRepository
    private lateinit var fakePreferencesRepository: FakePreferencesRepository
    private lateinit var fakeTimeProvider: FakeTimeProvider
    private var coordinator: OverlayCoordinator? = null
    private var coordinatorJob: Job? = null

    private class FakeOverlayManager : OverlayManager {
        private val _presentationState = MutableStateFlow<OverlayPresentationState>(OverlayPresentationState.Hidden)
        override val presentationState = _presentationState.asStateFlow()

        var lastShownApp: ShortVideoApp? = null
        var lastShownCount: Int? = null
        var lastShownLimit: Int? = null
        var lastShownBlocked: Boolean? = null
        var showPillCallCount = 0
        var hidePillCallCount = 0
        var hideAllCallCount = 0

        override fun showPill(app: ShortVideoApp, currentCount: Int, dailyLimit: Int, isBlocked: Boolean) {
            showPillCallCount++
            lastShownApp = app
            lastShownCount = currentCount
            lastShownLimit = dailyLimit
            lastShownBlocked = isBlocked
            _presentationState.value = OverlayPresentationState.Pill(app, currentCount, dailyLimit, isBlocked)
        }

        override fun showIntervention(app: ShortVideoApp, currentCount: Int, dailyLimit: Int, isGlobal: Boolean) {
            _presentationState.value = OverlayPresentationState.Intervention(app, currentCount, dailyLimit, isGlobal)
        }

        override fun hidePill() {
            hidePillCallCount++
            _presentationState.value = OverlayPresentationState.Hidden
        }

        override fun hideIntervention() {
            _presentationState.value = OverlayPresentationState.Hidden
        }

        override fun hideAll() {
            hideAllCallCount++
            _presentationState.value = OverlayPresentationState.Hidden
        }
    }

    private class FakeUsageRepository : UsageRepository {
        val usageFlow = MutableStateFlow(DailyUsageSummary(dateKey = "2026-11-21", instagramCount = 5, youtubeCount = 12))

        override suspend fun recordView(app: ShortVideoApp, eventId: String, timestamp: Long): RecordEventResult {
            return RecordEventResult.Duplicate(com.scrollguard.core.domain.model.QuotaState(app, 0, 0, 0, 0, null, false, com.scrollguard.core.domain.model.QuotaState.Urgency.Normal, com.scrollguard.core.domain.model.QuotaState.BlockReason.None))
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
        val limitsFlow = MutableStateFlow(
            UsageLimit(
                instagramLimit = 25,
                youtubeLimit = 50,
                facebookLimit = 15,
                globalLimitEnabled = false,
                globalLimitCount = 100
            )
        )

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
        override fun currentTimeMillis(): Long = 1700000000000L
        override fun currentDateKey(): String = "2026-11-21"
        override fun currentZoneId(): ZoneId = ZoneOffset.UTC
        override fun dateKeyFor(epochMillis: Long, zoneId: ZoneId): String = "2026-11-21"
        override fun millisUntilNextMidnight(): Long = 3600000L
    }

    @Before
    fun setUp() {
        fakeOverlayManager = FakeOverlayManager()
        fakeUsageRepository = FakeUsageRepository()
        fakePreferencesRepository = FakePreferencesRepository()
        fakeTimeProvider = FakeTimeProvider()
    }

    @After
    fun tearDown() {
        coordinator?.stop()
        coordinatorJob?.cancel()
    }

    private fun createCoordinator(scope: CoroutineScope): OverlayCoordinator {
        val instance = OverlayCoordinator(
            overlayManager = fakeOverlayManager,
            usageRepository = fakeUsageRepository,
            preferencesRepository = fakePreferencesRepository,
            timeProvider = fakeTimeProvider,
            applicationScope = scope
        )
        coordinator = instance
        return instance
    }

    @Test
    fun confirmedDetection_showsPillWithRoomUsageData() = runTest {
        val job = Job()
        coordinatorJob = job
        val coordinator = createCoordinator(CoroutineScope(UnconfinedTestDispatcher(testScheduler) + job))

        coordinator.onDetectionResult(
            DetectionResult.Confirmed(
                app = ShortVideoApp.INSTAGRAM,
                eventId = "event_1",
                confidence = DetectionConfidence.MAX,
                timestamp = 1000L
            )
        )

        assertEquals(ShortVideoApp.INSTAGRAM, coordinator.activeApp)
        assertEquals(1, fakeOverlayManager.showPillCallCount)
        assertEquals(ShortVideoApp.INSTAGRAM, fakeOverlayManager.lastShownApp)
        assertEquals(5, fakeOverlayManager.lastShownCount)
        assertEquals(25, fakeOverlayManager.lastShownLimit)
        assertEquals(false, fakeOverlayManager.lastShownBlocked)
    }

    @Test
    fun ignoredDetection_hidesPill() = runTest {
        val job = Job()
        coordinatorJob = job
        val coordinator = createCoordinator(CoroutineScope(UnconfinedTestDispatcher(testScheduler) + job))

        // First confirm
        coordinator.onDetectionResult(
            DetectionResult.Confirmed(
                app = ShortVideoApp.INSTAGRAM,
                eventId = "evt_1",
                confidence = DetectionConfidence.MAX,
                timestamp = 1000L
            )
        )
        assertEquals(1, fakeOverlayManager.showPillCallCount)

        // Then exit short video surface (e.g. user went to Feed/DMs)
        coordinator.onDetectionResult(
            DetectionResult.Ignored(ShortVideoApp.INSTAGRAM, "FEED_TRANSITION")
        )

        assertNull(coordinator.activeApp)
        assertEquals(1, fakeOverlayManager.hidePillCallCount)
    }

    @Test
    fun roomUsageIncrement_updatesPillCountReactivelyWithoutRebuildingWindow() = runTest {
        val job = Job()
        coordinatorJob = job
        val coordinator = createCoordinator(CoroutineScope(UnconfinedTestDispatcher(testScheduler) + job))

        coordinator.onDetectionResult(
            DetectionResult.Confirmed(
                app = ShortVideoApp.INSTAGRAM,
                eventId = "evt_1",
                confidence = DetectionConfidence.MAX,
                timestamp = 1000L
            )
        )
        assertEquals(5, fakeOverlayManager.lastShownCount)

        // Simulate database write committing new count
        fakeUsageRepository.usageFlow.value = fakeUsageRepository.usageFlow.value.copy(instagramCount = 6)

        assertEquals(2, fakeOverlayManager.showPillCallCount)
        assertEquals(6, fakeOverlayManager.lastShownCount)
        assertEquals(25, fakeOverlayManager.lastShownLimit)
    }

    @Test
    fun onAppExited_clearsActiveAppAndHidesPill() = runTest {
        val job = Job()
        coordinatorJob = job
        val coordinator = createCoordinator(CoroutineScope(UnconfinedTestDispatcher(testScheduler) + job))

        coordinator.onDetectionResult(
            DetectionResult.Confirmed(
                app = ShortVideoApp.YOUTUBE,
                eventId = "evt_1",
                confidence = DetectionConfidence.MAX,
                timestamp = 1000L
            )
        )
        assertEquals(ShortVideoApp.YOUTUBE, coordinator.activeApp)
        assertEquals(12, fakeOverlayManager.lastShownCount)

        coordinator.onAppExited()

        assertNull(coordinator.activeApp)
        assertEquals(1, fakeOverlayManager.hidePillCallCount)
    }

    @Test
    fun appSwitching_switchesActivePillToNewTargetPlatform() = runTest {
        val job = Job()
        coordinatorJob = job
        val coordinator = createCoordinator(CoroutineScope(UnconfinedTestDispatcher(testScheduler) + job))

        coordinator.onDetectionResult(
            DetectionResult.Confirmed(
                app = ShortVideoApp.INSTAGRAM,
                eventId = "evt_1",
                confidence = DetectionConfidence.MAX,
                timestamp = 1000L
            )
        )
        assertEquals(ShortVideoApp.INSTAGRAM, fakeOverlayManager.lastShownApp)
        assertEquals(5, fakeOverlayManager.lastShownCount)

        // Switch directly to YouTube Shorts
        coordinator.onDetectionResult(
            DetectionResult.Confirmed(
                app = ShortVideoApp.YOUTUBE,
                eventId = "evt_2",
                confidence = DetectionConfidence.MAX,
                timestamp = 2000L
            )
        )

        assertEquals(ShortVideoApp.YOUTUBE, fakeOverlayManager.lastShownApp)
        assertEquals(12, fakeOverlayManager.lastShownCount)
        assertEquals(50, fakeOverlayManager.lastShownLimit)
    }

    @Test
    fun reset_clearsActiveStateAndHidesAllOverlays() = runTest {
        val job = Job()
        coordinatorJob = job
        val coordinator = createCoordinator(CoroutineScope(UnconfinedTestDispatcher(testScheduler) + job))

        coordinator.onDetectionResult(
            DetectionResult.Confirmed(
                app = ShortVideoApp.INSTAGRAM,
                eventId = "evt_1",
                confidence = DetectionConfidence.MAX,
                timestamp = 1000L
            )
        )

        coordinator.reset()

        assertNull(coordinator.activeApp)
        assertEquals(1, fakeOverlayManager.hideAllCallCount)
    }

    @Test
    fun evaluatingAndUnknownResults_maintainCurrentActiveState() = runTest {
        val job = Job()
        coordinatorJob = job
        val coordinator = createCoordinator(CoroutineScope(UnconfinedTestDispatcher(testScheduler) + job))

        coordinator.onDetectionResult(
            DetectionResult.Confirmed(
                app = ShortVideoApp.INSTAGRAM,
                eventId = "evt_1",
                confidence = DetectionConfidence.MAX,
                timestamp = 1000L
            )
        )
        assertEquals(ShortVideoApp.INSTAGRAM, coordinator.activeApp)

        // Ambiguous or evaluating outcome should not dismiss or alter state
        coordinator.onDetectionResult(
            DetectionResult.Evaluating(
                app = ShortVideoApp.INSTAGRAM,
                confidence = DetectionConfidence.ZERO,
                reason = "SWIPE_IN_PROGRESS"
            )
        )
        coordinator.onDetectionResult(
            DetectionResult.Unknown(
                app = ShortVideoApp.INSTAGRAM,
                confidence = DetectionConfidence.ZERO,
                reason = "CONFLICTING"
            )
        )

        assertEquals(ShortVideoApp.INSTAGRAM, coordinator.activeApp)
    }
}
