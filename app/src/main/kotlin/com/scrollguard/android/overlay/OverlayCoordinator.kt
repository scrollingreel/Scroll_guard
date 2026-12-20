package com.scrollguard.android.overlay

import com.scrollguard.android.di.ApplicationScope
import com.scrollguard.core.domain.model.DailyUsageSummary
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.time.ZoneOffset
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Coordinates overlay presentation state reactively between the short-video detection pipeline,
 * Room local persistence, and [OverlayManager].
 *
 * ARCHITECTURAL CONSTRAINTS:
 * - Single Source of Truth (DECISION-004): Usage counts are derived strictly from Room persistence via
 *   [UsageRepository.observeDailyUsage]. No local in-memory counters are maintained or duplicated.
 * - Reactive Updates: Whenever a view transition commits to SQLite, Room emits the updated summary,
 *   which reactively updates the active pill display without rebuilding the overlay window.
 * - Golden Rule (DECISION-003): The overlay pill is shown strictly during confirmed short-video modes
 *   ([DetectionResult.Confirmed]) and hidden immediately upon exit ([DetectionResult.Ignored] or external package).
 */
@Singleton
class OverlayCoordinator @Inject constructor(
    private val overlayManager: OverlayManager,
    private val usageRepository: UsageRepository,
    private val preferencesRepository: PreferencesRepository,
    private val timeProvider: TimeProvider,
    @ApplicationScope private val applicationScope: CoroutineScope
) {

    private val activeAppFlow = MutableStateFlow<ShortVideoApp?>(null)
    private var observationJob: Job? = null
    @Volatile
    private var isStopped: Boolean = false

    val activeApp: ShortVideoApp?
        get() = activeAppFlow.value

    init {
        start()
    }

    /**
     * Initializes the reactive observation pipeline connecting active app detection
     * with Room database streams and DataStore limit configurations.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun start() {
        isStopped = false
        if (observationJob?.isActive == true) return

        observationJob = applicationScope.launch {
            var wasShowing = false
            activeAppFlow.flatMapLatest { app ->
                if (app == null) {
                    flowOf(null)
                } else {
                    val dateKey = timeProvider.currentDateKey()
                    combine(
                        usageRepository.observeDailyUsage(dateKey),
                        preferencesRepository.observeLimits()
                    ) { usage, limits ->
                        val count = usage.countFor(app)
                        val limit = limits.limitFor(app)
                        val quotaState = QuotaState.evaluate(
                            app = app,
                            appCount = count,
                            appLimit = limit,
                            totalCount = usage.totalCount,
                            limits = limits
                        )
                        quotaState
                    }
                }
            }.collect { quotaState ->
                if (quotaState != null) {
                    wasShowing = true
                    if (quotaState.isBlocked) {
                        val isGlobal = quotaState.blockReason == QuotaState.BlockReason.GlobalLimitExceeded
                        val countToShow = if (isGlobal) quotaState.totalCount else quotaState.currentCount
                        val limitToShow = if (isGlobal) (quotaState.globalLimit ?: quotaState.dailyLimit) else quotaState.dailyLimit
                        overlayManager.hidePill()
                        overlayManager.showIntervention(
                            app = quotaState.app,
                            currentCount = countToShow,
                            dailyLimit = limitToShow,
                            isGlobal = isGlobal
                        )
                    } else {
                        overlayManager.hideIntervention()
                        val effectivePillQuota = resolveEffectivePillQuota(quotaState)
                        overlayManager.showPill(
                            app = quotaState.app,
                            currentCount = effectivePillQuota.first,
                            dailyLimit = effectivePillQuota.second,
                            isBlocked = false
                        )
                    }
                } else if (wasShowing) {
                    wasShowing = false
                    overlayManager.hidePill()
                    overlayManager.hideIntervention()
                }
            }
        }
    }

    /**
     * Handles detection outcomes evaluated by the short-video detection pipeline.
     */
    fun onDetectionResult(result: DetectionResult) {
        when (result) {
            is DetectionResult.Confirmed -> {
                if (!isStopped) {
                    activeAppFlow.value = result.app
                }
            }
            is DetectionResult.Ignored -> {
                // User navigated away from short-video surface inside the host app (e.g. Feed, DMs, Profile)
                activeAppFlow.value = null
            }
            is DetectionResult.Unknown, is DetectionResult.Evaluating -> {
                // Maintain current state during debounce or indeterminate transitions
            }
        }
    }

    /**
     * Invoked when the user navigates away from supported short-video applications to an external package
     * (e.g. system launcher, browser, or other non-target application).
     */
    fun onAppExited() {
        activeAppFlow.value = null
    }

    /**
     * Stops observation, clears active state, and hides all overlays.
     */
    fun stop() {
        isStopped = true
        activeAppFlow.value = null
        observationJob?.cancel()
        observationJob = null
        overlayManager.hideAll()
    }

    /**
     * Resets active state and clears all overlay windows (e.g. on service disconnect/interruption).
     */
    fun reset() {
        activeAppFlow.value = null
        overlayManager.hideAll()
    }

    companion object {
        /**
         * Resolves the `(count, limit)` pair displayed on the floating counter pill so the
         * visible count and ScrollBuddy mood always reflect the tightest quota driving intervention.
         */
        internal fun resolveEffectivePillQuota(quotaState: QuotaState): Pair<Int, Int> {
            val globalLimit = quotaState.globalLimit
            if (globalLimit != null && globalLimit > 0) {
                val appRatio = if (quotaState.dailyLimit > 0) {
                    quotaState.currentCount.toFloat() / quotaState.dailyLimit.toFloat()
                } else 0f
                val globalRatio = quotaState.totalCount.toFloat() / globalLimit.toFloat()
                val appRemaining = (quotaState.dailyLimit - quotaState.currentCount).coerceAtLeast(0)
                val globalRemaining = (globalLimit - quotaState.totalCount).coerceAtLeast(0)
                if (globalRemaining < appRemaining || globalRatio >= appRatio) {
                    return quotaState.totalCount to globalLimit
                }
            }
            return quotaState.currentCount to quotaState.dailyLimit
        }

        /**
         * Creates a lightweight no-op [OverlayCoordinator] instance for testing environments.
         */
        fun createNoOp(scope: CoroutineScope): OverlayCoordinator {
            val dummyOverlayManager = object : OverlayManager {
                override val presentationState = MutableStateFlow<OverlayPresentationState>(OverlayPresentationState.Hidden)
                override fun showPill(app: ShortVideoApp, currentCount: Int, dailyLimit: Int, isBlocked: Boolean) {}
                override fun showIntervention(app: ShortVideoApp, currentCount: Int, dailyLimit: Int, isGlobal: Boolean) {}
                override fun hidePill() {}
                override fun hideIntervention() {}
                override fun hideAll() {}
            }

            val dummyUsageRepo = object : UsageRepository {
                override suspend fun recordView(app: ShortVideoApp, eventId: String, timestamp: Long): RecordEventResult {
                    val dummyQuota = QuotaState(app, 0, 0, 0, 0, null, false, QuotaState.Urgency.Normal, QuotaState.BlockReason.None)
                    return RecordEventResult.Duplicate(dummyQuota)
                }
                override fun observeDailyUsage(dateKey: String): Flow<DailyUsageSummary> = flowOf(DailyUsageSummary(dateKey))
                override suspend fun getDailyUsage(dateKey: String): DailyUsageSummary = DailyUsageSummary(dateKey)
                override fun observeEvents(dateKey: String): Flow<List<UsageRecord>> = flowOf(emptyList())
                override suspend fun rebuildDailyStats(dateKey: String) {}
                override suspend fun purgeEventsOlderThan(cutoffTimestamp: Long): Int = 0
                override suspend fun clearAllHistory() {}
                override fun observeStreak(): Flow<StreakRecord> = flowOf(StreakRecord(0, 0, ""))
                override suspend fun getStreak(): StreakRecord = StreakRecord(0, 0, "")
                override suspend fun updateStreak(streak: StreakRecord) {}
            }

            val dummyPrefRepo = object : PreferencesRepository {
                override fun observeLimits(): Flow<UsageLimit> = flowOf(UsageLimit())
                override suspend fun getLimits(): UsageLimit = UsageLimit()
                override suspend fun setAppLimit(app: ShortVideoApp, limit: Int) {}
                override suspend fun setGlobalLimit(enabled: Boolean, limit: Int) {}
                override suspend fun getLastKnownTimezone(): String = "UTC"
                override suspend fun setLastKnownTimezone(zoneId: String) {}
                override suspend fun getLastReconciledDate(): String = "2026-11-21"
                override suspend fun setLastReconciledDate(dateKey: String) {}
                override suspend fun resetToDefaults() {}
            }

            val dummyTimeProvider = object : TimeProvider {
                override fun currentTimeMillis(): Long = 0L
                override fun currentZoneId(): ZoneId = ZoneOffset.UTC
                override fun currentDateKey(): String = "2026-11-21"
                override fun dateKeyFor(epochMillis: Long, zoneId: ZoneId): String = "2026-11-21"
                override fun millisUntilNextMidnight(): Long = 0L
            }

            return OverlayCoordinator(
                overlayManager = dummyOverlayManager,
                usageRepository = dummyUsageRepo,
                preferencesRepository = dummyPrefRepo,
                timeProvider = dummyTimeProvider,
                applicationScope = scope
            )
        }
    }
}
