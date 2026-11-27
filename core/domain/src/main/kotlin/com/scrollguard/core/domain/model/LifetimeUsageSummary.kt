package com.scrollguard.core.domain.model

/**
 * Authoritative aggregated lifetime statistics across all retained history in SQLite.
 *
 * @property totalWatched Total short-form videos watched across all retained daily records.
 * @property totalAvoided Total videos avoided (blocked interventions) across all retained records.
 * @property recordedDaysCount Total distinct calendar day rows recorded in history.
 */
data class LifetimeUsageSummary(
    val totalWatched: Int = 0,
    val totalAvoided: Int = 0,
    val recordedDaysCount: Int = 0
)
