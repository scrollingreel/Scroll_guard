package com.scrollguard.android.accessibility

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import com.scrollguard.android.detector.ShortVideoDetectionPipeline
import com.scrollguard.android.di.ApplicationScope
import com.scrollguard.android.overlay.AccessibilityOverlayManager
import com.scrollguard.android.overlay.OverlayCoordinator
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.overlay.OverlayManager
import com.scrollguard.core.domain.repository.AccessibilityStateRepository
import com.scrollguard.core.domain.repository.ConsentRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Android AccessibilityService providing foundational lifecycle handling, event routing,
 * and overlay management for supported short-video applications.
 *
 * PRIVACY AND SECURITY CONSTRAINTS:
 * - Declared with android:exported="true" and strictly protected by signature-level
 *   android.permission.BIND_ACCESSIBILITY_SERVICE.
 * - Zero network permissions (INTERNET permission is strictly absent from the application).
 * - Zero retention of [android.view.accessibility.AccessibilityNodeInfo] instances.
 * - Zero logging or persistence of user messages, captions, comments, or URLs.
 * - Read-only FloatingCounterPill overlays hosted within TYPE_ACCESSIBILITY_OVERLAY with 100% touch passthrough.
 */
@AndroidEntryPoint
class ScrollGuardAccessibilityService : AccessibilityService() {

    @Inject
    lateinit var accessibilityStateRepository: AccessibilityStateRepository

    @Inject
    lateinit var eventRouter: AccessibilityEventRouter

    @Inject
    lateinit var detectionPipeline: ShortVideoDetectionPipeline

    @Inject
    lateinit var overlayManager: OverlayManager

    @Inject
    lateinit var overlayCoordinator: OverlayCoordinator

    @Inject
    lateinit var consentRepository: ConsentRepository

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    @Volatile
    private var isConsentGranted: Boolean = false
    private var consentObserverJob: Job? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        try {
            accessibilityStateRepository.updateConnectionState(true)

            // Attach service context to overlay manager for WindowManager access
            (overlayManager as? AccessibilityOverlayManager)?.attachService(this)

            // Observe affirmative consent reactively so revoking consent in Privacy Center
            // immediately pauses event processing and hides overlays even if the OS switch remains on
            consentObserverJob?.cancel()
            consentObserverJob = applicationScope.launch {
                consentRepository.observeConsentState().collect { granted ->
                    isConsentGranted = granted
                    if (!granted) {
                        overlayCoordinator.stop()
                        overlayManager.hideAll()
                        detectionPipeline.resetAll()
                        PrivacySafeLogger.logLifecycle("Consent revoked: monitoring paused and overlays cleared")
                    } else {
                        overlayCoordinator.start()
                    }
                }
            }

            // Capture initial baseline without counting if a supported app is already active and consent is granted
            if (isConsentGranted) {
                val root = rootInActiveWindow
                val packageName = root?.packageName?.toString()
                val app = packageName?.let { ShortVideoApp.fromPackageName(it) }
                if (app != null) {
                    val evidence = ShortLivedNodeProcessor.extractStructure(root)
                    detectionPipeline.establishBaseline(app, evidence)
                }
            }

            PrivacySafeLogger.logLifecycle("Service connected and baseline initialized")
        } catch (e: Exception) {
            PrivacySafeLogger.logDiagnostic("Failed on connect: ${e.message}")
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!isConsentGranted) {
            return
        }
        try {
            val eventPackage = event?.packageName?.toString()
            if (eventPackage != null && ShortVideoApp.fromPackageName(eventPackage) == null) {
                // User is in an external package (launcher, browser, settings)
                overlayCoordinator.onAppExited()
            }

            val root = rootInActiveWindow ?: event?.source
            val evidence = ShortLivedNodeProcessor.extractStructure(root)
            eventRouter.onAccessibilityEvent(event, evidence)
        } catch (e: Exception) {
            PrivacySafeLogger.logDiagnostic("Error dispatching accessibility event: ${e.message}")
        }
    }

    override fun onInterrupt() {
        try {
            consentObserverJob?.cancel()
            consentObserverJob = null
            overlayCoordinator.stop()
            overlayManager.hideAll()
            (overlayManager as? AccessibilityOverlayManager)?.detachService()
            detectionPipeline.resetAll()
            accessibilityStateRepository.updateConnectionState(false)
            PrivacySafeLogger.logLifecycle("Service interrupted")
        } catch (e: Exception) {
            PrivacySafeLogger.logDiagnostic("Failed on interrupt: ${e.message}")
        }
    }

    override fun onDestroy() {
        try {
            consentObserverJob?.cancel()
            consentObserverJob = null
            overlayCoordinator.stop()
            overlayManager.hideAll()
            (overlayManager as? AccessibilityOverlayManager)?.detachService()
            detectionPipeline.resetAll()
            accessibilityStateRepository.updateConnectionState(false)
            PrivacySafeLogger.logLifecycle("Service destroyed")
        } catch (e: Exception) {
            PrivacySafeLogger.logDiagnostic("Failed on destroy: ${e.message}")
        }
        super.onDestroy()
    }
}
