package com.scrollguard.core.domain.model

/**
 * Result of attempting to record a short-video consumption event.
 *
 * Guarantees transactional event idempotency:
 * - [Success]: A distinct event was recorded and counters were incremented.
 * - [Duplicate]: An event with an identical eventId was rejected without incrementing counters.
 */
sealed interface RecordEventResult {
    val quotaState: QuotaState

    data class Success(override val quotaState: QuotaState) : RecordEventResult

    data class Duplicate(override val quotaState: QuotaState) : RecordEventResult
}
