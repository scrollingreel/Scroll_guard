package com.scrollguard.android.accessibility

import android.view.accessibility.AccessibilityEvent
import com.scrollguard.android.detector.ShortVideoDetectionPipeline
import com.scrollguard.core.domain.accessibility.ShortVideoEventConsumer
import com.scrollguard.core.domain.model.DetectionResult
import com.scrollguard.core.domain.model.NodeStructureEvidence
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
     * Inspects and routes an incoming accessibility event with optional extracted [evidence].
     */
    fun onAccessibilityEvent(
        event: AccessibilityEvent?,
        evidence: NodeStructureEvidence? = null
    ): DetectionResult? {
        if (event == null) return null

        val packageName = try {
            event.packageName?.toString()
        } catch (_: Exception) {
            null
        } ?: return null

        val app = ShortVideoApp.fromPackageName(packageName) ?: return null

        val eventType = event.eventType
        if (eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED &&
            eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
        ) {
            return null
        }

        PrivacySafeLogger.logEvent(app, eventType, event.eventTime)
        return try {
            val currentConsumer = consumer
            if (currentConsumer is ShortVideoDetectionPipeline) {
                currentConsumer.onEvent(app, eventType, event.eventTime, evidence)
            } else {
                currentConsumer?.onShortVideoEvent(app, eventType, event.eventTime)
                null
            }
        } catch (e: Exception) {
            PrivacySafeLogger.logDiagnostic("Error in event consumer: ${PrivacySafeLogger.safeExceptionTag(e)}")
            null
        }
    }
}
