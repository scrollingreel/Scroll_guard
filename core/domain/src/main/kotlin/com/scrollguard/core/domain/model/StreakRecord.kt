package com.scrollguard.core.domain.model

/**
 * Immutable streak tracking metrics.
 */
data class StreakRecord(
    val currentStreakDays: Int = 0,
    val bestStreakDays: Int = 0,
    val lastActiveDateKey: String? = null
)
