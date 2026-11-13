package com.scrollguard.core.data.diagnostic

import com.scrollguard.core.domain.model.DiagnosticDetectorEvent
import java.util.ArrayDeque
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Thread-safe in-memory circular ring buffer for storing recent diagnostic detector events.
 *
 * ZERO-PII GUARANTEE:
 * Holds only strongly-typed [DiagnosticDetectorEvent] structures containing structural metadata,
 * enum states, and confidence scores. No raw text or PII is ever buffered.
 *
 * @param capacity Maximum number of events retained before oldest events are evicted (default 50).
 */
@Singleton
class DiagnosticEventRingBuffer(
    val capacity: Int = DEFAULT_CAPACITY
) {
    @Inject
    constructor() : this(DEFAULT_CAPACITY)

    init {
        require(capacity > 0) { "Capacity must be positive, but was: $capacity" }
    }

    private val lock = Any()
    private val buffer = ArrayDeque<DiagnosticDetectorEvent>(capacity)

    /**
     * Appends a new [DiagnosticDetectorEvent]. If the buffer is at capacity, the oldest event is evicted.
     */
    fun record(event: DiagnosticDetectorEvent) {
        synchronized(lock) {
            if (buffer.size >= capacity) {
                buffer.pollFirst()
            }
            buffer.addLast(event)
        }
    }

    /**
     * Returns a snapshot of the current events in chronological order (oldest to newest).
     */
    fun getEvents(): List<DiagnosticDetectorEvent> {
        synchronized(lock) {
            return buffer.toList()
        }
    }

    /**
     * Clears all recorded events from the buffer.
     */
    fun clear() {
        synchronized(lock) {
            buffer.clear()
        }
    }

    /**
     * Returns the current number of events stored in the buffer.
     */
    fun size(): Int {
        synchronized(lock) {
            return buffer.size
        }
    }

    companion object {
        const val DEFAULT_CAPACITY = 50
    }
}
