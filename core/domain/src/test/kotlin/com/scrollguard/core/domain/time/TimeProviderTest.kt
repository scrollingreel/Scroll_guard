package com.scrollguard.core.domain.time

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

/**
 * Pure JVM unit tests validating timezone handling, date key generation,
 * and midnight duration arithmetic in [TimeProvider].
 */
class TimeProviderTest {

    private val timeProvider = SystemTimeProvider()

    @Test
    fun dateKeyFor_generatesCorrectDateKeyAcrossTimezones() {
        // 2026-10-12 23:30:00 UTC
        val instantUtcLate = Instant.parse("2026-10-12T23:30:00Z").toEpochMilli()

        // In UTC: still Oct 12
        assertEquals("2026-10-12", timeProvider.dateKeyFor(instantUtcLate, ZoneId.of("UTC")))

        // In Tokyo (UTC+9, 08:30 next morning): Oct 13
        assertEquals("2026-10-13", timeProvider.dateKeyFor(instantUtcLate, ZoneId.of("Asia/Tokyo")))

        // In Honolulu (UTC-10, 13:30 afternoon): Oct 12
        assertEquals("2026-10-12", timeProvider.dateKeyFor(instantUtcLate, ZoneId.of("Pacific/Honolulu")))

        // 2026-10-12 01:30:00 UTC
        val instantUtcEarly = Instant.parse("2026-10-12T01:30:00Z").toEpochMilli()

        // In UTC: Oct 12
        assertEquals("2026-10-12", timeProvider.dateKeyFor(instantUtcEarly, ZoneId.of("UTC")))

        // In Honolulu (UTC-10, 15:30 previous afternoon): Oct 11!
        assertEquals("2026-10-11", timeProvider.dateKeyFor(instantUtcEarly, ZoneId.of("Pacific/Honolulu")))
    }

    @Test
    fun dateKeyFor_handlesMidnightBoundaryPrecision() {
        val utcZone = ZoneId.of("UTC")
        // One millisecond before midnight
        val beforeMidnight = Instant.parse("2026-10-12T23:59:59.999Z").toEpochMilli()
        assertEquals("2026-10-12", timeProvider.dateKeyFor(beforeMidnight, utcZone))

        // Exactly at midnight
        val atMidnight = Instant.parse("2026-10-13T00:00:00.000Z").toEpochMilli()
        assertEquals("2026-10-13", timeProvider.dateKeyFor(atMidnight, utcZone))
    }

    @Test
    fun dateKeyFor_handlesLeapYearAndMonthBoundaries() {
        val utcZone = ZoneId.of("UTC")

        // Leap day 2024
        val leapDay = Instant.parse("2024-02-29T12:00:00Z").toEpochMilli()
        assertEquals("2024-02-29", timeProvider.dateKeyFor(leapDay, utcZone))

        // Non-leap year 2026: Feb 28 to March 1
        val feb28 = Instant.parse("2026-02-28T23:59:59Z").toEpochMilli()
        val mar1 = Instant.parse("2026-03-01T00:00:01Z").toEpochMilli()
        assertEquals("2026-02-28", timeProvider.dateKeyFor(feb28, utcZone))
        assertEquals("2026-03-01", timeProvider.dateKeyFor(mar1, utcZone))
    }

    @Test
    fun millisUntilNextMidnight_returnsPositiveWithin24Hours() {
        val millis = timeProvider.millisUntilNextMidnight()
        assertTrue("Remaining millis must be positive: $millis", millis > 0)
        assertTrue("Remaining millis cannot exceed 24 hours (86,400,000): $millis", millis <= 24 * 3600 * 1000L)
    }

    @Test
    fun currentDateKey_matchesCurrentTimeAndZone() {
        val expected = timeProvider.dateKeyFor(timeProvider.currentTimeMillis(), timeProvider.currentZoneId())
        assertEquals(expected, timeProvider.currentDateKey())
    }
}
