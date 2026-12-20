package com.scrollguard.android.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import com.scrollguard.core.designsystem.buddy.rememberReducedMotionEnabled
import com.scrollguard.core.designsystem.theme.ElectricViolet
import com.scrollguard.core.designsystem.theme.ElectricVioletLight
import com.scrollguard.core.designsystem.theme.GlassBorderHighlight
import com.scrollguard.core.designsystem.theme.GlassBorderLavender
import com.scrollguard.core.designsystem.theme.GlassDockBackground
import com.scrollguard.core.designsystem.theme.GlassHighlightTop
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
 * Floating translucent frosted-glass dock for ScrollGuard navigation.
 *
 * Preserves saveState/restoreState/launchSingleTop tab switching and TalkBack Tab semantics
 * across Today, Trends, Profile, and Settings.
 */
@Composable
fun ScrollGuardBottomNavBar(
    navController: NavController,
    currentRoute: String?,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val dockShape = RoundedCornerShape(28.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("ScrollGuardBottomNavBar"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 16.dp,
                    shape = dockShape,
                    ambientColor = ElectricViolet.copy(alpha = 0.28f),
                    spotColor = Color.Black.copy(alpha = 0.65f)
                )
                .clip(dockShape)
                .background(GlassDockBackground)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            GlassHighlightTop,
                            Color.Transparent
                        )
                    )
                )
                .glassmorphicBorder(
                    shape = dockShape,
                    startColor = GlassBorderHighlight,
                    endColor = GlassBorderLavender
                )
                .padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavItems.forEach { item ->
                val isSelected = currentRoute == item.route
                val animDuration = if (reducedMotion) 0 else ScrollGuardTheme.motion.fastDurationMs
                val iconColor by animateColorAsState(
                    targetValue = if (isSelected) ElectricVioletLight else TextSecondary,
                    animationSpec = tween(animDuration),
                    label = "DockIconColor"
                )
                val labelColor by animateColorAsState(
                    targetValue = if (isSelected) TextPrimary else TextMuted,
                    animationSpec = tween(animDuration),
                    label = "DockLabelColor"
                )
                val pillWidth by animateDpAsState(
                    targetValue = if (isSelected) 54.dp else 36.dp,
                    animationSpec = tween(animDuration),
                    label = "DockPillWidth"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .selectable(
                            selected = isSelected,
                            role = Role.Tab,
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
                            }
                        )
                        .padding(vertical = 4.dp)
                        .testTag(item.testTag),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .width(pillWidth)
                            .height(30.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) {
                                    Brush.horizontalGradient(
                                        listOf(
                                            ElectricViolet.copy(alpha = 0.34f),
                                            ElectricVioletLight.copy(alpha = 0.22f)
                                        )
                                    )
                                } else {
                                    Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                }
                            )
                            .then(
                                if (isSelected) {
                                    Modifier.glassmorphicBorder(
                                        shape = CircleShape,
                                        startColor = ElectricVioletLight.copy(alpha = 0.50f),
                                        endColor = ElectricViolet.copy(alpha = 0.20f)
                                    )
                                } else {
                                    Modifier
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        BottomNavCanvasIcon(
                            route = item.route,
                            color = iconColor
                        )
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    Text(
                        text = item.label,
                        style = ScrollGuardTheme.typography.labelSmall,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = labelColor,
                        maxLines = 1
                    )
                }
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
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(20.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (route) {
            NavDestinations.Dashboard -> {
                val path = Path().apply {
                    moveTo(w * 0.5f, h * 0.12f)
                    lineTo(w * 0.85f, h * 0.28f)
                    lineTo(w * 0.85f, h * 0.60f)
                    cubicTo(w * 0.85f, h * 0.82f, w * 0.5f, h * 0.94f, w * 0.5f, h * 0.94f)
                    cubicTo(w * 0.5f, h * 0.94f, w * 0.15f, h * 0.82f, w * 0.15f, h * 0.60f)
                    lineTo(w * 0.15f, h * 0.28f)
                    close()
                }
                drawPath(path, color = color, style = stroke)
                drawCircle(color = color, radius = 2.dp.toPx(), center = Offset(w * 0.5f, h * 0.52f))
            }
            NavDestinations.Analytics -> {
                val sw = 2.dp.toPx()
                drawLine(color = color, start = Offset(w * 0.22f, h * 0.84f), end = Offset(w * 0.22f, h * 0.54f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(color = color, start = Offset(w * 0.50f, h * 0.84f), end = Offset(w * 0.50f, h * 0.22f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(color = color, start = Offset(w * 0.78f, h * 0.84f), end = Offset(w * 0.78f, h * 0.38f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(color = color, start = Offset(w * 0.10f, h * 0.88f), end = Offset(w * 0.90f, h * 0.88f), strokeWidth = sw, cap = StrokeCap.Round)
            }
            NavDestinations.Profile -> {
                drawCircle(color = color, radius = w * 0.22f, center = Offset(w * 0.5f, h * 0.32f), style = stroke)
                val torsoPath = Path().apply {
                    moveTo(w * 0.15f, h * 0.88f)
                    cubicTo(w * 0.18f, h * 0.62f, w * 0.82f, h * 0.62f, w * 0.85f, h * 0.88f)
                }
                drawPath(torsoPath, color = color, style = stroke)
            }
            NavDestinations.Settings -> {
                val sw = 1.9.dp.toPx()
                drawLine(color = color, start = Offset(w * 0.12f, h * 0.36f), end = Offset(w * 0.88f, h * 0.36f), strokeWidth = sw, cap = StrokeCap.Round)
                drawCircle(color = color, radius = 3.dp.toPx(), center = Offset(w * 0.35f, h * 0.36f))
                drawLine(color = color, start = Offset(w * 0.12f, h * 0.68f), end = Offset(w * 0.88f, h * 0.68f), strokeWidth = sw, cap = StrokeCap.Round)
                drawCircle(color = color, radius = 3.dp.toPx(), center = Offset(w * 0.65f, h * 0.68f))
            }
        }
    }
}
