package com.scrollguard.core.domain.usecase

import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.repository.PreferencesRepository
import javax.inject.Inject

/**
 * Updates the daily quota limit for a specific [ShortVideoApp].
 */
class UpdateAppLimitUseCase @Inject constructor(
    private val preferencesRepository: PreferencesRepository
) {
    suspend operator fun invoke(app: ShortVideoApp, limit: Int) {
        require(limit > 0) { "Limit must be greater than 0" }
        preferencesRepository.setAppLimit(app, limit)
    }
}
