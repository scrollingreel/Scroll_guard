package com.scrollguard.core.domain.repository

import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for managing Diagnostic Developer Mode (REQ-17).
 */
interface DiagnosticDevModeRepository {

    /**
     * Observable flow indicating whether Diagnostic Developer Mode is enabled.
     */
    val isDevModeEnabled: Flow<Boolean>

    /**
     * Toggles Diagnostic Developer Mode.
     */
    suspend fun setDevModeEnabled(enabled: Boolean)
}
