package com.scrollguard.android.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.navigation.compose.rememberNavController
import com.scrollguard.android.ui.disclosure.AccessibilityViewModel
import com.scrollguard.android.ui.disclosure.ProminentDisclosureScreen
import com.scrollguard.android.ui.status.ServiceStatusCard
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme

/**
 * Top-level Navigation Host for ScrollGuard.
 *
 * Configures the application navigation graph with primary destinations and
 * incorporates the Prominent Disclosure onboarding and live Accessibility Service status card.
 */
@Composable
fun ScrollGuardNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    startDestination: String = NavDestinations.Dashboard,
    accessibilityViewModel: AccessibilityViewModel = hiltViewModel()
) {
    val serviceState by accessibilityViewModel.serviceState.collectAsState()

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        composable(NavDestinations.Dashboard) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ScrollGuardTheme.colors.background)
                    .padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Dashboard",
                        style = ScrollGuardTheme.typography.titleLarge,
                        color = ScrollGuardTheme.colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "ScrollGuard digital wellbeing overview",
                        style = ScrollGuardTheme.typography.bodyMedium,
                        color = ScrollGuardTheme.colors.textSecondary,
                        modifier = Modifier.padding(top = 8.dp)
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    ServiceStatusCard(
                        serviceState = serviceState,
                        onReviewDisclosure = {
                            navController.navigate(NavDestinations.Disclosure)
                        }
                    )
                }
            }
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
