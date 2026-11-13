package com.scrollguard.core.data.diagnostic

import com.scrollguard.core.domain.model.DiagnosticDetectorEvent
import com.scrollguard.core.domain.model.ShortVideoApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class DiagnosticEventRingBufferTest {

    @Test
    fun recordsAndRetrievesEventsInFifoOrder() {
        val buffer = DiagnosticEventRingBuffer(capacity = 3)
        val event1 = createTestEvent("event1", 1000L)
        val event2 = createTestEvent("event2", 2000L)

        buffer.record(event1)
        buffer.record(event2)

        val events = buffer.getEvents()
        assertEquals(2, events.size)
        assertEquals("event1", events[0].reasonCode)
        assertEquals("event2", events[1].reasonCode)
    }

    @Test
    fun evictsOldestEventWhenCapacityExceeded() {
        val buffer = DiagnosticEventRingBuffer(capacity = 3)
        val e1 = createTestEvent("e1", 1000L)
        val e2 = createTestEvent("e2", 2000L)
        val e3 = createTestEvent("e3", 3000L)
        val e4 = createTestEvent("e4", 4000L)

        buffer.record(e1)
        buffer.record(e2)
        buffer.record(e3)
        buffer.record(e4)

        val events = buffer.getEvents()
        assertEquals(3, events.size)
        assertEquals(3, buffer.size())
        assertEquals("e2", events[0].reasonCode)
        assertEquals("e3", events[1].reasonCode)
        assertEquals("e4", events[2].reasonCode)
    }

    @Test
    fun clearEmptiesBuffer() {
        val buffer = DiagnosticEventRingBuffer(capacity = 10)
        buffer.record(createTestEvent("e1", 1000L))
        buffer.record(createTestEvent("e2", 2000L))

        assertEquals(2, buffer.size())
        buffer.clear()
        assertEquals(0, buffer.size())
        assertTrue(buffer.getEvents().isEmpty())
    }

    @Test
    fun concurrentRecordingIsThreadSafe() {
        val capacity = 50
        val buffer = DiagnosticEventRingBuffer(capacity = capacity)
        val threadCount = 10
        val eventsPerThread = 50
        val executor = Executors.newFixedThreadPool(threadCount)

        for (t in 0 until threadCount) {
            executor.submit {
                for (i in 0 until eventsPerThread) {
                    buffer.record(createTestEvent("t${t}_e$i", System.currentTimeMillis()))
                }
            }
        }

        executor.shutdown()
        assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS))

        // Total recorded was 500, but buffer must strictly clamp to capacity (50)
        assertEquals(capacity, buffer.size())
        assertEquals(capacity, buffer.getEvents().size)
    }

    private fun createTestEvent(reason: String, timestamp: Long): DiagnosticDetectorEvent {
        return DiagnosticDetectorEvent(
            app = ShortVideoApp.INSTAGRAM,
            timestamp = timestamp,
            eventType = 32, // TYPE_WINDOW_STATE_CHANGED
            state = "InShortMode",
            confidenceScore = 0.85f,
            outcome = "Confirmed",
            reasonCode = reason,
            matchedContainerId = "clips_viewer"
        )
    }
}
