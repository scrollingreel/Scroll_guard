package com.scrollguard.core.domain.usecase

import com.scrollguard.core.domain.model.RecordEventResult
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.repository.UsageRepository
import javax.inject.Inject

/**
 * Records a short-video consumption view event and returns the evaluated [RecordEventResult].
 *
 * Guarantees transactional event idempotency:
 * - Duplicate [eventId]s are detected and rejected without double-counting.
 * - Distinct confirmed transitions receive unique [eventId]s and both increment usage.
 */
class IncrementUsageUseCase @Inject constructor(
    private val usageRepository: UsageRepository
) {
    suspend operator fun invoke(
        app: ShortVideoApp,
        eventId: String,
        timestamp: Long
    ): RecordEventResult {
        require(eventId.isNotBlank()) { "eventId cannot be blank" }
        return usageRepository.recordView(app, eventId, timestamp)
    }
}
