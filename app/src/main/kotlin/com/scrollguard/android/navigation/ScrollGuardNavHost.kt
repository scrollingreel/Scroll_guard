package com.scrollguard.android.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme

/**
 * Top-level Navigation Host for ScrollGuard.
 *
 * Configures the application navigation graph with the primary destinations.
 * In Phase 2, displays clean placeholder screen shells using ScrollGuardTheme tokens.
 */
@Composable
fun ScrollGuardNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    startDestination: String = NavDestinations.Dashboard
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        composable(NavDestinations.Dashboard) {
            DestinationShell(
                title = "Dashboard",
                subtitle = "ScrollGuard digital wellbeing overview"
            )
        }
        composable(NavDestinations.Analytics) {
            DestinationShell(
                title = "Analytics",
                subtitle = "Short video consumption insights"
            )
        }
        composable(NavDestinations.Profile) {
            DestinationShell(
                title = "Profile",
                subtitle = "Account and device settings"
            )
        }
        composable(NavDestinations.Settings) {
            DestinationShell(
                title = "Settings",
                subtitle = "Platform limits and preferences"
            )
        }
    }
}

@Composable
private fun DestinationShell(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ScrollGuardTheme.colors.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = ScrollGuardTheme.typography.titleLarge,
                color = ScrollGuardTheme.colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = ScrollGuardTheme.typography.bodyMedium,
                color = ScrollGuardTheme.colors.textSecondary,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}
