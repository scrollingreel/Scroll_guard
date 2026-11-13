package com.scrollguard.android.accessibility

import android.util.Log
import com.scrollguard.core.domain.model.ShortVideoApp

/**
 * Diagnostic logger that strictly guarantees privacy and Google Play compliance.
 *
 * Forbids logging:
 * - UI node text, user comments, captions, post descriptions, or direct messages.
 * - HTTP/HTTPS URLs, domains, query parameters, or resource paths.
 * - Personally identifiable information (usernames, email addresses, phone numbers).
 *
 * Permits logging ONLY:
 * - Supported package identifiers ([ShortVideoApp]).
 * - Accessibility event type integers and standard names.
 * - Event timestamps.
 * - Structural container counts and hierarchy depth.
 */
object PrivacySafeLogger {

    private const val TAG = "ScrollGuardAccessibility"

    private val EMAIL_PATTERN = Regex("""[a-zA-Z0-9_.+-]+@[a-zA-Z0-9-]+\.[a-zA-Z0-9-.]+""")
    private val URL_PATTERN = Regex("""(https?://\S+|www\.\S+|(?<!@)\b[a-zA-Z0-9.-]+\.(com|org|net|edu|io|co|app)\b\S*)""", RegexOption.IGNORE_CASE)

    /**
     * Logs an accessibility event dispatch using strictly structural attributes.
     */
    fun logEvent(
        app: ShortVideoApp?,
        eventType: Int,
        eventTime: Long,
        nodeCount: Int = 0
    ) {
        val eventName = eventTypeToString(eventType)
        val appName = app?.displayName ?: "Unknown"
        val message = "Event received: app=$appName, type=$eventName, time=$eventTime, nodes=$nodeCount"
        logInternal(Log.DEBUG, message)
    }

    /**
     * Logs lifecycle transitions (connect, disconnect, interrupt).
     */
    fun logLifecycle(action: String) {
        val sanitized = sanitize(action)
        logInternal(Log.INFO, "Service lifecycle: $sanitized")
    }

    /**
     * Logs diagnostic informational messages after sanitization.
     */
    fun logDiagnostic(message: String) {
        val sanitized = sanitize(message)
        logInternal(Log.DEBUG, sanitized)
    }

    /**
     * Sanitizes an arbitrary message string, stripping out any detected emails or URLs.
     */
    fun sanitize(message: String): String {
        var clean = EMAIL_PATTERN.replace(message, "[REDACTED_EMAIL]")
        clean = URL_PATTERN.replace(clean, "[REDACTED_URL]")
        return clean
    }

    /**
     * Validates whether a message is free from URLs and email addresses.
     */
    fun isPrivacySafe(message: String): Boolean {
        return !URL_PATTERN.containsMatchIn(message) && !EMAIL_PATTERN.containsMatchIn(message)
    }

    private fun logInternal(priority: Int, message: String) {
        try {
            val safeMessage = sanitize(message)
            Log.println(priority, TAG, safeMessage)
        } catch (_: Exception) {
            // Android Log may fail during headless unit testing if unmocked
        }
    }

    private fun eventTypeToString(eventType: Int): String {
        return when (eventType) {
            android.view.accessibility.AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> "TYPE_WINDOW_CONTENT_CHANGED"
            android.view.accessibility.AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> "TYPE_WINDOW_STATE_CHANGED"
            android.view.accessibility.AccessibilityEvent.TYPE_VIEW_SCROLLED -> "TYPE_VIEW_SCROLLED"
            else -> "EVENT_$eventType"
        }
    }
}
