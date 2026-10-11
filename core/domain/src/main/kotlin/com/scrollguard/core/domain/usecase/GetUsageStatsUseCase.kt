package com.scrollguard.core.domain.usecase

import com.scrollguard.core.domain.model.DailyUsageSummary
import com.scrollguard.core.domain.repository.UsageRepository
import com.scrollguard.core.domain.time.TimeProvider
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Exposes a reactive [Flow] of [DailyUsageSummary] derived directly from the authoritative database.
 */
class GetUsageStatsUseCase @Inject constructor(
    private val usageRepository: UsageRepository,
    private val timeProvider: TimeProvider
) {
    operator fun invoke(dateKey: String = timeProvider.currentDateKey()): Flow<DailyUsageSummary> {
        return usageRepository.observeDailyUsage(dateKey)
    }
}
