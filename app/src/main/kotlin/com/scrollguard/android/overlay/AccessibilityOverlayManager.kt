package com.scrollguard.android.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import com.scrollguard.android.accessibility.PrivacySafeLogger
import com.scrollguard.core.designsystem.overlay.CounterPillState
import com.scrollguard.core.designsystem.overlay.FloatingCounterPill
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.overlay.OverlayManager
import com.scrollguard.core.domain.overlay.OverlayPresentationState
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

    private val _presentationState = MutableStateFlow<OverlayPresentationState>(OverlayPresentationState.Hidden)
    override val presentationState: StateFlow<OverlayPresentationState> = _presentationState.asStateFlow()

    private val _pillState = MutableStateFlow<CounterPillState?>(null)
    internal val pillState: StateFlow<CounterPillState?> = _pillState.asStateFlow()

    private var serviceContext: Context? = null
    private var customWindowManager: WindowManager? = null

    private var composeView: ComposeView? = null
    private var lifecycleOwner: OverlayLifecycleOwner? = null
    private var isPillAttached: Boolean = false

    internal val isAttached: Boolean
        get() = isPillAttached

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
        }
    }

    /**
     * Detaches the service context and dismisses all active overlay views.
     */
    fun detachService() {
        hideAll()
        synchronized(lock) {
            this.serviceContext = null
        }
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
        _presentationState.value = OverlayPresentationState.Intervention(
            app = app,
            currentCount = currentCount,
            dailyLimit = dailyLimit,
            isGlobal = isGlobal
        )
    }

    override fun hidePill() {
        _presentationState.value = OverlayPresentationState.Hidden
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
        if (_presentationState.value is OverlayPresentationState.Intervention) {
            _presentationState.value = OverlayPresentationState.Hidden
        }
    }

    override fun hideAll() {
        hidePill()
        hideIntervention()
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
            this.composeView = view
            this.lifecycleOwner = owner
            this.isPillAttached = true
            PrivacySafeLogger.logLifecycle("Attached FloatingCounterPill overlay")
        } catch (e: Exception) {
            owner.destroy()
            this.composeView = null
            this.lifecycleOwner = null
            this.isPillAttached = false
            PrivacySafeLogger.logDiagnostic("Failed to attach overlay pill view: ${e.message}")
        }
    }

    private fun detachPillView() {
        val wm = activeWindowManager
        val view = composeView
        val owner = lifecycleOwner

        try {
            if (view != null && wm != null) {
                wm.removeView(view)
                PrivacySafeLogger.logLifecycle("Removed FloatingCounterPill overlay")
            }
        } catch (e: Exception) {
            PrivacySafeLogger.logDiagnostic("Failed to remove overlay pill view: ${e.message}")
        } finally {
            owner?.destroy()
            this.composeView = null
            this.lifecycleOwner = null
            this.isPillAttached = false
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
            }
        }
    }
}
