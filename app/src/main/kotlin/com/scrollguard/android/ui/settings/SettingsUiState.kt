package com.scrollguard.android.ui.settings

import com.scrollguard.core.domain.model.AccessibilityServiceState
import com.scrollguard.core.domain.model.UsageLimit

/**
 * Immutable UI state model for the full Settings screen (REQ-16).
 */
data class SettingsUiState(
    val limits: UsageLimit = UsageLimit(),
    val serviceState: AccessibilityServiceState = AccessibilityServiceState.ConsentPending,
    val isConsentGranted: Boolean = false,
    val isDevModeEnabled: Boolean = false,
    val versionName: String = "1.0.0",
    val isClearHistoryDialogOpen: Boolean = false,
    val isResetLimitsDialogOpen: Boolean = false,
    val isClearingHistory: Boolean = false,
    val isResettingLimits: Boolean = false,
    val feedbackMessage: String? = null,
    val isLoading: Boolean = false
)
