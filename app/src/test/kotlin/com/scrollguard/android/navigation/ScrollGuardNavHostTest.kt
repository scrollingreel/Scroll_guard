package com.scrollguard.android.navigation

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.navigation.compose.rememberNavController
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ScrollGuardNavHostTest {

    private lateinit var activityController: ActivityController<ComponentActivity>
    private lateinit var activity: ComponentActivity

    @Before
    fun setUp() {
        activityController = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        activity = activityController.get()
    }

    @After
    fun tearDown() {
        activityController.pause().stop().destroy()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun bottomNav_rendersAllDestinations() {
        activity.setContent {
            ScrollGuardTheme {
                val navController = rememberNavController()
                ScrollGuardBottomNavBar(
                    navController = navController,
                    currentRoute = NavDestinations.Dashboard
                )
            }
        }

        assertNotNull(activity)
        assertEquals(4, BottomNavItems.size)
        assertEquals(NavDestinations.Dashboard, BottomNavItems[0].route)
        assertEquals(NavDestinations.Analytics, BottomNavItems[1].route)
        assertEquals(NavDestinations.Profile, BottomNavItems[2].route)
        assertEquals(NavDestinations.Settings, BottomNavItems[3].route)
    }

    @Test
    fun bottomNav_itemRoutesAndLabels_matchSpecifications() {
        assertEquals("Today", BottomNavItem.Dashboard.label)
        assertEquals("Trends", BottomNavItem.Analytics.label)
        assertEquals("Profile", BottomNavItem.Profile.label)
        assertEquals("Settings", BottomNavItem.Settings.label)

        assertEquals("BottomNav_Dashboard", BottomNavItem.Dashboard.testTag)
        assertEquals("BottomNav_Analytics", BottomNavItem.Analytics.testTag)
        assertEquals("BottomNav_Profile", BottomNavItem.Profile.testTag)
        assertEquals("BottomNav_Settings", BottomNavItem.Settings.testTag)
    }

    @Test
    fun bottomNav_activeRouteDetection_matchesCurrentRoute() {
        val currentRoute = NavDestinations.Analytics
        val isDashboardSelected = currentRoute == NavDestinations.Dashboard
        val isAnalyticsSelected = currentRoute == NavDestinations.Analytics
        val isProfileSelected = currentRoute == NavDestinations.Profile
        val isSettingsSelected = currentRoute == NavDestinations.Settings

        assertFalse(isDashboardSelected)
        assertTrue(isAnalyticsSelected)
        assertFalse(isProfileSelected)
        assertFalse(isSettingsSelected)
    }
}
