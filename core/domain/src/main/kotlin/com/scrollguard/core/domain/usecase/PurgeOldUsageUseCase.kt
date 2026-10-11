package com.scrollguard.core.domain.usecase

import com.scrollguard.core.domain.repository.UsageRepository
import com.scrollguard.core.domain.time.TimeProvider
import javax.inject.Inject

/**
 * Purges raw canonical usage events older than [retentionDays] while preserving daily summaries.
 */
class PurgeOldUsageUseCase @Inject constructor(
    private val usageRepository: UsageRepository,
    private val timeProvider: TimeProvider
) {
    suspend operator fun invoke(retentionDays: Int = DEFAULT_RETENTION_DAYS): Int {
        require(retentionDays > 0) { "Retention days must be greater than 0" }
        val retentionMillis = retentionDays.toLong() * 24 * 60 * 60 * 1000
        val cutoffTimestamp = timeProvider.currentTimeMillis() - retentionMillis
        return usageRepository.purgeEventsOlderThan(cutoffTimestamp)
    }

    companion object {
        const val DEFAULT_RETENTION_DAYS = 30
    }
}
