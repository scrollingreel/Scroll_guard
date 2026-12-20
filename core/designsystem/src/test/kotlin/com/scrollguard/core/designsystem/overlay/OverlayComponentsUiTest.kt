package com.scrollguard.core.designsystem.overlay

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp")
class OverlayComponentsUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun floatingCounterPill_displaysCountAndScalesAt2xFontSize() {
        composeRule.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(density = 2.0f, fontScale = 2.0f)
            ) {
                ScrollGuardTheme {
                    FloatingCounterPill(
                        state = CounterPillState(
                            currentCount = 12,
                            dailyLimit = 25,
                            appName = "Instagram Reels",
                            urgency = PillUrgency.Normal
                        )
                    )
                }
            }
        }

        composeRule.onNodeWithText("12 / 25").assertIsDisplayed()
        composeRule.onNodeWithText("ScrollGuard: 12 of 25 videos watched", substring = true).assertExists()
    }

    @Test
    fun counterPillState_calculatesUrgencyThresholdsAccurately() {
        assertEquals(PillUrgency.Normal, CounterPillState(7, 10).urgency)
        assertEquals(PillUrgency.Warning, CounterPillState(8, 10).urgency)
        assertEquals(PillUrgency.Warning, CounterPillState(9, 10).urgency)
        assertEquals(PillUrgency.Exceeded, CounterPillState(10, 10).urgency)
        assertEquals(PillUrgency.Exceeded, CounterPillState(15, 10).urgency)
    }

    @Test
    fun dailyLimitBlockingScreen_perAppMode_displaysSummaryAndFiresEscapeCallbacks() {
        var backToFeedClicked = false
        var openDashboardClicked = false

        val state = BlockingScreenState(
            appName = "YouTube Shorts",
            dailyLimit = 20,
            consumedCount = 20,
            avoidedCountToday = 3,
            reclaimedTimeFormatted = "1m",
            isGlobalLimit = false
        )

        composeRule.setContent {
            ScrollGuardTheme {
                DailyLimitBlockingScreen(
                    state = state,
                    onBackToFeedClicked = { backToFeedClicked = true },
                    onOpenDashboardClicked = { openDashboardClicked = true }
                )
            }
        }

        composeRule.onNodeWithText("Daily YouTube Shorts Limit Reached").assertIsDisplayed()
        composeRule.onNodeWithText("20 / 20").assertIsDisplayed()
        composeRule.onNodeWithText("1m").assertIsDisplayed()
        composeRule.onNodeWithText("Back to Feed").performScrollTo().performClick()
        assertTrue(backToFeedClicked)

        composeRule.onNodeWithText("Open ScrollGuard Dashboard").performScrollTo().performClick()
        assertTrue(openDashboardClicked)
    }

    @Test
    fun dailyLimitBlockingScreen_globalMode_displaysAggregateNotice() {
        val state = BlockingScreenState(
            appName = "Instagram Reels",
            dailyLimit = 50,
            consumedCount = 50,
            avoidedCountToday = 5,
            reclaimedTimeFormatted = "2m",
            isGlobalLimit = true
        )

        composeRule.setContent {
            ScrollGuardTheme {
                DailyLimitBlockingScreen(
                    state = state,
                    onBackToFeedClicked = {},
                    onOpenDashboardClicked = {}
                )
            }
        }

        composeRule.onNodeWithText("Daily Short Video Limit Reached").assertIsDisplayed()
        composeRule.onNodeWithText(
            "You've watched 50 short videos across all apps today. Take a mindful pause."
        ).assertIsDisplayed()
    }
}
