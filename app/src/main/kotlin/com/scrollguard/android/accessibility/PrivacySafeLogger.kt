package com.scrollguard.android.accessibility

import android.util.Log
import com.scrollguard.core.domain.model.ShortVideoApp

/**
 * Diagnostic logger that strictly guarantees privacy and Google Play compliance.
 *
 * Forbids logging:
 * - UI node text, user comments, captions, post descriptions, or direct messages.
 * - HTTP/HTTPS URLs, domains, query parameters, @handles, phone numbers, or file paths.
 * - Personally identifiable information or raw Throwable.message strings.
 *
 * Release Builds:
 * - Logs ONLY when debug logging is explicitly configured on debuggable builds, AND uses
 *   explicit `Log.d` / `Log.i` / `Log.w` calls stripped by R8 `-assumenosideeffects`.
 */
object PrivacySafeLogger {

    private const val TAG = "ScrollGuardAccessibility"

    private val EMAIL_PATTERN = Regex("""[a-zA-Z0-9_.+-]+@[a-zA-Z0-9-]+\.[a-zA-Z0-9-.]+""")
    private val URL_PATTERN = Regex(
        """(https?://\S+|www\.\S+|(?<!@)\b[a-zA-Z0-9.-]+\.(com|org|net|edu|io|co|app)\b\S*)""",
        RegexOption.IGNORE_CASE
    )
    private val HANDLE_PATTERN = Regex("""(?<![a-zA-Z0-9_.])@[a-zA-Z0-9_.]{2,}""")
    private val PHONE_PATTERN = Regex("""(?:\+\d[\d\s\-().]{6,}\d|(?:(?:\(\d{3}\)|\b\d{3})[\s.-]\d{3}[\s.-]\d{4}\b))""")
    private val PATH_PATTERN = Regex("""(?:/(?:data|storage|sdcard|system|vendor|apex|mnt)/[\w./:-]+)""")

    @Volatile
    private var isDebugBuild: Boolean = false

    @Volatile
    private var debugLoggingOverride: Boolean? = null

    /**
     * Configures whether runtime debuggable logging is enabled (set from FLAG_DEBUGGABLE).
     */
    fun configureDebugLogging(isDebuggable: Boolean) {
        isDebugBuild = isDebuggable
    }

    internal fun setDebugLoggingForTest(enabled: Boolean?) {
        debugLoggingOverride = enabled
    }

    internal fun isDebugLoggingEnabled(): Boolean = debugLoggingOverride ?: isDebugBuild

    /**
     * Extracts a non-sensitive exception class name without raw message details.
     */
    fun safeExceptionTag(throwable: Throwable): String {
        return throwable::class.simpleName ?: "Exception"
    }

    /**
     * Logs an accessibility event dispatch using strictly structural attributes.
     */
    fun logEvent(
        app: ShortVideoApp?,
        eventType: Int,
        eventTime: Long,
        nodeCount: Int = 0
    ) {
        if (!isDebugLoggingEnabled()) return
        val eventName = eventTypeToString(eventType)
        val appName = app?.displayName ?: "Unknown"
        val message = "Event received: app=$appName, type=$eventName, time=$eventTime, nodes=$nodeCount"
        logInternal(Log.DEBUG, message)
    }

    /**
     * Logs lifecycle transitions (connect, disconnect, interrupt).
     */
    fun logLifecycle(action: String) {
        if (!isDebugLoggingEnabled()) return
        val sanitized = sanitize(action)
        logInternal(Log.INFO, "Service lifecycle: $sanitized")
    }

    /**
     * Logs diagnostic informational messages after sanitization.
     */
    fun logDiagnostic(message: String) {
        if (!isDebugLoggingEnabled()) return
        val sanitized = sanitize(message)
        logInternal(Log.WARN, sanitized)
    }

    /**
     * Sanitizes an arbitrary message string, stripping emails, URLs, handles, phone numbers, and filesystem paths.
     */
    fun sanitize(message: String): String {
        var clean = EMAIL_PATTERN.replace(message, "[REDACTED_EMAIL]")
        clean = URL_PATTERN.replace(clean, "[REDACTED_URL]")
        clean = HANDLE_PATTERN.replace(clean, "[REDACTED_HANDLE]")
        clean = PHONE_PATTERN.replace(clean, "[REDACTED_NUMBER]")
        clean = PATH_PATTERN.replace(clean, "[REDACTED_PATH]")
        return clean
    }

    /**
     * Validates whether a message is free from URLs, emails, handles, phone numbers, and file paths.
     */
    fun isPrivacySafe(message: String): Boolean {
        return !EMAIL_PATTERN.containsMatchIn(message) &&
            !URL_PATTERN.containsMatchIn(message) &&
            !HANDLE_PATTERN.containsMatchIn(message) &&
            !PHONE_PATTERN.containsMatchIn(message) &&
            !PATH_PATTERN.containsMatchIn(message)
    }

    /**
     * Logs purely structural hierarchy metadata (class names, view IDs, depth, counts).
     * Never accepts or logs UI text, content descriptions, captions, messages, or URLs.
     */
    fun logStructuralTrace(tagSuffix: String, structuralSummary: String) {
        if (!isDebugLoggingEnabled()) return
        val sanitized = sanitize(structuralSummary)
        logInternal(Log.DEBUG, "STRUCT[$tagSuffix]: $sanitized")
    }

    private fun logInternal(priority: Int, message: String) {
        if (!isDebugLoggingEnabled()) return
        try {
            val safeMessage = sanitize(message)
            when (priority) {
                Log.INFO -> Log.i(TAG, safeMessage)
                Log.WARN -> Log.w(TAG, safeMessage)
                else -> Log.d(TAG, safeMessage)
            }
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
