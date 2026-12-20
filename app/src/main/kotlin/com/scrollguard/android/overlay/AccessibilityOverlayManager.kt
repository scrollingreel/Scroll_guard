package com.scrollguard.android.overlay

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import com.scrollguard.android.MainActivity
import com.scrollguard.android.accessibility.PrivacySafeLogger
import com.scrollguard.core.designsystem.overlay.BlockingScreenState
import com.scrollguard.core.designsystem.overlay.CounterPillState
import com.scrollguard.core.designsystem.overlay.DailyLimitBlockingScreen
import com.scrollguard.core.designsystem.overlay.FloatingCounterPill
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.domain.model.ReclaimedTimeMetrics
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.overlay.OverlayManager
import com.scrollguard.core.domain.overlay.OverlayPresentationState
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Android WindowManager implementation of [OverlayManager] hosting Compose overlays
 * within the non-intrusive [WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY] window type.
 *
 * PRIVACY & GESTURE PASSTHROUGH GUARANTEES:
 * - Touch Passthrough (REQ-09, NFR-06): The floating counter pill window declares [WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE]
 *   and [WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE], ensuring 100% of gestures (taps, vertical scrolls, horizontal swipes)
 *   pass through to host video players (Instagram, YouTube, Facebook) without interception or latency.
 * - Non-Intercepting Mindful Intervention (Plan 6.3, REQ-08, NFR-06): When a daily quota is reached, the intervention screen
 *   ([DailyLimitBlockingScreen]) is presented with [WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE]. Touches within the Compose
 *   action buttons ("Back to Feed", "Open Dashboard") are processed directly by the overlay, while system navigation gestures
 *   (Android Back gesture, Home gesture, Recents) pass straight through to the OS without trapping or hijacking.
 * - Zero Permission Overhead (DECISION-001): Leverages inherent privileges granted to active AccessibilityServices,
 *   strictly eliminating the need for `android.permission.SYSTEM_ALERT_WINDOW`.
 * - Zero PII: Overlays strictly render aggregate counts and daily limits. Never displays or logs private message content,
 *   captions, creator identities, or URLs.
 * - Reactive Window Re-use: Updates to usage counts stream into an internal [StateFlow] consumed by Compose, avoiding
 *   window removal and re-addition cycles.
 */
