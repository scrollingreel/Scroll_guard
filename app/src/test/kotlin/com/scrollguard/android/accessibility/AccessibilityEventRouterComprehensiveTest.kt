package com.scrollguard.android.accessibility

import android.view.accessibility.AccessibilityEvent
import com.scrollguard.core.domain.accessibility.ShortVideoEventConsumer
import com.scrollguard.core.domain.model.ShortVideoApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AccessibilityEventRouterComprehensiveTest {

    private lateinit var router: AccessibilityEventRouter
    private val routedEvents = mutableListOf<Triple<ShortVideoApp, Int, Long>>()

    @Before
    fun setUp() {
        routedEvents.clear()
        val consumer = object : ShortVideoEventConsumer {
            override fun onShortVideoEvent(app: ShortVideoApp, eventType: Int, eventTime: Long) {
                routedEvents.add(Triple(app, eventType, eventTime))
            }
        }
        router = AccessibilityEventRouter(consumer)
    }

    @Test
    fun routesInstagramReelsWindowStateAndContentChanged() {
        val event1 = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED).apply {
            packageName = "com.instagram.android"
            eventTime = 100L
        }
        val event2 = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
            packageName = "com.instagram.android"
            eventTime = 200L
        }

        router.onAccessibilityEvent(event1)
        router.onAccessibilityEvent(event2)

        assertEquals(2, routedEvents.size)
        assertEquals(ShortVideoApp.INSTAGRAM, routedEvents[0].first)
        assertEquals(AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED, routedEvents[0].second)
        assertEquals(100L, routedEvents[0].third)

        assertEquals(ShortVideoApp.INSTAGRAM, routedEvents[1].first)
        assertEquals(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED, routedEvents[1].second)
        assertEquals(200L, routedEvents[1].third)
    }

    @Test
    fun routesYouTubeShortsWindowStateAndContentChanged() {
        val event1 = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED).apply {
            packageName = "com.google.android.youtube"
            eventTime = 300L
        }
        val event2 = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
            packageName = "com.google.android.youtube"
            eventTime = 400L
        }

        router.onAccessibilityEvent(event1)
        router.onAccessibilityEvent(event2)

        assertEquals(2, routedEvents.size)
        assertEquals(ShortVideoApp.YOUTUBE, routedEvents[0].first)
        assertEquals(ShortVideoApp.YOUTUBE, routedEvents[1].first)
    }

    @Test
    fun routesFacebookReelsWindowStateAndContentChanged() {
        val event = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
            packageName = "com.facebook.katana"
            eventTime = 500L
        }

        router.onAccessibilityEvent(event)

        assertEquals(1, routedEvents.size)
        assertEquals(ShortVideoApp.FACEBOOK, routedEvents[0].first)
        assertEquals(500L, routedEvents[0].third)
    }

    @Test
    fun dropsTikTokAndOtherShortVideoPlatformsNotInSupportedSpec() {
        // Spec limits support to Instagram, YouTube, and Facebook
        val unsupportedCandidates = listOf(
            "com.zhiliaoapp.musically", // TikTok
            "com.snapchat.android",     // Snapchat
            "com.twitter.android",      // X/Twitter
            "com.pinterest",            // Pinterest
            "com.reddit.frontpage"      // Reddit
        )

        for (pkg in unsupportedCandidates) {
            val event = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
                packageName = pkg
                eventTime = 600L
            }
            router.onAccessibilityEvent(event)
        }

        assertTrue(routedEvents.isEmpty())
    }

    @Test
    fun dropsSystemAndBrowserPackagesSilently() {
        val nonTargetPackages = listOf(
            "com.android.chrome",
            "com.android.settings",
            "com.android.systemui",
            "com.google.android.apps.nexuslauncher",
            "com.google.android.dialer",
            "com.whatsapp"
        )

        for (pkg in nonTargetPackages) {
            val event = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
                packageName = pkg
                eventTime = 700L
            }
            router.onAccessibilityEvent(event)
        }

        assertTrue(routedEvents.isEmpty())
    }

    @Test
    fun ignoresNonWindowAccessibilityEvents() {
        val ignoredTypes = listOf(
            AccessibilityEvent.TYPE_VIEW_CLICKED,
            AccessibilityEvent.TYPE_VIEW_LONG_CLICKED,
            AccessibilityEvent.TYPE_VIEW_SELECTED,
            AccessibilityEvent.TYPE_VIEW_FOCUSED,
            AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED,
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED, // allowed
            AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED,
            AccessibilityEvent.TYPE_VIEW_HOVER_ENTER,
            AccessibilityEvent.TYPE_TOUCH_EXPLORATION_GESTURE_START,
            AccessibilityEvent.TYPE_ANNOUNCEMENT,
            AccessibilityEvent.TYPE_GESTURE_DETECTION_START
        )

        for (type in ignoredTypes) {
            val event = AccessibilityEvent.obtain(type).apply {
                packageName = "com.instagram.android"
                eventTime = 800L
            }
            router.onAccessibilityEvent(event)
        }

        // Only TYPE_WINDOW_CONTENT_CHANGED (1 item) should have been routed
        assertEquals(1, routedEvents.size)
        assertEquals(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED, routedEvents[0].second)
    }

    @Test
    fun handlesRapidBurstOfEventsGracefully() {
        // Simulates rapid scroll event burst within 16ms frames
        val burstCount = 100
        for (i in 0 until burstCount) {
            val event = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
                packageName = "com.instagram.android"
                eventTime = 1000L + (i * 2)
            }
            router.onAccessibilityEvent(event)
        }

        assertEquals(burstCount, routedEvents.size)
    }
}
