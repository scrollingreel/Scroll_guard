package com.scrollguard.core.domain.usecase

import com.scrollguard.core.domain.model.QuotaState
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.repository.PreferencesRepository
import com.scrollguard.core.domain.repository.UsageRepository
import com.scrollguard.core.domain.time.TimeProvider
import javax.inject.Inject

/**
 * Evaluates whether [app] is currently blocked based on today's usage and configured limits.
 */
class CheckLimitUseCase @Inject constructor(
    private val usageRepository: UsageRepository,
    private val preferencesRepository: PreferencesRepository,
    private val timeProvider: TimeProvider
) {
    suspend operator fun invoke(app: ShortVideoApp): QuotaState {
        val dateKey = timeProvider.currentDateKey()
        val usageSummary = usageRepository.getDailyUsage(dateKey)
        val limits = preferencesRepository.getLimits()

        return QuotaState.evaluate(
            app = app,
            appCount = usageSummary.countFor(app),
            appLimit = limits.limitFor(app),
            totalCount = usageSummary.totalCount,
            limits = limits
        )
    }
}
