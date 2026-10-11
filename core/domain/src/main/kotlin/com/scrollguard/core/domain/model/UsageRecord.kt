package com.scrollguard.core.domain.model

/**
 * Immutable canonical record of a confirmed short-video view event.
 *
 * Preserves both:
 * 1. [timestamp]: Exact UTC epoch millisecond when the event occurred.
 * 2. [dateKey]: Local calendar day bucket (e.g. "YYYY-MM-DD") assigned at the time of recording.
 *
 * Strict Privacy Constraint: Contains zero video identifiers, titles, captions,
 * creator handles, audio signatures, URLs, comments, or OCR text.
 */
data class UsageRecord(
    val id: Long = 0L,
    val eventId: String,
    val app: ShortVideoApp,
    val timestamp: Long,
    val dateKey: String
)
