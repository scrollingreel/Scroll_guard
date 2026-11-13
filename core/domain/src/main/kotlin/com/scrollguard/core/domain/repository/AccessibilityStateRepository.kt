package com.scrollguard.core.domain.repository

import com.scrollguard.core.domain.model.AccessibilityServiceState
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for observing and reporting the live operational state
 * of the AccessibilityService.
 */
interface AccessibilityStateRepository {
    /**
     * Observes live changes in the accessibility service state.
     */
    fun observeServiceState(): Flow<AccessibilityServiceState>

    /**
     * Retrieves the current accessibility service state.
     */
    suspend fun getServiceState(): AccessibilityServiceState

    /**
     * Updates the internal connection status when the service connects or disconnects.
     */
    fun updateConnectionState(isConnected: Boolean)
}
