package com.scrollguard.android.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying navigation routes and destination stability.
 */
class NavDestinationsTest {

    @Test
    fun destinationRoutes_areNotEmptyAndUnique() {
        val routes = listOf(
            NavDestinations.Dashboard,
            NavDestinations.Analytics,
            NavDestinations.Profile,
            NavDestinations.Settings
        )

        routes.forEach { route ->
            assertFalse("Route should not be blank", route.isBlank())
            assertFalse("Route should not contain spaces", route.contains(" "))
        }

        val uniqueRoutes = routes.toSet()
        assertEquals("All destination routes must be strictly unique", routes.size, uniqueRoutes.size)
    }

    @Test
    fun destinationRoutes_matchExpectedConstantValues() {
        assertEquals("dashboard", NavDestinations.Dashboard)
        assertEquals("analytics", NavDestinations.Analytics)
        assertEquals("profile", NavDestinations.Profile)
        assertEquals("settings", NavDestinations.Settings)
    }
}
