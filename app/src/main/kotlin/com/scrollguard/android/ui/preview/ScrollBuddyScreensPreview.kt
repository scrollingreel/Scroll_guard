package com.scrollguard.android.ui.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.scrollguard.android.ui.analytics.AnalyticsContent
import com.scrollguard.android.ui.analytics.AnalyticsUiState
import com.scrollguard.android.ui.dashboard.DashboardContent
import com.scrollguard.android.ui.dashboard.DashboardUiState
import com.scrollguard.android.ui.profile.ProfileScreenContent
import com.scrollguard.android.ui.profile.ProfileUiState
import com.scrollguard.android.ui.settings.SettingsContent
import com.scrollguard.android.ui.settings.SettingsUiState
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.domain.model.AccessibilityServiceState
import com.scrollguard.core.domain.model.DailyUsageSummary
import com.scrollguard.core.domain.model.StreakRecord
import com.scrollguard.core.domain.model.UsageLimit
import com.scrollguard.core.domain.model.WellbeingMilestone

@Preview(name = "Dashboard — ScrollBuddy", showBackground = true, backgroundColor = 0xFF0A0E17)
@Composable
private fun DashboardScrollBuddyPreview() {
    ScrollGuardTheme {
        DashboardContent(
            uiState = DashboardUiState(
                todaySummary = DailyUsageSummary(
                    dateKey = "2026-12-20",
                    instagramCount = 24,
                    youtubeCount = 18,
                    facebookCount = 0,
                    totalCount = 42,
                    blockedAttempts = 3
                ),
                limits = UsageLimit(globalLimitEnabled = true, globalLimitCount = 100),
                streak = StreakRecord(currentStreakDays = 5, bestStreakDays = 9),
                serviceState = AccessibilityServiceState.Connected
            ),
            onAdjustLimit = {},
            onSaveLimit = { _, _ -> },
            onDismissLimit = {},
            onReviewDisclosure = {},
            onOpenDiagnostics = {}
        )
    }
}

@Preview(name = "Analytics — ScrollBuddy", showBackground = true, backgroundColor = 0xFF0A0E17)
@Composable
private fun AnalyticsScrollBuddyPreview() {
    ScrollGuardTheme {
        AnalyticsContent(
            uiState = AnalyticsUiState(
                chartData = listOf(
                    DailyUsageSummary("2026-12-18", instagramCount = 20, youtubeCount = 15, totalCount = 35),
                    DailyUsageSummary("2026-12-19", instagramCount = 30, youtubeCount = 22, totalCount = 52),
                    DailyUsageSummary("2026-12-20", instagramCount = 18, youtubeCount = 12, totalCount = 30)
                ),
                limits = UsageLimit(globalLimitEnabled = true, globalLimitCount = 100)
            ),
            onSelectRange = {},
            onSelectBar = { _, _ -> },
            onClearSelection = {}
        )
    }
}

@Preview(name = "Profile — ScrollBuddy", showBackground = true, backgroundColor = 0xFF0A0E17)
@Composable
private fun ProfileScrollBuddyPreview() {
    ScrollGuardTheme {
        ProfileScreenContent(
            uiState = ProfileUiState(
                streak = StreakRecord(currentStreakDays = 5, bestStreakDays = 10),
                totalWatchedVideos = 140,
                totalAvoidedVideos = 12,
                milestones = listOf(
                    WellbeingMilestone(
                        id = "m1",
                        title = "Mindful Starter",
                        description = "Complete 1 day under limit",
                        isUnlocked = true,
                        progress = 1.0f,
                        progressText = "Achieved",
                        iconKey = "streak"
                    )
                )
            ),
            onOpenClearHistoryDialog = {},
            onDismissClearHistoryDialog = {},
            onConfirmClearHistory = {}
        )
    }
}

@Preview(name = "Settings — ScrollBuddy", showBackground = true, backgroundColor = 0xFF0A0E17)
@Composable
private fun SettingsScrollBuddyPreview() {
    ScrollGuardTheme {
        SettingsContent(
            uiState = SettingsUiState(
                isLoading = false,
                serviceState = AccessibilityServiceState.Connected,
                versionName = "1.0.0"
            ),
            onUpdateAppLimit = { _, _ -> },
            onUpdateGlobalLimit = { _, _ -> },
            onToggleDevMode = {},
            onOpenClearHistoryDialog = {},
            onDismissClearHistoryDialog = {},
            onConfirmClearHistory = {},
            onOpenResetLimitsDialog = {},
            onDismissResetLimitsDialog = {},
            onConfirmResetLimits = {},
            onClearFeedback = {},
            onNavigateToPrivacyCenter = {},
            onNavigateToDisclosure = {},
            onNavigateToOnboarding = {},
            onNavigateToDiagnostics = {}
        )
    }
}
