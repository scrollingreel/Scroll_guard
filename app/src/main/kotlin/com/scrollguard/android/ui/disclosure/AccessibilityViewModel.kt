package com.scrollguard.android.ui.disclosure

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scrollguard.core.domain.model.AccessibilityServiceState
import com.scrollguard.core.domain.repository.AccessibilityStateRepository
import com.scrollguard.core.domain.repository.ConsentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel managing affirmative consent states and operational status for AccessibilityService.
 */
@HiltViewModel
class AccessibilityViewModel @Inject constructor(
    private val consentRepository: ConsentRepository,
    private val accessibilityStateRepository: AccessibilityStateRepository
) : ViewModel() {

    val serviceState: StateFlow<AccessibilityServiceState> =
        accessibilityStateRepository.observeServiceState()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = AccessibilityServiceState.ConsentPending
            )

    val isConsentGranted: StateFlow<Boolean> =
        consentRepository.observeConsentState()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = false
            )

    /**
     * Invoked when user affirmatively consents ("Agree & Continue").
     * Returns true to signal that navigation to Android Accessibility Settings is permitted.
     */
    fun onConsentGranted(timestamp: Long = System.currentTimeMillis()): Boolean {
        viewModelScope.launch {
            consentRepository.grantConsent(timestamp)
        }
        return true
    }

    /**
     * Invoked when user declines the disclosure.
     * Leaves consent as ungranted.
     */
    fun onConsentDeclined() {
        // User explicitly declined disclosure; no-op to leave consent as false
    }

    /**
     * Revokes consent (e.g. from Settings screen).
     */
    fun onRevokeConsent() {
        viewModelScope.launch {
            consentRepository.revokeConsent()
        }
    }
}
