package com.scrollguard.core.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DetectionResultTest {

    @Test
    fun confirmedResultPreservesMetadataAndApp() {
        val result = DetectionResult.Confirmed(
            app = ShortVideoApp.INSTAGRAM,
            eventId = "ig_session123_hash456",
            confidence = DetectionConfidence(0.85f),
            timestamp = 1700000000L
        )

        assertEquals(ShortVideoApp.INSTAGRAM, result.app)
        assertEquals("ig_session123_hash456", result.eventId)
        assertEquals(0.85f, result.confidence.score, 0.0001f)
        assertEquals(1700000000L, result.timestamp)
    }

    @Test
    fun unknownResultUsedForAmbiguousOrConflictingSignals() {
        val unknown = DetectionResult.Unknown(
            app = ShortVideoApp.YOUTUBE,
            confidence = DetectionConfidence(0.50f),
            reason = "Conflicting container and engagement panel"
        )

        assertEquals(ShortVideoApp.YOUTUBE, unknown.app)
        assertEquals(0.50f, unknown.confidence.score, 0.0001f)
        assertFalse(unknown.confidence.isConfident())
    }

    @Test
    fun ignoredResultUsedForExplicitExclusions() {
        val ignored = DetectionResult.Ignored(
            app = ShortVideoApp.FACEBOOK,
            reason = "Comments flyout open"
        )

        assertEquals(ShortVideoApp.FACEBOOK, ignored.app)
        assertEquals("Comments flyout open", ignored.reason)
    }

    @Test
    fun diagnosticDetectorEventContainsZeroPiiFields() {
        val fields = DiagnosticDetectorEvent::class.java.declaredFields.map { it.name }

        assertFalse("Diagnostic event must not contain text field", fields.contains("text"))
        assertFalse("Diagnostic event must not contain caption field", fields.contains("caption"))
        assertFalse("Diagnostic event must not contain comment field", fields.contains("comment"))
        assertFalse("Diagnostic event must not contain url field", fields.contains("url"))
        assertFalse("Diagnostic event must not contain username field", fields.contains("username"))
        assertTrue("Diagnostic event must contain app", fields.contains("app"))
        assertTrue("Diagnostic event must contain confidenceScore", fields.contains("confidenceScore"))
    }
}
