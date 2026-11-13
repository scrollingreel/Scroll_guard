package com.scrollguard.core.domain.repository

import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for managing user affirmative disclosure consent
 * for AccessibilityService privileges.
 */
interface ConsentRepository {
    /**
     * Observes whether the user has granted affirmative consent.
     */
    fun observeConsentState(): Flow<Boolean>

    /**
     * Retrieves the current consent status.
     */
    suspend fun isConsentGranted(): Boolean

    /**
     * Records affirmative consent with the epoch timestamp when granted.
     */
    suspend fun grantConsent(timestamp: Long)

    /**
     * Revokes affirmative consent.
     */
    suspend fun revokeConsent()
}
