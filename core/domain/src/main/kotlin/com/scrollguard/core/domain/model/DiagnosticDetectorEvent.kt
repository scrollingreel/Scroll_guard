package com.scrollguard.core.domain.model

/**
 * Ephemeral telemetry event recorded for Diagnostic Developer Mode (REQ-17).
 *
 * ZERO-PII GUARANTEE:
 * Contains strictly structural identifiers, timestamps, confidence scores, and enum values.
 * Absolutely ZERO text, captions, comments, usernames, or URLs are ever recorded.
 */
data class DiagnosticDetectorEvent(
    val app: ShortVideoApp,
    val timestamp: Long,
    val eventType: Int,
    val state: String,
    val confidenceScore: Float,
    val outcome: String,
    val reasonCode: String,
    val matchedContainerId: String? = null
)
