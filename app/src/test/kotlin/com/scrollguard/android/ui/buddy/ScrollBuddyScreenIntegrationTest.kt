package com.scrollguard.android.ui.buddy

import android.content.Context
import android.view.WindowManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.scrollguard.android.overlay.AccessibilityOverlayManager
import com.scrollguard.android.overlay.OverlayCoordinator
import com.scrollguard.android.ui.analytics.AnalyticsContent
import com.scrollguard.android.ui.analytics.AnalyticsUiState
import com.scrollguard.android.ui.dashboard.DashboardContent
import com.scrollguard.android.ui.dashboard.DashboardUiState
import com.scrollguard.android.ui.profile.ProfileScreenContent
import com.scrollguard.android.ui.profile.ProfileUiState
import com.scrollguard.core.designsystem.buddy.ScrollBuddyMood
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.domain.model.DailyUsageSummary
import com.scrollguard.core.domain.model.QuotaState
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.model.StreakRecord
import com.scrollguard.core.domain.model.UsageLimit
import com.scrollguard.core.domain.model.WellbeingMilestone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ScrollBuddyScreenIntegrationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun dashboardContent_displaysMoodMatchingPerAppAndGlobalLimits() {
        val state = DashboardUiState(
            todaySummary = DailyUsageSummary(
                dateKey = "2026-12-20",
                instagramCount = 50,
                youtubeCount = 28,
                facebookCount = 0,
                totalCount = 78
            ),
            limits = UsageLimit(
                globalLimitEnabled = true,
                globalLimitCount = 100
            )
        )
        assertEquals(ScrollBuddyMood.GETTING_TIRED, state.buddyMood)

        composeRule.setContent {
            ScrollGuardTheme {
                DashboardContent(
                    uiState = state,
                    onAdjustLimit = {},
                    onSaveLimit = { _, _ -> },
                    onDismissLimit = {},
                    onReviewDisclosure = {},
                    onOpenDiagnostics = {}
                )
            }
        }

        composeRule.onNodeWithText("Getting a little tired...").assertIsDisplayed()
        composeRule.onNodeWithText("78").assertIsDisplayed()
    }

    @Test
    fun analyticsEmptyState_rendersCuteEmptyStateWithFreshBuddy() {
        composeRule.setContent {
            ScrollGuardTheme {
                AnalyticsContent(
                    uiState = AnalyticsUiState(isLoading = false, chartData = emptyList()),
                    onSelectRange = {},
                    onSelectBar = { _, _ -> },
                    onClearSelection = {}
                )
            }
        }

        composeRule.onNodeWithText("No usage history yet").assertIsDisplayed()
        composeRule.onNodeWithText("Feeling fresh!").assertIsDisplayed()
    }

    @Test
    fun profileScreen_celebratesUnlockedMilestonesWithScrollBuddy() {
        val state = ProfileUiState(
            isLoading = false,
            streak = StreakRecord(currentStreakDays = 4, bestStreakDays = 7),
            milestones = listOf(
                WellbeingMilestone(
                    id = "m1",
                    title = "First Mindful Day",
                    description = "Stayed under limits",
                    isUnlocked = true,
                    progress = 1.0f,
                    progressText = "Achieved",
                    iconKey = "streak"
                )
            )
        )

        composeRule.setContent {
            ScrollGuardTheme {
                ProfileScreenContent(
                    uiState = state,
                    onOpenClearHistoryDialog = {},
                    onDismissClearHistoryDialog = {},
                    onConfirmClearHistory = {}
                )
            }
        }

        composeRule.onNodeWithText("Celebrating 1 milestones!").assertIsDisplayed()
        composeRule.onNodeWithText("On fire").assertIsDisplayed()
    }

    @Test
    fun overlayCoordinator_selectsGlobalCapWhenGlobalIsLimitingQuota() {
        val limits = UsageLimit(
            instagramLimit = 20,
            youtubeLimit = 50,
            facebookLimit = 20,
            globalLimitEnabled = true,
            globalLimitCount = 50
        )
        // Global 46/50 (92%, 4 left) is tighter than Instagram 5/20 (25%, 15 left)
        val globalTighter = QuotaState.evaluate(
            app = ShortVideoApp.INSTAGRAM,
            appCount = 5,
            appLimit = 20,
            totalCount = 46,
            limits = limits
        )
        assertEquals(46 to 50, OverlayCoordinator.resolveEffectivePillQuota(globalTighter))

        // App 18/20 (90%, 2 left) is tighter than Global 18/50 (36%, 32 left)
        val appTighter = QuotaState.evaluate(
            app = ShortVideoApp.INSTAGRAM,
            appCount = 18,
            appLimit = 20,
            totalCount = 18,
            limits = limits
        )
        assertEquals(18 to 20, OverlayCoordinator.resolveEffectivePillQuota(appTighter))
    }

    @Test
    fun pillWindowParams_remainStrictlyNonTouchableAndNonFocusable() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val params = AccessibilityOverlayManager.createPillLayoutParams(context)
        assertEquals(WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, params.type)
        assertTrue((params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE) != 0)
        assertTrue((params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE) != 0)
    }
}
