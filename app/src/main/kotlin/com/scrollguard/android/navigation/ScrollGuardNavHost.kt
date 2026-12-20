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
import com.scrollguard.android.ui.onboarding.OnboardingScreen
import com.scrollguard.android.ui.onboarding.OnboardingViewModel
import com.scrollguard.android.ui.privacy.PrivacyCenterScreen
import com.scrollguard.android.ui.profile.ProfileScreen
import com.scrollguard.android.ui.settings.SettingsScreen
import androidx.compose.ui.graphics.Color
import com.scrollguard.core.designsystem.component.GlassBackdrop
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
    startDestination: String? = null,
    onboardingViewModel: OnboardingViewModel = hiltViewModel(),
    accessibilityViewModel: AccessibilityViewModel = hiltViewModel(),
    diagnosticViewModel: DiagnosticViewModel = hiltViewModel()
) {
    val onboardingState by onboardingViewModel.uiState.collectAsState()
    val serviceState by accessibilityViewModel.serviceState.collectAsState()
    val healthMap by diagnosticViewModel.healthMap.collectAsState()
    val isDevModeEnabled by diagnosticViewModel.isDevModeEnabled.collectAsState()

    // Loading protection: Avoid route flickering while reading DataStore preferences on cold start
    if (onboardingState.isLoading && startDestination == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(ScrollGuardTheme.colors.background)
        )
        return
    }

    val resolvedStartDestination = startDestination ?: if (onboardingState.isOnboardingCompleted) {
        NavDestinations.Dashboard
    } else {
        NavDestinations.Onboarding
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: resolvedStartDestination

    val isFullScreenDestination = currentRoute in listOf(
        NavDestinations.Onboarding,
        NavDestinations.Disclosure,
        NavDestinations.Diagnostic,
        NavDestinations.PrivacyCenter
    )

    GlassBackdrop(
        modifier = modifier.fillMaxSize(),
        topOrbColor = ScrollGuardTheme.colors.primary,
        bottomOrbColor = ScrollGuardTheme.colors.lavender
    ) {
        Scaffold(
            bottomBar = {
                if (!isFullScreenDestination) {
                    ScrollGuardBottomNavBar(
                        navController = navController,
                        currentRoute = currentRoute
                    )
                }
            },
            containerColor = Color.Transparent,
            modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = resolvedStartDestination,
                modifier = Modifier.padding(innerPadding)
            ) {
            composable(NavDestinations.Onboarding) {
                OnboardingScreen(
                    onNavigateToDisclosure = {
                        navController.navigate(NavDestinations.Disclosure)
                    },
                    onNavigateToDashboard = {
                        navController.navigate(NavDestinations.Dashboard) {
                            popUpTo(NavDestinations.Onboarding) { inclusive = true }
                        }
                    },
                    viewModel = onboardingViewModel
                )
            }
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
                        if (navController.previousBackStackEntry?.destination?.route == NavDestinations.Onboarding) {
                            navController.navigate(NavDestinations.Dashboard) {
                                popUpTo(NavDestinations.Onboarding) { inclusive = true }
                            }
                        } else {
                            navController.popBackStack()
                        }
                    },
                    onConsentDeclinedNavigate = {
                        if (navController.previousBackStackEntry?.destination?.route == NavDestinations.Onboarding) {
                            navController.navigate(NavDestinations.Dashboard) {
                                popUpTo(NavDestinations.Onboarding) { inclusive = true }
                            }
                        } else {
                            navController.popBackStack()
                        }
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
                SettingsScreen(
                    onNavigateToPrivacyCenter = {
                        navController.navigate(NavDestinations.PrivacyCenter)
                    },
                    onNavigateToDisclosure = {
                        navController.navigate(NavDestinations.Disclosure)
                    },
                    onNavigateToOnboarding = {
                        navController.navigate(NavDestinations.Onboarding)
                    },
                    onNavigateToDiagnostics = {
                        navController.navigate(NavDestinations.Diagnostic)
                    }
                )
            }
            composable(NavDestinations.PrivacyCenter) {
                PrivacyCenterScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onNavigateToDisclosure = {
                        navController.navigate(NavDestinations.Disclosure)
                    },
                    viewModel = accessibilityViewModel
                )
            }
        }
        }
    }
}
