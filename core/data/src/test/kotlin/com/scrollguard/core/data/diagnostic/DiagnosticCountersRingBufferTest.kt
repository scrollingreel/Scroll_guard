package com.scrollguard.core.data.diagnostic

import com.scrollguard.core.domain.model.DiagnosticDetectorEvent
import com.scrollguard.core.domain.model.DiagnosticPipelineCounters
import com.scrollguard.core.domain.model.ShortVideoApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticCountersRingBufferTest {

    @Test
    fun diagnosticsDisabled_ignoresCounterMutations() {
        val buffer = DiagnosticEventRingBuffer(capacity = 50)
        buffer.setDiagnosticsEnabled(false)

        buffer.recordAccessibilityEvent(eventType = 2048, isTargetPackage = true, rootObtained = true)
        buffer.recordExtractionMetrics(nodesInspected = 42, structuralFieldsPopulated = 18, scrollableNodesFound = 3)
        buffer.recordEvaluationMetrics(
            outcome = "Unknown",
            confidenceScore = 0.0f,
            resourceIdsMatched = 0,
            classNamesMatched = 0,
            zeroConfidenceReason = "Ignored while disabled"
        )
        buffer.recordZeroConfidenceReason("Should not be recorded")

        assertEquals(DiagnosticPipelineCounters(), buffer.counters.value)
    }

    @Test
    fun diagnosticsEnabled_tracksPipelineStageCountersAndReasons() {
        val buffer = DiagnosticEventRingBuffer(capacity = 50)
        buffer.setDiagnosticsEnabled(true)

        buffer.recordAccessibilityEvent(eventType = 2048, isTargetPackage = true, rootObtained = true)
        buffer.recordAccessibilityEvent(eventType = 32, isTargetPackage = false, rootObtained = false)
        buffer.recordExtractionMetrics(nodesInspected = 120, structuralFieldsPopulated = 85, scrollableNodesFound = 4)
        buffer.recordEvaluationMetrics(
            outcome = "Confirmed",
            confidenceScore = 1.0f,
            resourceIdsMatched = 3,
            classNamesMatched = 2,
            zeroConfidenceReason = null
        )
        buffer.recordEvaluationMetrics(
            outcome = "Unknown",
            confidenceScore = 0.0f,
            resourceIdsMatched = 0,
            classNamesMatched = 1,
            zeroConfidenceReason = "Missing container ID"
        )
        buffer.recordEvaluationMetrics(
            outcome = "Ignored",
            confidenceScore = 0.0f,
            resourceIdsMatched = 1,
            classNamesMatched = 0,
            zeroConfidenceReason = "Feed active"
        )
        buffer.recordEvaluationMetrics(
            outcome = "Evaluating",
            confidenceScore = 0.0f,
            resourceIdsMatched = 0,
            classNamesMatched = 0,
            zeroConfidenceReason = "Missing container ID"
        )

        val counters = buffer.counters.value
        assertEquals(2L, counters.accessibilityEventsReceived)
        assertEquals(1L, counters.targetPackageEventsReceived)
        assertEquals(1L, counters.eventTypesReceived[2048])
        assertEquals(1L, counters.eventTypesReceived[32])
        assertEquals(1L, counters.rootNodesObtained)
        assertEquals(1L, counters.rootNullCount)
        assertEquals(120L, counters.nodesInspected)
        assertEquals(85L, counters.structuralFieldsPopulated)
        assertEquals(4L, counters.scrollableNodesFound)
        assertEquals(4L, counters.detectorEvaluations)
        assertEquals(4L, counters.resourceIdsMatched)
        assertEquals(3L, counters.classNamesMatched)
        assertEquals(1L, counters.confirmedCount)
        assertEquals(1L, counters.unknownCount)
        assertEquals(1L, counters.ignoredCount)
        assertEquals(1L, counters.evaluatingCount)
        assertEquals("Missing container ID", counters.lastZeroConfidenceReason)
        assertEquals(2L, counters.zeroConfidenceReasons["Missing container ID"])
        assertEquals(1L, counters.zeroConfidenceReasons["Feed active"])
    }

    @Test
    fun clearCountersPreservesBufferedEventsWhileClearResetsBoth() {
        val buffer = DiagnosticEventRingBuffer(capacity = 5)
        buffer.setDiagnosticsEnabled(true)

        buffer.recordAccessibilityEvent(eventType = 32, isTargetPackage = true, rootObtained = true)
        buffer.record(
            DiagnosticDetectorEvent(
                app = ShortVideoApp.YOUTUBE,
                timestamp = 1000L,
                eventType = 32,
                state = "InShortMode",
                confidenceScore = 1.0f,
                outcome = "Confirmed",
                reasonCode = "REEL_TRANSITION",
                nodesInspected = 50,
                structuralFieldsPopulated = 25,
                resourceIdsMatched = 2,
                classNamesMatched = 1,
                scrollableNodesFound = 1
            )
        )

        assertEquals(1, buffer.eventsFlow.value.size)
        assertEquals(1L, buffer.counters.value.accessibilityEventsReceived)

        buffer.clearCounters()
        assertEquals(0L, buffer.counters.value.accessibilityEventsReceived)
        assertEquals(1, buffer.eventsFlow.value.size)

        buffer.clear()
        assertTrue(buffer.eventsFlow.value.isEmpty())
        assertEquals(0L, buffer.counters.value.accessibilityEventsReceived)
        assertNull(buffer.counters.value.lastZeroConfidenceReason)
    }
}
