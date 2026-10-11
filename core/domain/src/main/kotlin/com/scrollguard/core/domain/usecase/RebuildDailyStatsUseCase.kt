package com.scrollguard.core.domain.usecase

import com.scrollguard.core.domain.repository.UsageRepository
import javax.inject.Inject

/**
 * Rebuilds the derived daily aggregate statistics for a given [dateKey] from canonical usage events.
 *
 * Data Integrity Guarantee:
 * Uses the persisted `dateKey` assigned when the events were recorded, preventing historical day
 * assignments from being recalculated under subsequent device timezone changes.
 */
class RebuildDailyStatsUseCase @Inject constructor(
    private val usageRepository: UsageRepository
) {
    suspend operator fun invoke(dateKey: String) {
        require(dateKey.isNotBlank()) { "dateKey cannot be blank" }
        usageRepository.rebuildDailyStats(dateKey)
    }
}
