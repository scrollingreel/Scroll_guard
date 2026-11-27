package com.scrollguard.core.data.repository

import com.scrollguard.core.data.datastore.ScrollGuardPreferencesDataSource
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.model.UsageLimit
import com.scrollguard.core.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Concrete implementation of [PreferencesRepository] backed by Jetpack DataStore Preferences.
 */
@Singleton
class PreferencesRepositoryImpl @Inject constructor(
    private val preferencesDataSource: ScrollGuardPreferencesDataSource
) : PreferencesRepository {

    override fun observeLimits(): Flow<UsageLimit> = preferencesDataSource.usageLimitFlow

    override suspend fun getLimits(): UsageLimit = preferencesDataSource.getLimits()

    override suspend fun setAppLimit(app: ShortVideoApp, limit: Int) {
        preferencesDataSource.setAppLimit(app, limit)
    }

    override suspend fun setGlobalLimit(enabled: Boolean, limit: Int) {
        preferencesDataSource.setGlobalLimit(enabled, limit)
    }

    override suspend fun getLastKnownTimezone(): String = preferencesDataSource.getLastKnownTimezone()

    override suspend fun setLastKnownTimezone(zoneId: String) {
        preferencesDataSource.setLastKnownTimezone(zoneId)
    }

    override suspend fun getLastReconciledDate(): String = preferencesDataSource.getLastReconciledDate()

    override suspend fun setLastReconciledDate(dateKey: String) {
        preferencesDataSource.setLastReconciledDate(dateKey)
    }

    override suspend fun resetToDefaults() {
        preferencesDataSource.resetToDefaults()
    }

    override suspend fun resetLimitsToDefaults() {
        preferencesDataSource.resetLimitsToDefaults()
    }

    override fun observeOnboardingCompleted(): Flow<Boolean> = preferencesDataSource.onboardingCompletedFlow

    override suspend fun isOnboardingCompleted(): Boolean = preferencesDataSource.isOnboardingCompleted()

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        preferencesDataSource.setOnboardingCompleted(completed)
    }
}
