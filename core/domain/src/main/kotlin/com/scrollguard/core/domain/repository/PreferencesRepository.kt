package com.scrollguard.core.domain.repository

import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.model.UsageLimit
import kotlinx.coroutines.flow.Flow

/**
 * Repository contract for managing user preferences, limit configurations, and timezone tracking.
 */
interface PreferencesRepository {

    /**
     * Observes the active [UsageLimit] configuration reactively.
     */
    fun observeLimits(): Flow<UsageLimit>

    /**
     * Retrieves the current snapshot of [UsageLimit].
     */
    suspend fun getLimits(): UsageLimit

    /**
     * Updates the daily limit for a specific [app].
     */
    suspend fun setAppLimit(app: ShortVideoApp, limit: Int)

    /**
     * Updates the optional global daily limit configuration.
     */
    suspend fun setGlobalLimit(enabled: Boolean, limit: Int)

    /**
     * Retrieves the last known system timezone ID recorded by ScrollGuard.
     */
    suspend fun getLastKnownTimezone(): String

    /**
     * Updates the last known system timezone ID.
     */
    suspend fun setLastKnownTimezone(zoneId: String)

    /**
     * Retrieves the last reconciled local calendar date key (e.g. "YYYY-MM-DD").
     */
    suspend fun getLastReconciledDate(): String

    /**
     * Updates the last reconciled local calendar date key.
     */
    suspend fun setLastReconciledDate(dateKey: String)

    /**
     * Resets all preferences and limits to application defaults.
     */
    suspend fun resetToDefaults()

    /**
     * Resets only daily app limits and global cap preferences to application defaults,
     * preserving accessibility consent, onboarding state, timezone, and diagnostic preferences.
     */
    suspend fun resetLimitsToDefaults() {}

    /**
     * Observes whether first-launch onboarding has been completed or skipped.
     */
    fun observeOnboardingCompleted(): Flow<Boolean> = kotlinx.coroutines.flow.flowOf(false)

    /**
     * Retrieves whether onboarding has been completed or skipped.
     */
    suspend fun isOnboardingCompleted(): Boolean = false

    /**
     * Updates the onboarding completion status.
     */
    suspend fun setOnboardingCompleted(completed: Boolean) {}
}
