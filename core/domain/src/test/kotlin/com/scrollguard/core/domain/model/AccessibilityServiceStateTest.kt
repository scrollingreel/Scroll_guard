package com.scrollguard.core.domain.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccessibilityServiceStateTest {

    @Test
    fun isOperational_returnsTrueOnlyWhenConnected() {
        assertTrue(AccessibilityServiceState.Connected.isOperational)
        assertFalse(AccessibilityServiceState.ConsentPending.isOperational)
        assertFalse(AccessibilityServiceState.DisabledInSettings.isOperational)
        assertFalse(AccessibilityServiceState.Disconnected.isOperational)
    }
}
