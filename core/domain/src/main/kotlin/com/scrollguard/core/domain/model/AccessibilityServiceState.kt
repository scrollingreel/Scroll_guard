package com.scrollguard.core.domain.model

/**
 * Immutable lifecycle and operational state of ScrollGuard's AccessibilityService.
 */
sealed class AccessibilityServiceState {
    /**
     * User has not yet granted affirmative disclosure consent in the onboarding flow.
     */
    data object ConsentPending : AccessibilityServiceState()

    /**
     * User has granted consent, but the service is currently turned off in Android Accessibility Settings.
     */
    data object DisabledInSettings : AccessibilityServiceState()

    /**
     * The service is actively connected and running in the background.
     */
    data object Connected : AccessibilityServiceState()

    /**
     * The service was connected, but was interrupted, crashed, or disconnected.
     */
    data object Disconnected : AccessibilityServiceState()

    val isOperational: Boolean
        get() = this is Connected
}
