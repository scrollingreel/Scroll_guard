package com.scrollguard.core.domain.accessibility

import com.scrollguard.core.domain.model.ShortVideoApp

/**
 * Decoupled event consumer contract for validated short-video accessibility transitions.
 *
 * Implemented by future Phase 5 detectors and Phase 6 presentation controllers,
 * isolating event routing from detection heuristics and overlay presentation.
 */
interface ShortVideoEventConsumer {
    /**
     * Called when a validated accessibility event occurs within a supported short-video package.
     *
     * @param app Target platform (Instagram, YouTube, Facebook).
     * @param eventType Accessibility event type (e.g. TYPE_WINDOW_CONTENT_CHANGED).
     * @param timestamp System epoch timestamp of the event.
     */
    fun onShortVideoEvent(app: ShortVideoApp, eventType: Int, timestamp: Long)
}
