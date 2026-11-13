package com.scrollguard.android.accessibility

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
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

    override fun onServiceConnected() {
        super.onServiceConnected()
        try {
            accessibilityStateRepository.updateConnectionState(true)
            PrivacySafeLogger.logLifecycle("Service connected")
        } catch (e: Exception) {
            PrivacySafeLogger.logDiagnostic("Failed to update connection state on connect: ${e.message}")
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        try {
            eventRouter.onAccessibilityEvent(event)
        } catch (e: Exception) {
            PrivacySafeLogger.logDiagnostic("Error dispatching accessibility event: ${e.message}")
        }
    }

    override fun onInterrupt() {
        try {
            accessibilityStateRepository.updateConnectionState(false)
            PrivacySafeLogger.logLifecycle("Service interrupted")
        } catch (e: Exception) {
            PrivacySafeLogger.logDiagnostic("Failed to update connection state on interrupt: ${e.message}")
        }
    }

    override fun onDestroy() {
        try {
            accessibilityStateRepository.updateConnectionState(false)
            PrivacySafeLogger.logLifecycle("Service destroyed")
        } catch (e: Exception) {
            PrivacySafeLogger.logDiagnostic("Failed to update connection state on destroy: ${e.message}")
        }
        super.onDestroy()
    }
}
