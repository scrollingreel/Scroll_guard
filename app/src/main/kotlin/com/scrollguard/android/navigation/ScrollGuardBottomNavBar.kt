package com.scrollguard.android.navigation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import com.scrollguard.core.designsystem.theme.DarkSurface
import com.scrollguard.core.designsystem.theme.DarkSurfaceVariant
import com.scrollguard.core.designsystem.theme.ElectricViolet
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.designsystem.theme.TextMuted
import com.scrollguard.core.designsystem.theme.TextPrimary
import com.scrollguard.core.designsystem.theme.TextSecondary
import com.scrollguard.core.designsystem.theme.glassmorphicBorder

/**
 * Bottom Navigation item specification.
 */
sealed class BottomNavItem(
    val route: String,
    val label: String,
    val testTag: String
) {
    object Dashboard : BottomNavItem(NavDestinations.Dashboard, "Today", "BottomNav_Dashboard")
    object Analytics : BottomNavItem(NavDestinations.Analytics, "Trends", "BottomNav_Analytics")
    object Profile : BottomNavItem(NavDestinations.Profile, "Profile", "BottomNav_Profile")
    object Settings : BottomNavItem(NavDestinations.Settings, "Settings", "BottomNav_Settings")
}

val BottomNavItems = listOf(
    BottomNavItem.Dashboard,
    BottomNavItem.Analytics,
    BottomNavItem.Profile,
    BottomNavItem.Settings
)

/**
 * ScrollGuard Material 3 Bottom Navigation Bar.
 *
 * Implements smooth tab navigation with back-stack state saving and restoration
 * across Today, Trends, Profile, and Settings.
 */
@Composable
fun ScrollGuardBottomNavBar(
    navController: NavController,
    currentRoute: String?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("ScrollGuardBottomNavBar")
            .background(DarkSurface)
            .glassmorphicBorder()
    ) {
        NavigationBar(
            containerColor = Color.Transparent,
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            BottomNavItems.forEach { item ->
                val isSelected = currentRoute == item.route

                NavigationBarItem(
                    selected = isSelected,
                    onClick = {
                        if (currentRoute != item.route) {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                    icon = {
                        BottomNavCanvasIcon(
                            route = item.route,
                            isSelected = isSelected
                        )
                    },
                    label = {
                        Text(
                            text = item.label,
                            style = ScrollGuardTheme.typography.labelSmall
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = ElectricViolet,
                        selectedTextColor = TextPrimary,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextMuted,
                        indicatorColor = DarkSurfaceVariant
                    ),
                    modifier = Modifier.testTag(item.testTag)
                )
            }
        }
    }
}

/**
 * Custom Canvas vector icons for bottom navigation items with zero third-party dependencies.
 */
@Composable
private fun BottomNavCanvasIcon(
    route: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    val iconColor = if (isSelected) ElectricViolet else TextSecondary

    Canvas(modifier = modifier.size(22.dp)) {
        val w = size.width
        val h = size.height

        when (route) {
            NavDestinations.Dashboard -> {
                // Digital Shield with center tick
                val path = Path().apply {
                    moveTo(w * 0.5f, h * 0.12f)
                    lineTo(w * 0.85f, h * 0.28f)
                    lineTo(w * 0.85f, h * 0.60f)
                    cubicTo(w * 0.85f, h * 0.82f, w * 0.5f, h * 0.95f, w * 0.5f, h * 0.95f)
                    cubicTo(w * 0.5f, h * 0.95f, w * 0.15f, h * 0.82f, w * 0.15f, h * 0.60f)
                    lineTo(w * 0.15f, h * 0.28f)
                    close()
                }
                drawPath(path, color = iconColor, style = Stroke(width = 2.dp.toPx()))
                // Center dot
                drawCircle(color = iconColor, radius = 2.dp.toPx(), center = Offset(w * 0.5f, h * 0.52f))
            }
            NavDestinations.Analytics -> {
                // 3 ascending bar chart columns
                val stroke = 2.dp.toPx()
                // Bar 1
                drawLine(color = iconColor, start = Offset(w * 0.22f, h * 0.85f), end = Offset(w * 0.22f, h * 0.55f), strokeWidth = stroke)
                // Bar 2
                drawLine(color = iconColor, start = Offset(w * 0.50f, h * 0.85f), end = Offset(w * 0.50f, h * 0.25f), strokeWidth = stroke)
                // Bar 3
                drawLine(color = iconColor, start = Offset(w * 0.78f, h * 0.85f), end = Offset(w * 0.78f, h * 0.40f), strokeWidth = stroke)
                // Baseline
                drawLine(color = iconColor, start = Offset(w * 0.10f, h * 0.88f), end = Offset(w * 0.90f, h * 0.88f), strokeWidth = stroke)
            }
            NavDestinations.Profile -> {
                // User avatar: Head circle + Torso arc
                val stroke = 2.dp.toPx()
                drawCircle(color = iconColor, radius = w * 0.22f, center = Offset(w * 0.5f, h * 0.32f), style = Stroke(width = stroke))
                val torsoPath = Path().apply {
                    moveTo(w * 0.15f, h * 0.88f)
                    cubicTo(w * 0.18f, h * 0.62f, w * 0.82f, h * 0.62f, w * 0.85f, h * 0.88f)
                }
                drawPath(torsoPath, color = iconColor, style = Stroke(width = stroke))
            }
            NavDestinations.Settings -> {
                // Settings Sliders: 2 horizontal tracks with slider knobs
                val stroke = 2.dp.toPx()
                // Track 1
                drawLine(color = iconColor, start = Offset(w * 0.12f, h * 0.38f), end = Offset(w * 0.88f, h * 0.38f), strokeWidth = stroke)
                drawCircle(color = iconColor, radius = 3.dp.toPx(), center = Offset(w * 0.35f, h * 0.38f))
                // Track 2
                drawLine(color = iconColor, start = Offset(w * 0.12f, h * 0.68f), end = Offset(w * 0.88f, h * 0.68f), strokeWidth = stroke)
                drawCircle(color = iconColor, radius = 3.dp.toPx(), center = Offset(w * 0.65f, h * 0.68f))
            }
        }
    }
}
