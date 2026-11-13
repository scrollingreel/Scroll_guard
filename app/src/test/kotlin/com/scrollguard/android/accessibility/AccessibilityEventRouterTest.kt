package com.scrollguard.android.accessibility

import android.view.accessibility.AccessibilityEvent
import com.scrollguard.core.domain.accessibility.ShortVideoEventConsumer
import com.scrollguard.core.domain.model.ShortVideoApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AccessibilityEventRouterTest {

    private lateinit var router: AccessibilityEventRouter
    private var recordedApp: ShortVideoApp? = null
    private var recordedEventType: Int? = null
    private var recordedEventTime: Long? = null
    private var callCount: Int = 0

    @Before
    fun setUp() {
        recordedApp = null
        recordedEventType = null
        recordedEventTime = null
        callCount = 0

        val fakeConsumer = object : ShortVideoEventConsumer {
            override fun onShortVideoEvent(app: ShortVideoApp, eventType: Int, eventTime: Long) {
                recordedApp = app
                recordedEventType = eventType
                recordedEventTime = eventTime
                callCount++
            }
        }

        router = AccessibilityEventRouter(fakeConsumer)
    }

    @Test
    fun routesInstagramContentChangedEvent() {
        val event = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
            packageName = "com.instagram.android"
            eventTime = 12345L
        }

        router.onAccessibilityEvent(event)

        assertEquals(1, callCount)
        assertEquals(ShortVideoApp.INSTAGRAM, recordedApp)
        assertEquals(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED, recordedEventType)
        assertEquals(12345L, recordedEventTime)
    }

    @Test
    fun routesYouTubeWindowStateChangedEvent() {
        val event = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED).apply {
            packageName = "com.google.android.youtube"
            eventTime = 54321L
        }

        router.onAccessibilityEvent(event)

        assertEquals(1, callCount)
        assertEquals(ShortVideoApp.YOUTUBE, recordedApp)
        assertEquals(AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED, recordedEventType)
        assertEquals(54321L, recordedEventTime)
    }

    @Test
    fun routesFacebookReelsEvent() {
        val event = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
            packageName = "com.facebook.katana"
            eventTime = 99999L
        }

        router.onAccessibilityEvent(event)

        assertEquals(1, callCount)
        assertEquals(ShortVideoApp.FACEBOOK, recordedApp)
        assertEquals(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED, recordedEventType)
        assertEquals(99999L, recordedEventTime)
    }

    @Test
    fun silentlyDropsUnsupportedPackages() {
        val unsupportedPackages = listOf(
            "com.android.chrome",
            "com.whatsapp",
            "com.android.settings",
            "com.android.systemui",
            "org.telegram.messenger"
        )

        for (pkg in unsupportedPackages) {
            val event = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
                packageName = pkg
                eventTime = 1000L
            }
            router.onAccessibilityEvent(event)
        }

        assertEquals(0, callCount)
        assertNull(recordedApp)
    }

    @Test
    fun dropsUnsupportedEventTypes() {
        val unsupportedTypes = listOf(
            AccessibilityEvent.TYPE_VIEW_CLICKED,
            AccessibilityEvent.TYPE_VIEW_SCROLLED,
            AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED,
            AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED
        )

        for (type in unsupportedTypes) {
            val event = AccessibilityEvent.obtain(type).apply {
                packageName = "com.instagram.android"
                eventTime = 2000L
            }
            router.onAccessibilityEvent(event)
        }

        assertEquals(0, callCount)
    }

    @Test
    fun handlesNullEventGracefully() {
        router.onAccessibilityEvent(null)
        assertEquals(0, callCount)
    }

    @Test
    fun handlesNullPackageNameGracefully() {
        val event = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
            packageName = null
            eventTime = 3000L
        }

        router.onAccessibilityEvent(event)
        assertEquals(0, callCount)
    }

    @Test
    fun catchesConsumerExceptionsWithoutCrashing() {
        val throwingConsumer = object : ShortVideoEventConsumer {
            override fun onShortVideoEvent(app: ShortVideoApp, eventType: Int, eventTime: Long) {
                throw IllegalStateException("Simulated detector error")
            }
        }
        val safeRouter = AccessibilityEventRouter(throwingConsumer)
        val event = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
            packageName = "com.instagram.android"
            eventTime = 4000L
        }

        // Must not throw
        safeRouter.onAccessibilityEvent(event)
    }

    @Test
    fun setConsumerDynamicallyUpdatesTarget() {
        val emptyRouter = AccessibilityEventRouter()
        val event = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
            packageName = "com.instagram.android"
            eventTime = 5000L
        }

        emptyRouter.onAccessibilityEvent(event)
        assertEquals(0, callCount)

        val lateConsumer = object : ShortVideoEventConsumer {
            override fun onShortVideoEvent(app: ShortVideoApp, eventType: Int, eventTime: Long) {
                callCount++
            }
        }
        emptyRouter.setConsumer(lateConsumer)
        emptyRouter.onAccessibilityEvent(event)
        assertEquals(1, callCount)
    }
}
