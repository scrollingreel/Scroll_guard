package com.scrollguard.android.accessibility

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivacySafeLoggerTest {

    @Test
    fun sanitizeRedactsHttpAndHttpsUrls() {
        val input = "Navigated to https://instagram.com/reels/123456 with query param"
        val sanitized = PrivacySafeLogger.sanitize(input)

        assertFalse(sanitized.contains("https://instagram.com/reels/123456"))
        assertTrue(sanitized.contains("[REDACTED_URL]"))
    }

    @Test
    fun sanitizeRedactsEmailAddresses() {
        val input = "User account contact@example.com logged in"
        val sanitized = PrivacySafeLogger.sanitize(input)

        assertFalse(sanitized.contains("contact@example.com"))
        assertTrue(sanitized.contains("[REDACTED_EMAIL]"))
    }

    @Test
    fun isPrivacySafeRejectsStringsWithUrlsOrEmails() {
        assertFalse(PrivacySafeLogger.isPrivacySafe("See https://youtube.com/shorts"))
        assertFalse(PrivacySafeLogger.isPrivacySafe("Email test@scrollguard.app"))
        assertTrue(PrivacySafeLogger.isPrivacySafe("Service connected: nodes=4, type=TYPE_WINDOW_CONTENT_CHANGED"))
    }
}
