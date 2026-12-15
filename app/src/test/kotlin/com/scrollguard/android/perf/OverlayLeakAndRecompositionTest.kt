package com.scrollguard.android.perf

import android.content.Context
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.scrollguard.android.overlay.AccessibilityOverlayManager
import com.scrollguard.core.designsystem.overlay.CounterPillState
import com.scrollguard.core.designsystem.overlay.FloatingCounterPill
import com.scrollguard.core.designsystem.overlay.PillUrgency
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.overlay.OverlayPresentationState
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OverlayLeakAndRecompositionTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class CountingWindowManager : WindowManager {
        val activeViews = mutableSetOf<View>()
        var addCalls = 0
        var removeCalls = 0

        override fun getDefaultDisplay() = null
        override fun addView(view: View?, params: ViewGroup.LayoutParams?) {
            if (view != null) {
                addCalls++
                activeViews.add(view)
            }
        }
        override fun updateViewLayout(view: View?, params: ViewGroup.LayoutParams?) {}
        override fun removeView(view: View?) {
            if (view != null && activeViews.remove(view)) {
                removeCalls++
            }
        }
        override fun removeViewImmediate(view: View?) = removeView(view)
    }

    @After
    fun cleanLooper() {
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun accessibilityOverlayManager_100RapidAttachInterventionRevokeDetachCyclesLeakZeroViews() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val wm = CountingWindowManager()
        val manager = AccessibilityOverlayManager(context).apply {
            setWindowManager(wm)
        }

        val t0 = System.nanoTime()
        for (cycle in 1..100) {
            manager.attachService(context)
            manager.showPill(
                app = ShortVideoApp.INSTAGRAM,
                currentCount = cycle,
                dailyLimit = 50,
                isBlocked = cycle >= 50
            )
            if (cycle % 2 == 0) {
                manager.showIntervention(
                    app = ShortVideoApp.INSTAGRAM,
                    currentCount = cycle,
                    dailyLimit = 50,
                    isGlobal = false
                )
            }
            // Immediate consent revocation / service exit cleanup
            manager.hideAll()
            manager.detachService()
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        val elapsedMs = (System.nanoTime() - t0) / 1_000_000.0
        println("PERF_OVERLAY_STRESS cycles=100 totalMs=${"%.2f".format(elapsedMs)}ms addCalls=${wm.addCalls} removeCalls=${wm.removeCalls}")

        assertFalse(manager.isAttached)
        assertFalse(manager.isPillVisible)
        assertFalse(manager.isInterventionVisible)
        assertEquals(OverlayPresentationState.Hidden, manager.presentationState.value)
        assertTrue(wm.activeViews.isEmpty())
        assertEquals(wm.addCalls, wm.removeCalls)
    }

    @Test
    fun floatingCounterPill_rendersUnchangedAndUpdatedStatesCleanlyUnderMutableState() {
        var pillState by mutableStateOf(
            CounterPillState(currentCount = 5, dailyLimit = 20, appName = "Instagram Reels", urgency = PillUrgency.Normal)
        )
        var siblingTick by mutableIntStateOf(0)

        composeRule.setContent {
            ScrollGuardTheme {
                Text("tick=$siblingTick")
                FloatingCounterPill(state = pillState)
            }
        }

        composeRule.onNodeWithText("5 / 20").assertIsDisplayed()

        // Mutating an unrelated sibling state must leave pill rendering clean without errors
        composeRule.runOnUiThread {
            siblingTick = 1
            pillState = pillState.copy()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("tick=1").assertIsDisplayed()
        composeRule.onNodeWithText("5 / 20").assertIsDisplayed()

        // Advancing count updates pill deterministically
        composeRule.runOnUiThread {
            pillState = CounterPillState(currentCount = 17, dailyLimit = 20, appName = "Instagram Reels", urgency = PillUrgency.Warning)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("17 / 20").assertIsDisplayed()
    }
}
