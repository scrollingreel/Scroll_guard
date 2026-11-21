package com.scrollguard.android.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.test.core.app.ApplicationProvider
import com.scrollguard.core.designsystem.overlay.PillUrgency
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.overlay.OverlayPresentationState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AccessibilityOverlayManagerTest {

    private lateinit var context: Context
    private lateinit var overlayManager: AccessibilityOverlayManager
    private lateinit var fakeWindowManager: FakeWindowManager

    private class FakeWindowManager : WindowManager {
        val addedViews = mutableListOf<Pair<View, ViewGroup.LayoutParams>>()
        val removedViews = mutableListOf<View>()
        var addViewCallCount = 0
        var removeViewCallCount = 0

        override fun getDefaultDisplay() = null
        override fun removeViewImmediate(view: View?) {
            if (view != null) removedViews.add(view)
        }

        override fun addView(view: View?, params: ViewGroup.LayoutParams?) {
            if (view != null && params != null) {
                addViewCallCount++
                addedViews.add(view to params)
            }
        }

        override fun updateViewLayout(view: View?, params: ViewGroup.LayoutParams?) {}

        override fun removeView(view: View?) {
            if (view != null) {
                removeViewCallCount++
                removedViews.add(view)
            }
        }
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        overlayManager = AccessibilityOverlayManager(context)
        fakeWindowManager = FakeWindowManager()
        overlayManager.setWindowManager(fakeWindowManager)
    }

    @Test
    fun createPillLayoutParams_declaresTouchPassthroughAndAccessibilityOverlayFlags() {
        val params = AccessibilityOverlayManager.createPillLayoutParams(context)

        assertEquals(WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, params.type)
        assertEquals(PixelFormat.TRANSLUCENT, params.format)
        assertEquals(Gravity.TOP or Gravity.END, params.gravity)
        assertEquals(WindowManager.LayoutParams.WRAP_CONTENT, params.width)
        assertEquals(WindowManager.LayoutParams.WRAP_CONTENT, params.height)

        // Verify touch passthrough: FLAG_NOT_TOUCHABLE and FLAG_NOT_FOCUSABLE must be set
        val hasNotTouchable = (params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE) != 0
        val hasNotFocusable = (params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE) != 0
        val hasLayoutInScreen = (params.flags and WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN) != 0
        val hasLayoutNoLimits = (params.flags and WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS) != 0

        assertTrue("Pill must declare FLAG_NOT_TOUCHABLE to pass touches to host apps", hasNotTouchable)
        assertTrue("Pill must declare FLAG_NOT_FOCUSABLE to avoid taking input focus", hasNotFocusable)
        assertTrue("Pill must declare FLAG_LAYOUT_IN_SCREEN", hasLayoutInScreen)
        assertTrue("Pill must declare FLAG_LAYOUT_NO_LIMITS", hasLayoutNoLimits)

        // Verify display insets
        assertTrue(params.x > 0)
        assertTrue(params.y > 0)
    }

    @Test
    fun showPill_attachesViewAndEmitsPresentationAndPillState() {
        overlayManager.showPill(
            app = ShortVideoApp.INSTAGRAM,
            currentCount = 5,
            dailyLimit = 20,
            isBlocked = false
        )

        assertTrue(overlayManager.isAttached)
        assertEquals(1, fakeWindowManager.addViewCallCount)

        val presentation = overlayManager.presentationState.value
        assertTrue(presentation is OverlayPresentationState.Pill)
        val pill = presentation as OverlayPresentationState.Pill
        assertEquals(ShortVideoApp.INSTAGRAM, pill.app)
        assertEquals(5, pill.currentCount)
        assertEquals(20, pill.dailyLimit)
        assertFalse(pill.isBlocked)

        val pillState = overlayManager.pillState.value
        assertNotNull(pillState)
        assertEquals(5, pillState?.currentCount)
        assertEquals(20, pillState?.dailyLimit)
        assertEquals("Instagram Reels", pillState?.appName)
        assertEquals(PillUrgency.Normal, pillState?.urgency)
    }

    @Test
    fun showPill_multipleCallsUpdateStateReactivelyWithoutRebuildingWindow() {
        overlayManager.showPill(ShortVideoApp.YOUTUBE, currentCount = 10, dailyLimit = 50)
        assertEquals(1, fakeWindowManager.addViewCallCount)
        assertEquals(PillUrgency.Normal, overlayManager.pillState.value?.urgency)

        // Increment to warning threshold (80%)
        overlayManager.showPill(ShortVideoApp.YOUTUBE, currentCount = 42, dailyLimit = 50)
        assertEquals(1, fakeWindowManager.addViewCallCount) // No second addView
        assertEquals(42, overlayManager.pillState.value?.currentCount)
        assertEquals(PillUrgency.Warning, overlayManager.pillState.value?.urgency)

        // Increment to exceeded (100%)
        overlayManager.showPill(ShortVideoApp.YOUTUBE, currentCount = 50, dailyLimit = 50, isBlocked = true)
        assertEquals(1, fakeWindowManager.addViewCallCount) // Still no second addView
        assertEquals(50, overlayManager.pillState.value?.currentCount)
        assertEquals(PillUrgency.Exceeded, overlayManager.pillState.value?.urgency)
    }

    @Test
    fun hidePill_removesViewAndResetsPresentationState() {
        overlayManager.showPill(ShortVideoApp.FACEBOOK, currentCount = 3, dailyLimit = 15)
        assertTrue(overlayManager.isAttached)

        overlayManager.hidePill()

        assertFalse(overlayManager.isAttached)
        assertEquals(1, fakeWindowManager.removeViewCallCount)
        assertEquals(OverlayPresentationState.Hidden, overlayManager.presentationState.value)
        assertNull(overlayManager.pillState.value)
    }

    @Test
    fun hidePill_isIdempotentWhenAlreadyHidden() {
        // Calling hide when nothing is showing should not throw or invoke WindowManager.removeView
        overlayManager.hidePill()
        assertEquals(0, fakeWindowManager.removeViewCallCount)
        assertFalse(overlayManager.isAttached)

        overlayManager.showPill(ShortVideoApp.INSTAGRAM, currentCount = 1, dailyLimit = 10)
        overlayManager.hidePill()
        assertEquals(1, fakeWindowManager.removeViewCallCount)

        // Second hide call
        overlayManager.hidePill()
        assertEquals(1, fakeWindowManager.removeViewCallCount)
    }

    @Test
    fun hideAll_clearsAllOverlays() {
        overlayManager.showPill(ShortVideoApp.INSTAGRAM, currentCount = 12, dailyLimit = 15)
        assertTrue(overlayManager.isAttached)

        overlayManager.hideAll()

        assertFalse(overlayManager.isAttached)
        assertEquals(1, fakeWindowManager.removeViewCallCount)
        assertEquals(OverlayPresentationState.Hidden, overlayManager.presentationState.value)
    }

    @Test
    fun showIntervention_updatesPresentationState() {
        overlayManager.showIntervention(
            app = ShortVideoApp.YOUTUBE,
            currentCount = 50,
            dailyLimit = 50,
            isGlobal = false
        )

        val presentation = overlayManager.presentationState.value
        assertTrue(presentation is OverlayPresentationState.Intervention)
        val intervention = presentation as OverlayPresentationState.Intervention
        assertEquals(ShortVideoApp.YOUTUBE, intervention.app)
        assertEquals(50, intervention.currentCount)
        assertFalse(intervention.isGlobal)
    }
}