@Singleton
class AccessibilityOverlayManager @Inject constructor(
    @ApplicationContext private val applicationContext: Context
) : OverlayManager {

    private val lock = Any()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val overlayEpoch = AtomicLong(0L)
    @Volatile
    private var isServiceDetached: Boolean = false

    private val _presentationState = MutableStateFlow<OverlayPresentationState>(OverlayPresentationState.Hidden)
    override val presentationState: StateFlow<OverlayPresentationState> = _presentationState.asStateFlow()

    private val _pillState = MutableStateFlow<CounterPillState?>(null)
    internal val pillState: StateFlow<CounterPillState?> = _pillState.asStateFlow()

    private val _interventionState = MutableStateFlow<BlockingScreenState?>(null)
    internal val interventionState: StateFlow<BlockingScreenState?> = _interventionState.asStateFlow()

    private var serviceContext: Context? = null
    private var customWindowManager: WindowManager? = null

    private var pillView: ComposeView? = null
    private var pillLifecycleOwner: OverlayLifecycleOwner? = null
    private var isPillAttached: Boolean = false

    private var interventionView: ComposeView? = null
    private var interventionLifecycleOwner: OverlayLifecycleOwner? = null
    private var isInterventionAttached: Boolean = false

    internal val isAttached: Boolean
        get() = isPillAttached || isInterventionAttached

    internal val isPillVisible: Boolean
        get() = isPillAttached

    internal val isInterventionVisible: Boolean
        get() = isInterventionAttached

    private val activeWindowManager: WindowManager?
        get() = customWindowManager ?: (serviceContext ?: applicationContext).getSystemService(Context.WINDOW_SERVICE) as? WindowManager

    private val activeContext: Context
        get() = serviceContext ?: applicationContext

    /**
     * Binds the live AccessibilityService context to acquire service-level window tokens.
     */
    fun attachService(context: Context) {
        synchronized(lock) {
            this.serviceContext = context
            this.isServiceDetached = false
        }
    }

    /**
     * Detaches the service context and dismisses all active overlay views.
     */
    fun detachService() {
        overlayEpoch.incrementAndGet()
        synchronized(lock) {
            this.isServiceDetached = true
            this.serviceContext = null
        }
        hideAll()
    }

    /**
     * Injects a custom [WindowManager] instance for deterministic unit testing.
     */
    internal fun setWindowManager(wm: WindowManager?) {
        synchronized(lock) {
            this.customWindowManager = wm
        }
    }

    override fun showPill(
        app: ShortVideoApp,
        currentCount: Int,
        dailyLimit: Int,
        isBlocked: Boolean
    ) {
        if (isServiceDetached) return
        val expectedEpoch = overlayEpoch.get()

        _presentationState.value = OverlayPresentationState.Pill(
            app = app,
            currentCount = currentCount,
            dailyLimit = dailyLimit,
            isBlocked = isBlocked
        )

        _pillState.value = CounterPillState(
            currentCount = currentCount,
            dailyLimit = dailyLimit,
            appName = app.displayName
        )

        runOnMain {
            synchronized(lock) {
                if (overlayEpoch.get() != expectedEpoch || isServiceDetached) {
                    return@runOnMain
                }
                if (isInterventionAttached) {
                    detachInterventionView()
                }
                if (!isPillAttached) {
                    attachPillView()
                }
            }
        }
    }

    override fun showIntervention(
        app: ShortVideoApp,
        currentCount: Int,
        dailyLimit: Int,
        isGlobal: Boolean
    ) {
        showIntervention(
            app = app,
            currentCount = currentCount,
            dailyLimit = dailyLimit,
            isGlobal = isGlobal,
            avoidedCount = maxOf(0, currentCount - dailyLimit)
        )
    }

    /**
     * Displays the limit intervention overlay with explicit avoided count metrics.
     */
    fun showIntervention(
        app: ShortVideoApp,
        currentCount: Int,
        dailyLimit: Int,
        isGlobal: Boolean,
        avoidedCount: Int
    ) {
        if (isServiceDetached) return
        val expectedEpoch = overlayEpoch.get()

        _presentationState.value = OverlayPresentationState.Intervention(
            app = app,
            currentCount = currentCount,
            dailyLimit = dailyLimit,
            isGlobal = isGlobal
        )

        val effectiveAvoided = if (avoidedCount > 0) avoidedCount else maxOf(0, currentCount - dailyLimit)
        val metrics = ReclaimedTimeMetrics(avoidedVideosCount = effectiveAvoided)
        val appDisplayName = if (isGlobal) "All Short Videos" else app.displayName

        val formattedTime = if (effectiveAvoided > 0) {
            val totalSeconds = metrics.estimatedSecondsSaved
            val hours = totalSeconds / 3600
            val minutes = (totalSeconds % 3600) / 60
            val seconds = totalSeconds % 60
            when {
                hours > 0 -> "${hours}h ${minutes}m"
                seconds > 0 && minutes > 0 -> "${minutes}m ${seconds}s"
                minutes > 0 -> "${minutes}m"
                seconds > 0 -> "${seconds}s"
                else -> "0m"
            }
        } else {
            "0m"
        }

        _interventionState.value = BlockingScreenState(
            appName = appDisplayName,
            dailyLimit = dailyLimit,
            consumedCount = currentCount,
            avoidedCountToday = effectiveAvoided,
            reclaimedTimeFormatted = formattedTime,
            resetTimeNotice = "Resets at midnight (00:00 local time)",
            isGlobalLimit = isGlobal
        )

        runOnMain {
            synchronized(lock) {
                if (overlayEpoch.get() != expectedEpoch || isServiceDetached) {
                    return@runOnMain
                }
                if (isPillAttached) {
                    detachPillView()
                }
                if (!isInterventionAttached) {
                    attachInterventionView()
                }
            }
        }
    }

    override fun hidePill() {
        overlayEpoch.incrementAndGet()
        if (_presentationState.value is OverlayPresentationState.Pill) {
            _presentationState.value = OverlayPresentationState.Hidden
        }
        _pillState.value = null

        runOnMain {
            synchronized(lock) {
                if (isPillAttached) {
                    detachPillView()
                }
            }
        }
    }

    override fun hideIntervention() {
        overlayEpoch.incrementAndGet()
        if (_presentationState.value is OverlayPresentationState.Intervention) {
            _presentationState.value = OverlayPresentationState.Hidden
        }
        _interventionState.value = null

        runOnMain {
            synchronized(lock) {
                if (isInterventionAttached) {
                    detachInterventionView()
                }
            }
        }
    }

    override fun hideAll() {
        overlayEpoch.incrementAndGet()
        _presentationState.value = OverlayPresentationState.Hidden
        _pillState.value = null
        _interventionState.value = null

        runOnMain {
            synchronized(lock) {
                if (isPillAttached) {
                    detachPillView()
                }
                if (isInterventionAttached) {
                    detachInterventionView()
                }
            }
        }
    }

    private fun attachPillView() {
        val wm = activeWindowManager ?: return
        val context = activeContext

        val owner = OverlayLifecycleOwner()
        val view = ComposeView(context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindowOrReleasedFromPool)
            owner.attachTo(this)
            setContent {
                val state by _pillState.collectAsState()
                state?.let { pillState ->
                    ScrollGuardTheme {
                        FloatingCounterPill(state = pillState)
                    }
                }
            }
        }

        val params = createPillLayoutParams(context)

        try {
            wm.addView(view, params)
            owner.start()
            this.pillView = view
            this.pillLifecycleOwner = owner
            this.isPillAttached = true
            PrivacySafeLogger.logLifecycle("Attached FloatingCounterPill overlay")
        } catch (e: Exception) {
            owner.destroy()
            this.pillView = null
            this.pillLifecycleOwner = null
            this.isPillAttached = false
            PrivacySafeLogger.logDiagnostic("Failed to attach overlay pill view: ${PrivacySafeLogger.safeExceptionTag(e)}")
        }
    }

    private fun detachPillView() {
        val wm = activeWindowManager
        val view = pillView
        val owner = pillLifecycleOwner

        try {
            if (view != null && wm != null) {
                wm.removeView(view)
                PrivacySafeLogger.logLifecycle("Removed FloatingCounterPill overlay")
            }
        } catch (e: Exception) {
            PrivacySafeLogger.logDiagnostic("Failed to remove overlay pill view: ${PrivacySafeLogger.safeExceptionTag(e)}")
        } finally {
            owner?.destroy()
            this.pillView = null
            this.pillLifecycleOwner = null
            this.isPillAttached = false
        }
    }

    private fun attachInterventionView() {
        val wm = activeWindowManager ?: return
        val context = activeContext

        val owner = OverlayLifecycleOwner()
        val view = ComposeView(context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindowOrReleasedFromPool)
            owner.attachTo(this)
            setContent {
                val state by _interventionState.collectAsState()
                state?.let { blockingState ->
                    ScrollGuardTheme {
                        DailyLimitBlockingScreen(
                            state = blockingState,
                            onBackToFeedClicked = {
                                hideIntervention()
                            },
                            onOpenDashboardClicked = {
                                openDashboard(context)
                            }
                        )
                    }
                }
            }
        }

        val params = createInterventionLayoutParams(context)

        try {
            wm.addView(view, params)
            owner.start()
            this.interventionView = view
            this.interventionLifecycleOwner = owner
            this.isInterventionAttached = true
            PrivacySafeLogger.logLifecycle("Attached DailyLimitBlockingScreen overlay")
        } catch (e: Exception) {
            owner.destroy()
            this.interventionView = null
            this.interventionLifecycleOwner = null
            this.isInterventionAttached = false
            PrivacySafeLogger.logDiagnostic("Failed to attach overlay intervention view: ${PrivacySafeLogger.safeExceptionTag(e)}")
        }
    }

    private fun detachInterventionView() {
        val wm = activeWindowManager
        val view = interventionView
        val owner = interventionLifecycleOwner

        try {
            if (view != null && wm != null) {
                wm.removeView(view)
                PrivacySafeLogger.logLifecycle("Removed DailyLimitBlockingScreen overlay")
            }
        } catch (e: Exception) {
            PrivacySafeLogger.logDiagnostic("Failed to remove overlay intervention view: ${PrivacySafeLogger.safeExceptionTag(e)}")
        } finally {
            owner?.destroy()
            this.interventionView = null
            this.interventionLifecycleOwner = null
            this.isInterventionAttached = false
        }
    }

    internal fun openDashboard(context: Context) {
        try {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            context.startActivity(intent)
            hideIntervention()
        } catch (e: Exception) {
            PrivacySafeLogger.logDiagnostic("Failed to launch dashboard from intervention: ${PrivacySafeLogger.safeExceptionTag(e)}")
        }
    }

    private fun runOnMain(action: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action()
        } else {
            mainHandler.post(action)
        }
    }

    companion object {
        /**
         * Constructs layout parameters for the floating counter pill.
         *
         * Key Properties:
         * - TYPE_ACCESSIBILITY_OVERLAY: Inherent AccessibilityService window privilege.
         * - FLAG_NOT_TOUCHABLE: 100% touch passthrough to underlying host apps.
         * - FLAG_NOT_FOCUSABLE: Prevents stealing focus or navigation inputs.
         * - Default margins: Inset 48dp from top (below status bar) and 16dp from right.
         */
        fun createPillLayoutParams(context: Context): WindowManager.LayoutParams {
            val density = context.resources.displayMetrics.density
            val marginX = (16 * density).toInt()
            val marginY = (48 * density).toInt()

            return WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.END
                x = marginX
                y = marginY

                // Enable real Android cross-window backdrop blur on API 31+ when supported by the OS
                // (requires zero extra permissions and zero screenshot capture); gracefully falls back
                // to Compose translucent frosted gradients + hairline borders on older/OEM devices.
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    try {
                        val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
                        if (wm?.isCrossWindowBlurEnabled == true) {
                            flags = flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                            blurBehindRadius = (18 * density).toInt()
                        }
                    } catch (_: Exception) {
                        // Graceful fallback to translucent frosted glass styling
                    }
                }
            }
        }

        /**
         * Constructs layout parameters for the limit intervention blocking screen.
         *
         * Policy & Gesture Guarantees (Plan 6.3, REQ-08, NFR-06):
         * - TYPE_ACCESSIBILITY_OVERLAY: Inherent AccessibilityService window privilege.
         * - FLAG_NOT_FOCUSABLE: Crucial for Google Play compliance. The overlay window never consumes
         *   system key navigation or system back gestures. Edge-swipe Back, Home, and Recents pass
         *   unobstructed straight to the Android OS.
         * - FLAG_NOT_TOUCHABLE is strictly OMITTED: Enables interactive button clicks on the Compose
         *   action targets ("Back to Feed", "Open Dashboard").
         * - MATCH_PARENT width and height: Replaces endless feed canvas with a calm, focused pause screen.
         */
        fun createInterventionLayoutParams(context: Context): WindowManager.LayoutParams {
            return WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.CENTER
            }
        }
    }
}
