package com.scrollguard.android.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.scrollguard.android.ui.analytics.AnalyticsScreen
import com.scrollguard.android.ui.dashboard.DashboardScreen
import com.scrollguard.android.ui.diagnostic.DiagnosticCard
import com.scrollguard.android.ui.diagnostic.DiagnosticScreen
import com.scrollguard.android.ui.diagnostic.DiagnosticViewModel
import com.scrollguard.android.ui.disclosure.AccessibilityViewModel
import com.scrollguard.android.ui.disclosure.ProminentDisclosureScreen
import com.scrollguard.android.ui.profile.ProfileScreen
import com.scrollguard.android.ui.status.ServiceStatusCard
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme

/**
 * Top-level Navigation Host for ScrollGuard.
 *
 * Configures the application navigation graph with primary destinations,
 * Prominent Disclosure onboarding, Accessibility Service status, Diagnostic Developer Mode,
 * and a unified bottom navigation bar.
 */
@Composable
fun ScrollGuardNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    startDestination: String = NavDestinations.Dashboard,
    accessibilityViewModel: AccessibilityViewModel = hiltViewModel(),
    diagnosticViewModel: DiagnosticViewModel = hiltViewModel()
) {
    val serviceState by accessibilityViewModel.serviceState.collectAsState()
    val healthMap by diagnosticViewModel.healthMap.collectAsState()
    val isDevModeEnabled by diagnosticViewModel.isDevModeEnabled.collectAsState()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: startDestination

    val isFullScreenDestination = currentRoute in listOf(
        NavDestinations.Disclosure,
        NavDestinations.Diagnostic
    )

    Scaffold(
        bottomBar = {
            if (!isFullScreenDestination) {
                ScrollGuardBottomNavBar(
                    navController = navController,
                    currentRoute = currentRoute
                )
            }
        },
        containerColor = ScrollGuardTheme.colors.background,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(NavDestinations.Dashboard) {
                DashboardScreen(
                    onReviewDisclosure = {
                        navController.navigate(NavDestinations.Disclosure)
                    },
                    onOpenDiagnostics = {
                        navController.navigate(NavDestinations.Diagnostic)
                    }
                )
            }
            composable(NavDestinations.Disclosure) {
                ProminentDisclosureScreen(
                    onConsentGrantedNavigate = {
                        navController.popBackStack()
                    },
                    onConsentDeclinedNavigate = {
                        navController.popBackStack()
                    },
                    viewModel = accessibilityViewModel
                )
            }
            composable(NavDestinations.Diagnostic) {
                DiagnosticScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    viewModel = diagnosticViewModel
                )
            }
            composable(NavDestinations.Analytics) {
                AnalyticsScreen()
            }
            composable(NavDestinations.Profile) {
                ProfileScreen()
            }
            composable(NavDestinations.Settings) {
                DestinationShell(
                    title = "Settings",
                    subtitle = "Daily limits and preference controls"
                )
            }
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
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                style = ScrollGuardTheme.typography.titleLarge,
                color = ScrollGuardTheme.colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = subtitle,
                style = ScrollGuardTheme.typography.bodyMedium,
                color = ScrollGuardTheme.colors.textSecondary
            )
        }
    }
}
