package com.scrollguard.core.domain.time

import java.time.ZoneId

/**
 * Abstraction for system time and timezone operations.
 *
 * Enables 100% deterministic testing for local-midnight resets, timezone shifts,
 * and date boundary calculations without depending on system clocks directly.
 */
interface TimeProvider {
    /**
     * Returns the current UTC epoch time in milliseconds.
     */
    fun currentTimeMillis(): Long

    /**
     * Returns the active local [ZoneId] for the device.
     */
    fun currentZoneId(): ZoneId

    /**
     * Returns the current date key formatted as "YYYY-MM-DD" in the active local timezone.
     */
    fun currentDateKey(): String

    /**
     * Computes the date key formatted as "YYYY-MM-DD" for a specific [epochMillis]
     * under the specified [zoneId] (defaulting to the current active timezone).
     */
    fun dateKeyFor(epochMillis: Long, zoneId: ZoneId = currentZoneId()): String

    /**
     * Calculates the remaining milliseconds until the next local midnight (00:00:00).
     */
    fun millisUntilNextMidnight(): Long
}
