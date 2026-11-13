package com.scrollguard.android.accessibility

import android.view.accessibility.AccessibilityEvent
import com.scrollguard.core.domain.accessibility.ShortVideoEventConsumer
import com.scrollguard.core.domain.model.ShortVideoApp
import javax.inject.Inject
import javax.inject.Singleton

/**
 * High-performance, package-filtered event router for incoming accessibility events.
 *
 * ROUTING GUARANTEES:
 * - Only events originating from supported [ShortVideoApp] packages
 *   (Instagram, YouTube, Facebook) are processed.
 * - Events from any other package (e.g. Chrome, WhatsApp, System UI) are dropped silently
 *   with zero side effects.
 * - Filters for relevant structural window transitions: [AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED]
 *   and [AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED].
 * - Handles null, malformed, or stale events gracefully without throwing exceptions.
 */
@Singleton
class AccessibilityEventRouter @Inject constructor(
    initialConsumer: ShortVideoEventConsumer
) {
    private var consumer: ShortVideoEventConsumer? = initialConsumer

    /**
     * Secondary constructor for tests or callers that do not supply an initial consumer.
     */
    constructor() : this(object : ShortVideoEventConsumer {
        override fun onShortVideoEvent(app: ShortVideoApp, eventType: Int, eventTime: Long) {}
    })

    /**
     * Updates or binds a [ShortVideoEventConsumer] (e.g. Phase 5 detector engine).
     */
    fun setConsumer(consumer: ShortVideoEventConsumer?) {
        this.consumer = consumer
    }

    /**
     * Inspects and routes an incoming accessibility event.
     */
    fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        val packageName = try {
            event.packageName?.toString()
        } catch (_: Exception) {
            null
        } ?: return

        val app = ShortVideoApp.fromPackageName(packageName) ?: return

        val eventType = event.eventType
        if (eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED &&
            eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
        ) {
            return
        }

        PrivacySafeLogger.logEvent(app, eventType, event.eventTime)
        try {
            consumer?.onShortVideoEvent(app, eventType, event.eventTime)
        } catch (e: Exception) {
            PrivacySafeLogger.logDiagnostic("Error in event consumer: ${e.message}")
        }
    }
}
