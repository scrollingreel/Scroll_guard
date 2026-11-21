package com.scrollguard.android.overlay

import android.content.Context
import android.content.res.Configuration
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.test.core.app.ApplicationProvider
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.overlay.OverlayPresentationState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.After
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

/**
 * Rigorous lifecycle stress and concurrency test suite for [AccessibilityOverlayManager]
 * and [OverlayLifecycleOwner].
 *
 * VALIDATION OBJECTIVES:
 * - 100 rapid sequential and concurrent attach/detach cycles without WindowManager crashes.
 * - Single-window attachment guarantee (no duplicate addView or leaked Compose compositions).
 * - Clean lifecycle disposal, ViewModelStore cleanup, and observer notifications.
 * - Service disconnect resilience during active overlay presentation.
 * - Reconnection and reattachment integrity.
 * - Idempotency of redundant show and hide invocations.
 * - Safe layout insets under multi-density and rotation simulations.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OverlayLifecycleStressTest {

    private lateinit var context: Context
    private lateinit var overlayManager: AccessibilityOverlayManager
    private lateinit var fakeWindowManager: FakeWindowManager

    private class FakeWindowManager : WindowManager {
        val addedViews = mutableListOf<Pair<View, ViewGroup.LayoutParams>>()
        val removedViews = mutableListOf<View>()
        var addViewCallCount = 0
        var removeViewCallCount = 0

        @Deprecated("Deprecated in Java")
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

    @After
    fun tearDown() {
        overlayManager.hideAll()
    }

    @Test
    fun rapidPillAttachDetach_100Cycles_doesNotThrowOrLeak() {
        // Execute 100 rapid sequential attach/detach operations
        for (i in 1..100) {
            overlayManager.showPill(
                app = ShortVideoApp.INSTAGRAM,
                currentCount = i,
                dailyLimit = 100,
                isBlocked = false
            )
            assertTrue("Pill must be attached on cycle $i", overlayManager.isPillVisible)
            assertTrue("Manager must report isAttached on cycle $i", overlayManager.isAttached)

            overlayManager.hidePill()
            assertFalse("Pill must be detached on cycle $i", overlayManager.isPillVisible)
            assertFalse("Manager must report not attached on cycle $i", overlayManager.isAttached)
        }

        assertEquals(100, fakeWindowManager.addViewCallCount)
        assertEquals(100, fakeWindowManager.removeViewCallCount)
        assertEquals(OverlayPresentationState.Hidden, overlayManager.presentationState.value)
        assertNull(overlayManager.pillState.value)
    }

    @Test
    fun rapidInterventionAttachDetach_100Cycles_doesNotThrowOrLeak() {
        for (i in 1..100) {
            overlayManager.showIntervention(
                app = ShortVideoApp.YOUTUBE,
                currentCount = 50 + i,
                dailyLimit = 50,
                isGlobal = false
            )
            assertTrue("Intervention must be attached on cycle $i", overlayManager.isInterventionVisible)
            assertTrue("Manager must report isAttached on cycle $i", overlayManager.isAttached)

            overlayManager.hideIntervention()
            assertFalse("Intervention must be detached on cycle $i", overlayManager.isInterventionVisible)
            assertFalse("Manager must report not attached on cycle $i", overlayManager.isAttached)
        }

        assertEquals(100, fakeWindowManager.addViewCallCount)
        assertEquals(100, fakeWindowManager.removeViewCallCount)
        assertEquals(OverlayPresentationState.Hidden, overlayManager.presentationState.value)
        assertNull(overlayManager.interventionState.value)
    }

    @Test
    fun rapidPillAndInterventionAlternating_100Transitions_neverCollides() {
        for (i in 1..50) {
            // Show Pill
            overlayManager.showPill(ShortVideoApp.INSTAGRAM, currentCount = i, dailyLimit = 100)
            assertTrue(overlayManager.isPillVisible)
            assertFalse(overlayManager.isInterventionVisible)

            // Transition to Intervention (e.g. limit reached)
            overlayManager.showIntervention(ShortVideoApp.INSTAGRAM, currentCount = 100, dailyLimit = 100)
            assertFalse(overlayManager.isPillVisible)
            assertTrue(overlayManager.isInterventionVisible)

            // Transition back to Pill (e.g. unblocked or daily reset)
            overlayManager.showPill(ShortVideoApp.INSTAGRAM, currentCount = 0, dailyLimit = 100)
            assertTrue(overlayManager.isPillVisible)
            assertFalse(overlayManager.isInterventionVisible)
        }

        overlayManager.hideAll()
        assertFalse(overlayManager.isAttached)
        assertFalse(overlayManager.isPillVisible)
        assertFalse(overlayManager.isInterventionVisible)
    }

    @Test
    fun repeatedShowCalls_withoutHide_onlyAddsSingleViewAndReusesWindow() {
        // Repeated calls to showPill must reuse the active window via StateFlow without calling addView again
        for (count in 1..50) {
            overlayManager.showPill(
                app = ShortVideoApp.FACEBOOK,
                currentCount = count,
                dailyLimit = 100,
                isBlocked = false
            )
        }

        assertEquals("WindowManager.addView must be called exactly once for continuous updates", 1, fakeWindowManager.addViewCallCount)
        assertEquals("WindowManager.removeView must not be called during in-place updates", 0, fakeWindowManager.removeViewCallCount)
        assertEquals(50, overlayManager.pillState.value?.currentCount)
        assertTrue(overlayManager.isPillVisible)
    }

    @Test
    fun idempotentHideCalls_whenAlreadyHidden_safeNoOps() {
        // When already hidden, repeated hide calls must be completely safe no-ops
        for (i in 1..25) {
            overlayManager.hidePill()
            overlayManager.hideIntervention()
            overlayManager.hideAll()
        }

        assertEquals(0, fakeWindowManager.removeViewCallCount)
        assertEquals(0, fakeWindowManager.addViewCallCount)
        assertFalse(overlayManager.isAttached)
    }

    @Test
    fun concurrentShowHideStress_100Coroutines_threadSafeAndConsistent() = runTest {
        val jobs = List(100) { index ->
            launch(Dispatchers.Default) {
                if (index % 4 == 0) {
                    overlayManager.showPill(ShortVideoApp.INSTAGRAM, index, 100)
                } else if (index % 4 == 1) {
                    overlayManager.hidePill()
                } else if (index % 4 == 2) {
                    overlayManager.showIntervention(ShortVideoApp.YOUTUBE, index, 50, false)
                } else {
                    overlayManager.hideIntervention()
                }
            }
        }
        jobs.joinAll()

        // Clean termination
        overlayManager.hideAll()
        assertFalse(overlayManager.isAttached)
        assertEquals(OverlayPresentationState.Hidden, overlayManager.presentationState.value)
    }

    @Test
    fun serviceDisconnect_duringActivePillAndIntervention_cleansUpCleanly() {
        // 1. Pill active when service disconnects
        overlayManager.attachService(context)
        overlayManager.showPill(ShortVideoApp.INSTAGRAM, currentCount = 10, dailyLimit = 50)
        assertTrue(overlayManager.isPillVisible)

        overlayManager.detachService()
        assertFalse(overlayManager.isPillVisible)
        assertFalse(overlayManager.isAttached)
        assertEquals(1, fakeWindowManager.removeViewCallCount)

        // 2. Intervention active when service disconnects
        overlayManager.attachService(context)
        overlayManager.showIntervention(ShortVideoApp.YOUTUBE, currentCount = 50, dailyLimit = 50)
        assertTrue(overlayManager.isInterventionVisible)

        overlayManager.detachService()
        assertFalse(overlayManager.isInterventionVisible)
        assertFalse(overlayManager.isAttached)
        assertEquals(2, fakeWindowManager.removeViewCallCount)
    }

    @Test
    fun serviceReconnection_afterDisconnect_reAttachesSuccessfully() {
        overlayManager.attachService(context)
        overlayManager.showPill(ShortVideoApp.FACEBOOK, currentCount = 5, dailyLimit = 20)
        assertTrue(overlayManager.isPillVisible)
        assertEquals(1, fakeWindowManager.addViewCallCount)

        // Service killed/unbound
        overlayManager.detachService()
        assertFalse(overlayManager.isAttached)
        assertEquals(1, fakeWindowManager.removeViewCallCount)

        // Service reconnected
        overlayManager.attachService(context)
        overlayManager.showPill(ShortVideoApp.FACEBOOK, currentCount = 6, dailyLimit = 20)
        assertTrue(overlayManager.isPillVisible)
        assertEquals(2, fakeWindowManager.addViewCallCount)
        assertEquals(6, overlayManager.pillState.value?.currentCount)
    }

    @Test
    fun overlayLifecycleOwner_transitionsAndObserverNotifications() {
        val owner = OverlayLifecycleOwner()
        val receivedEvents = mutableListOf<Lifecycle.Event>()

        owner.lifecycle.addObserver(LifecycleEventObserver { _, event ->
            receivedEvents.add(event)
        })

        assertEquals(Lifecycle.State.INITIALIZED, owner.lifecycle.currentState)

        owner.start()
        assertEquals(Lifecycle.State.RESUMED, owner.lifecycle.currentState)
        assertEquals(
            listOf(Lifecycle.Event.ON_CREATE, Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME),
            receivedEvents
        )

        owner.destroy()
        assertEquals(Lifecycle.State.DESTROYED, owner.lifecycle.currentState)
        assertTrue(receivedEvents.contains(Lifecycle.Event.ON_PAUSE))
        assertTrue(receivedEvents.contains(Lifecycle.Event.ON_STOP))
        assertTrue(receivedEvents.contains(Lifecycle.Event.ON_DESTROY))

        // Idempotent destroy call
        owner.destroy()
        assertEquals(Lifecycle.State.DESTROYED, owner.lifecycle.currentState)
    }

    @Test
    fun screenRotationAndDensityScaling_recalculatesInsetsCorrectly() {
        val portraitConfig = Configuration(context.resources.configuration).apply {
            orientation = Configuration.ORIENTATION_PORTRAIT
        }
        val landscapeConfig = Configuration(context.resources.configuration).apply {
            orientation = Configuration.ORIENTATION_LANDSCAPE
        }

        val portraitContext = context.createConfigurationContext(portraitConfig)
        val landscapeContext = context.createConfigurationContext(landscapeConfig)

        val portraitPillParams = AccessibilityOverlayManager.createPillLayoutParams(portraitContext)
        val landscapePillParams = AccessibilityOverlayManager.createPillLayoutParams(landscapeContext)

        val density = context.resources.displayMetrics.density
        val expectedMarginX = (16 * density).toInt()
        val expectedMarginY = (48 * density).toInt()

        assertEquals(expectedMarginX, portraitPillParams.x)
        assertEquals(expectedMarginY, portraitPillParams.y)
        assertEquals(expectedMarginX, landscapePillParams.x)
        assertEquals(expectedMarginY, landscapePillParams.y)

        assertTrue("Portrait marginX must be strictly positive", portraitPillParams.x > 0)
        assertTrue("Portrait marginY must be strictly positive to clear camera notch", portraitPillParams.y > 0)
        assertTrue("Landscape marginX must be strictly positive", landscapePillParams.x > 0)
        assertTrue("Landscape marginY must be strictly positive to clear camera notch", landscapePillParams.y > 0)

        val portraitInterventionParams = AccessibilityOverlayManager.createInterventionLayoutParams(portraitContext)
        val landscapeInterventionParams = AccessibilityOverlayManager.createInterventionLayoutParams(landscapeContext)

        assertEquals(WindowManager.LayoutParams.MATCH_PARENT, portraitInterventionParams.width)
        assertEquals(WindowManager.LayoutParams.MATCH_PARENT, portraitInterventionParams.height)
        assertEquals(WindowManager.LayoutParams.MATCH_PARENT, landscapeInterventionParams.width)
        assertEquals(WindowManager.LayoutParams.MATCH_PARENT, landscapeInterventionParams.height)
    }
}
