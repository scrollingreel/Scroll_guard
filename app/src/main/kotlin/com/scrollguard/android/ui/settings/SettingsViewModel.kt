package com.scrollguard.android.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scrollguard.core.domain.model.AccessibilityServiceState
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.model.UsageLimit
import com.scrollguard.core.domain.repository.AccessibilityStateRepository
import com.scrollguard.core.domain.repository.ConsentRepository
import com.scrollguard.core.domain.repository.DiagnosticDevModeRepository
import com.scrollguard.core.domain.repository.PreferencesRepository
import com.scrollguard.core.domain.repository.UsageRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel managing the full Settings screen lifecycle, per-app quota adjustments,
 * global daily limit toggle, diagnostic developer mode, and permanent data reset actions.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
    private val usageRepository: UsageRepository,
    private val accessibilityStateRepository: AccessibilityStateRepository,
    private val consentRepository: ConsentRepository,
    private val devModeRepository: DiagnosticDevModeRepository
) : ViewModel() {

    private val _isClearHistoryDialogOpen = MutableStateFlow(false)
    private val _isResetLimitsDialogOpen = MutableStateFlow(false)
    private val _isClearingHistory = MutableStateFlow(false)
    private val _isResettingLimits = MutableStateFlow(false)
    private val _feedbackMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.observeLimits(),
        accessibilityStateRepository.observeServiceState(),
        consentRepository.observeConsentState(),
        devModeRepository.isDevModeEnabled,
        combine(
            _isClearHistoryDialogOpen,
            _isResetLimitsDialogOpen,
            _isClearingHistory,
            _isResettingLimits,
            _feedbackMessage
        ) { clearDialog, resetDialog, clearing, resetting, feedback ->
            DialogsAndFeedbackState(clearDialog, resetDialog, clearing, resetting, feedback)
        }
    ) { limits, serviceState, isConsentGranted, isDevModeEnabled, dialogsState ->
        SettingsUiState(
            limits = limits,
            serviceState = serviceState,
            isConsentGranted = isConsentGranted,
            isDevModeEnabled = isDevModeEnabled,
            isClearHistoryDialogOpen = dialogsState.isClearHistoryDialogOpen,
            isResetLimitsDialogOpen = dialogsState.isResetLimitsDialogOpen,
            isClearingHistory = dialogsState.isClearingHistory,
            isResettingLimits = dialogsState.isResettingLimits,
            feedbackMessage = dialogsState.feedbackMessage,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState(isLoading = true)
    )

    /**
     * Updates the daily limit for a specific [ShortVideoApp].
     */
    fun onUpdateAppLimit(app: ShortVideoApp, limit: Int) {
        val clamped = limit.coerceIn(5, 500)
        viewModelScope.launch {
            preferencesRepository.setAppLimit(app, clamped)
        }
    }

    /**
     * Updates the optional global daily limit configuration.
     */
    fun onUpdateGlobalLimit(enabled: Boolean, limit: Int) {
        val clamped = limit.coerceIn(5, 1000)
        viewModelScope.launch {
            preferencesRepository.setGlobalLimit(enabled, clamped)
        }
    }

    /**
     * Toggles Diagnostic Developer Mode.
     */
    fun onToggleDiagnosticDevMode(enabled: Boolean) {
        viewModelScope.launch {
            devModeRepository.setDevModeEnabled(enabled)
        }
    }

    fun onOpenClearHistoryDialog() {
        _isClearHistoryDialogOpen.value = true
    }

    fun onDismissClearHistoryDialog() {
        _isClearHistoryDialogOpen.value = false
    }

    /**
     * Permanently wipes all usage events, daily stats, and streaks from SQLite Room database,
     * while preserving limits, preferences, and accessibility consent.
     */
    fun onConfirmClearHistory() {
        viewModelScope.launch {
            _isClearingHistory.value = true
            try {
                usageRepository.clearAllHistory()
                _feedbackMessage.value = "Usage history permanently cleared"
            } finally {
                _isClearingHistory.value = false
                _isClearHistoryDialogOpen.value = false
            }
        }
    }

    fun onOpenResetLimitsDialog() {
        _isResetLimitsDialogOpen.value = true
    }

    fun onDismissResetLimitsDialog() {
        _isResetLimitsDialogOpen.value = false
    }

    /**
     * Resets all daily limits to application defaults.
     */
    fun onConfirmResetLimits() {
        viewModelScope.launch {
            _isResettingLimits.value = true
            try {
                preferencesRepository.resetLimitsToDefaults()
                _feedbackMessage.value = "Daily limits reset to defaults"
            } finally {
                _isResettingLimits.value = false
                _isResetLimitsDialogOpen.value = false
            }
        }
    }

    fun onClearFeedbackMessage() {
        _feedbackMessage.value = null
    }

    private data class DialogsAndFeedbackState(
        val isClearHistoryDialogOpen: Boolean,
        val isResetLimitsDialogOpen: Boolean,
        val isClearingHistory: Boolean,
        val isResettingLimits: Boolean,
        val feedbackMessage: String?
    )
}
