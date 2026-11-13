package com.scrollguard.android.accessibility

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import com.scrollguard.android.detector.ShortVideoDetectionPipeline
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.repository.AccessibilityStateRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Android AccessibilityService providing foundational lifecycle handling and event routing
 * for supported short-video applications.
 *
 * PRIVACY AND SECURITY CONSTRAINTS:
 * - Declared with android:exported="true" and strictly protected by signature-level
 *   android.permission.BIND_ACCESSIBILITY_SERVICE.
 * - Zero network permissions (INTERNET permission is strictly absent from the application).
 * - Zero retention of [android.view.accessibility.AccessibilityNodeInfo] instances.
 * - Zero logging or persistence of user messages, captions, comments, or URLs.
 */
@AndroidEntryPoint
class ScrollGuardAccessibilityService : AccessibilityService() {

    @Inject
    lateinit var accessibilityStateRepository: AccessibilityStateRepository

    @Inject
    lateinit var eventRouter: AccessibilityEventRouter

    @Inject
    lateinit var detectionPipeline: ShortVideoDetectionPipeline

    override fun onServiceConnected() {
        super.onServiceConnected()
        try {
            accessibilityStateRepository.updateConnectionState(true)

            // Capture initial baseline without counting if a supported app is already active
            val root = rootInActiveWindow
            val packageName = root?.packageName?.toString()
            val app = packageName?.let { ShortVideoApp.fromPackageName(it) }
            if (app != null) {
                val evidence = ShortLivedNodeProcessor.extractStructure(root)
                detectionPipeline.establishBaseline(app, evidence)
            }

            PrivacySafeLogger.logLifecycle("Service connected and baseline initialized")
        } catch (e: Exception) {
            PrivacySafeLogger.logDiagnostic("Failed on connect: ${e.message}")
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        try {
            val root = rootInActiveWindow ?: event?.source
            val evidence = ShortLivedNodeProcessor.extractStructure(root)
            eventRouter.onAccessibilityEvent(event, evidence)
        } catch (e: Exception) {
            PrivacySafeLogger.logDiagnostic("Error dispatching accessibility event: ${e.message}")
        }
    }

    override fun onInterrupt() {
        try {
            detectionPipeline.resetAll()
            accessibilityStateRepository.updateConnectionState(false)
            PrivacySafeLogger.logLifecycle("Service interrupted")
        } catch (e: Exception) {
            PrivacySafeLogger.logDiagnostic("Failed on interrupt: ${e.message}")
        }
    }

    override fun onDestroy() {
        try {
            detectionPipeline.resetAll()
            accessibilityStateRepository.updateConnectionState(false)
            PrivacySafeLogger.logLifecycle("Service destroyed")
        } catch (e: Exception) {
            PrivacySafeLogger.logDiagnostic("Failed on destroy: ${e.message}")
        }
        super.onDestroy()
    }
}
