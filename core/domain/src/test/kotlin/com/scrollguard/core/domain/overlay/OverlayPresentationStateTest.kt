package com.scrollguard.core.domain.overlay

import com.scrollguard.core.domain.model.ShortVideoApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OverlayPresentationStateTest {

    @Test
    fun hiddenStateEquality() {
        val state1: OverlayPresentationState = OverlayPresentationState.Hidden
        val state2: OverlayPresentationState = OverlayPresentationState.Hidden
        assertEquals(state1, state2)
    }

    @Test
    fun pillStateCalculatesRemainingAndProgressRatio() {
        val pill = OverlayPresentationState.Pill(
            app = ShortVideoApp.INSTAGRAM,
            currentCount = 7,
            dailyLimit = 10,
            isBlocked = false
        )

        assertEquals(ShortVideoApp.INSTAGRAM, pill.app)
        assertEquals(7, pill.currentCount)
        assertEquals(10, pill.dailyLimit)
        assertEquals(3, pill.remainingCount)
        assertEquals(0.70f, pill.progressRatio, 0.001f)
        assertFalse(pill.isBlocked)
    }

    @Test
    fun pillStateHandlesExceededLimit() {
        val pill = OverlayPresentationState.Pill(
            app = ShortVideoApp.YOUTUBE,
            currentCount = 15,
            dailyLimit = 10,
            isBlocked = true
        )

        assertEquals(0, pill.remainingCount)
        assertEquals(1.5f, pill.progressRatio, 0.001f)
        assertTrue(pill.isBlocked)
    }

    @Test
    fun pillStateHandlesZeroLimitSafely() {
        val pill = OverlayPresentationState.Pill(
            app = ShortVideoApp.FACEBOOK,
            currentCount = 0,
            dailyLimit = 0
        )

        assertEquals(0, pill.remainingCount)
        assertEquals(0.0f, pill.progressRatio, 0.001f)
    }

    @Test
    fun interventionStateDistinguishesGlobalAndPerApp() {
        val appIntervention = OverlayPresentationState.Intervention(
            app = ShortVideoApp.INSTAGRAM,
            currentCount = 10,
            dailyLimit = 10,
            isGlobal = false
        )
        assertFalse(appIntervention.isGlobal)

        val globalIntervention = OverlayPresentationState.Intervention(
            app = ShortVideoApp.YOUTUBE,
            currentCount = 30,
            dailyLimit = 30,
            isGlobal = true
        )
        assertTrue(globalIntervention.isGlobal)
    }

    @Test
    fun overlayPositionDefaultAndCustomAnchors() {
        val defaultPos = OverlayPosition()
        assertEquals(16, defaultPos.x)
        assertEquals(48, defaultPos.y)
        assertEquals(OverlayGravity.TopEnd, defaultPos.gravity)

        val customPos = OverlayPosition(x = 24, y = 60, gravity = OverlayGravity.TopStart)
        assertEquals(24, customPos.x)
        assertEquals(60, customPos.y)
        assertEquals(OverlayGravity.TopStart, customPos.gravity)
    }
}
