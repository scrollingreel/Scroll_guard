package com.scrollguard.core.domain.time

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Production implementation of [TimeProvider] backed by the device's system clock and timezone.
 */
@Singleton
class SystemTimeProvider @Inject constructor() : TimeProvider {

    override fun currentTimeMillis(): Long = System.currentTimeMillis()

    override fun currentZoneId(): ZoneId = ZoneId.systemDefault()

    override fun currentDateKey(): String = dateKeyFor(currentTimeMillis(), currentZoneId())

    override fun dateKeyFor(epochMillis: Long, zoneId: ZoneId): String {
        val instant = Instant.ofEpochMilli(epochMillis)
        val localDate = LocalDate.ofInstant(instant, zoneId)
        return localDate.format(DateTimeFormatter.ISO_LOCAL_DATE)
    }

    override fun millisUntilNextMidnight(): Long {
        val now = Instant.ofEpochMilli(currentTimeMillis())
        val zone = currentZoneId()
        val nextMidnight = LocalDate.ofInstant(now, zone)
            .plusDays(1)
            .atStartOfDay(zone)
            .toInstant()

        return Duration.between(now, nextMidnight).toMillis().coerceAtLeast(0L)
    }
}
