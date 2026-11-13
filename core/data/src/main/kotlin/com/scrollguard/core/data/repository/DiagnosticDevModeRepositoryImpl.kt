package com.scrollguard.core.data.repository

import com.scrollguard.core.data.datastore.ScrollGuardPreferencesDataSource
import com.scrollguard.core.domain.repository.DiagnosticDevModeRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementation of [DiagnosticDevModeRepository] backed by [ScrollGuardPreferencesDataSource].
 */
@Singleton
class DiagnosticDevModeRepositoryImpl @Inject constructor(
    private val preferencesDataSource: ScrollGuardPreferencesDataSource
) : DiagnosticDevModeRepository {

    override val isDevModeEnabled: Flow<Boolean> = preferencesDataSource.diagnosticDevModeEnabledFlow

    override suspend fun setDevModeEnabled(enabled: Boolean) {
        preferencesDataSource.setDiagnosticDevModeEnabled(enabled)
    }
}
