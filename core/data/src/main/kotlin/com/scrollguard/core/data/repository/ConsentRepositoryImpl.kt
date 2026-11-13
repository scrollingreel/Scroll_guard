package com.scrollguard.core.data.repository

import com.scrollguard.core.data.datastore.ScrollGuardPreferencesDataSource
import com.scrollguard.core.domain.repository.ConsentRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Concrete implementation of [ConsentRepository] backed by DataStore Preferences.
 */
@Singleton
class ConsentRepositoryImpl @Inject constructor(
    private val preferencesDataSource: ScrollGuardPreferencesDataSource
) : ConsentRepository {

    override fun observeConsentState(): Flow<Boolean> = preferencesDataSource.consentGrantedFlow

    override suspend fun isConsentGranted(): Boolean = preferencesDataSource.isConsentGranted()

    override suspend fun grantConsent(timestamp: Long) {
        preferencesDataSource.setConsentGranted(granted = true, timestamp = timestamp)
    }

    override suspend fun revokeConsent() {
        preferencesDataSource.setConsentGranted(granted = false, timestamp = 0L)
    }
}
