package com.scrollguard.core.data.testutil

import com.scrollguard.core.domain.time.TimeProvider
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Deterministic, controllable [TimeProvider] for unit and integration testing in :core:data.
 *
 * Allows programmatic manipulation of current time, timezone, advancing by
 * seconds/minutes/hours/days, and precise simulation of midnight crossings.
 */
class TestTimeProvider(
    private var currentTime: Long = Instant.parse("2026-10-12T00:00:00Z").toEpochMilli(),
    private var zoneId: ZoneId = ZoneId.of("UTC")
) : TimeProvider {

    override fun currentTimeMillis(): Long = currentTime

    override fun currentZoneId(): ZoneId = zoneId

    override fun currentDateKey(): String = dateKeyFor(currentTime, zoneId)

    override fun dateKeyFor(epochMillis: Long, zoneId: ZoneId): String {
        val instant = Instant.ofEpochMilli(epochMillis)
        val localDate = LocalDate.ofInstant(instant, zoneId)
        return localDate.format(DateTimeFormatter.ISO_LOCAL_DATE)
    }

    override fun millisUntilNextMidnight(): Long {
        val now = Instant.ofEpochMilli(currentTime)
        val nextMidnight = LocalDate.ofInstant(now, zoneId)
            .plusDays(1)
            .atStartOfDay(zoneId)
            .toInstant()

        return Duration.between(now, nextMidnight).toMillis().coerceAtLeast(0L)
    }

    fun setTime(epochMillis: Long) {
        currentTime = epochMillis
    }

    fun setTime(isoInstantString: String) {
        currentTime = Instant.parse(isoInstantString).toEpochMilli()
    }

    fun setZoneId(newZoneId: ZoneId) {
        zoneId = newZoneId
    }

    fun advanceMillis(millis: Long) {
        currentTime += millis
    }

    fun advanceSeconds(seconds: Long) {
        advanceMillis(seconds * 1000L)
    }

    fun advanceMinutes(minutes: Long) {
        advanceSeconds(minutes * 60L)
    }

    fun advanceHours(hours: Long) {
        advanceMinutes(hours * 60L)
    }

    fun advanceDays(days: Long) {
        advanceHours(days * 24L)
    }
}
