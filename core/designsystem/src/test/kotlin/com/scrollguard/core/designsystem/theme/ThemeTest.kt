package com.scrollguard.core.designsystem.theme

import com.scrollguard.core.designsystem.overlay.CounterPillState
import com.scrollguard.core.designsystem.overlay.PillUrgency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying design system tokens, contrast properties, and state logic.
 */
class ThemeTest {

    @Test
    fun darkScrollGuardColors_instantiatesValidTokens() {
        val colors = darkScrollGuardColors()
        assertNotNull(colors)
        assertTrue("Theme must default to dark-first mode", colors.isDark)
        assertNotNull(colors.background)
        assertNotNull(colors.surface)
        assertNotNull(colors.primary)
        assertNotNull(colors.pillBackground)
    }

    @Test
    fun floatingCounterPill_backgroundHasHighOpacityOverVideo() {
        // PillBackground is defined as Color(0xF00F172A), where alpha is 0xF0 / 255.0f ~= 0.941f (94%)
        // High opacity (>= 0.90f) is mathematically required to ensure contrast over arbitrary video content.
        val alpha = PillBackground.alpha
        assertTrue(
            "Pill background alpha ($alpha) must be >= 0.90f to guarantee contrast over video frames",
            alpha >= 0.90f
        )
    }

    @Test
    fun pillUrgency_calculatesThresholdsCorrectly() {
        // Normal state: < 80% quota
        assertEquals(PillUrgency.Normal, CounterPillState.calculateUrgency(current = 0, limit = 100))
        assertEquals(PillUrgency.Normal, CounterPillState.calculateUrgency(current = 50, limit = 100))
        assertEquals(PillUrgency.Normal, CounterPillState.calculateUrgency(current = 79, limit = 100))

        // Warning state: 80% <= quota < 100%
        assertEquals(PillUrgency.Warning, CounterPillState.calculateUrgency(current = 80, limit = 100))
        assertEquals(PillUrgency.Warning, CounterPillState.calculateUrgency(current = 99, limit = 100))

        // Exceeded state: >= 100% quota
        assertEquals(PillUrgency.Exceeded, CounterPillState.calculateUrgency(current = 100, limit = 100))
        assertEquals(PillUrgency.Exceeded, CounterPillState.calculateUrgency(current = 150, limit = 100))

        // Edge case: zero or negative limit
        assertEquals(PillUrgency.Normal, CounterPillState.calculateUrgency(current = 5, limit = 0))
        assertEquals(PillUrgency.Normal, CounterPillState.calculateUrgency(current = 5, limit = -10))
    }

    @Test
    fun counterPillState_formattedTextAndProgressRatio() {
        val state = CounterPillState(currentCount = 45, dailyLimit = 100, appName = "Instagram")
        assertEquals("45 / 100", state.formattedText)
        assertEquals(0.45f, state.progressRatio, 0.001f)
        assertEquals(false, state.isLimitExceeded)
        assertEquals(PillUrgency.Normal, state.urgency)

        val exceededState = CounterPillState(currentCount = 105, dailyLimit = 100, appName = "YouTube")
        assertEquals(true, exceededState.isLimitExceeded)
        assertEquals(PillUrgency.Exceeded, exceededState.urgency)
    }
}
