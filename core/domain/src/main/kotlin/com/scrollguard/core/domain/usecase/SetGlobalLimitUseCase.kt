package com.scrollguard.core.domain.usecase

import com.scrollguard.core.domain.repository.PreferencesRepository
import javax.inject.Inject

/**
 * Updates the optional global daily limit configuration.
 */
class SetGlobalLimitUseCase @Inject constructor(
    private val preferencesRepository: PreferencesRepository
) {
    suspend operator fun invoke(enabled: Boolean, limit: Int) {
        require(limit > 0) { "Global limit must be greater than 0" }
        preferencesRepository.setGlobalLimit(enabled, limit)
    }
}
