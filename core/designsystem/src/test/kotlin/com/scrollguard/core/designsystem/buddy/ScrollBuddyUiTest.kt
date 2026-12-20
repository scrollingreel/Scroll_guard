package com.scrollguard.core.designsystem.buddy

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import com.scrollguard.core.designsystem.overlay.BlockingScreenState
import com.scrollguard.core.designsystem.overlay.CounterPillState
import com.scrollguard.core.designsystem.overlay.DailyLimitBlockingScreen
import com.scrollguard.core.designsystem.overlay.FloatingCounterPill
import com.scrollguard.core.designsystem.theme.PillBackground
import com.scrollguard.core.designsystem.theme.PillText
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.designsystem.theme.darkScrollGuardColors
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.max
import kotlin.math.min

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp")
class ScrollBuddyUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun scrollBuddy_rendersAllFiveMoodsAndSupportsReducedMotion() {
        composeRule.setContent {
            ScrollGuardTheme {
                Column {
                    ScrollBuddyMood.entries.forEach { mood ->
                        ScrollBuddy(mood = mood, reducedMotion = true)
                    }
                }
            }
        }

        ScrollBuddyMood.entries.forEach { mood ->
            composeRule.onNodeWithText(mood.emoji).assertIsDisplayed()
            composeRule.onNodeWithContentDescription("ScrollBuddy mood: ${mood.moodLabel}. ${mood.message}")
                .assertExists()
        }
    }

    @Test
    fun floatingCounterPill_updatesMoodAndTextReactivelyWithReducedMotionAndFontScale() {
        val state = mutableStateOf(CounterPillState(currentCount = 12, dailyLimit = 100, appName = "Instagram Reels"))

        composeRule.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(density = 2.0f, fontScale = 1.5f)
            ) {
                ScrollGuardTheme {
                    FloatingCounterPill(state = state.value, reducedMotion = true)
                }
            }
        }

        composeRule.onNodeWithText("😄").assertIsDisplayed()
        composeRule.onNodeWithText("12 / 100").assertIsDisplayed()

        composeRule.runOnIdle { state.value = CounterPillState(55, 100, "Instagram Reels") }
        composeRule.onNodeWithText("🙂").assertIsDisplayed()
        composeRule.onNodeWithText("55 / 100").assertIsDisplayed()

        composeRule.runOnIdle { state.value = CounterPillState(78, 100, "Instagram Reels") }
        composeRule.onNodeWithText("😮‍💨").assertIsDisplayed()
        composeRule.onNodeWithText("78 / 100").assertIsDisplayed()

        composeRule.runOnIdle { state.value = CounterPillState(94, 100, "Instagram Reels") }
        composeRule.onNodeWithText("😫").assertIsDisplayed()
        composeRule.onNodeWithText("94 / 100").assertIsDisplayed()

        composeRule.runOnIdle { state.value = CounterPillState(100, 100, "Instagram Reels") }
        composeRule.onNodeWithText("😴").assertIsDisplayed()
        composeRule.onNodeWithText("100 / 100").assertIsDisplayed()
    }

    @Test
    fun cuteEmptyState_displaysMascotAndCopy() {
        composeRule.setContent {
            ScrollGuardTheme {
                CuteEmptyState(
                    title = "No history yet",
                    description = "Watch a short video to see charts.",
                    mood = ScrollBuddyMood.FRESH
                )
            }
        }

        composeRule.onNodeWithText("😄").assertIsDisplayed()
        composeRule.onNodeWithText("Feeling fresh!").assertIsDisplayed()
        composeRule.onNodeWithText("No history yet").assertIsDisplayed()
    }

    @Test
    fun dailyLimitBlockingScreen_showsRestingScrollBuddyAndWorkingButtons() {
        var backClicked = false
        var dashClicked = false

        composeRule.setContent {
            ScrollGuardTheme {
                DailyLimitBlockingScreen(
                    state = BlockingScreenState(
                        appName = "Instagram Reels",
                        dailyLimit = 50,
                        consumedCount = 50,
                        avoidedCountToday = 3,
                        reclaimedTimeFormatted = "1m"
                    ),
                    onBackToFeedClicked = { backClicked = true },
                    onOpenDashboardClicked = { dashClicked = true }
                )
            }
        }

        composeRule.onNodeWithText("😴").assertIsDisplayed()
        composeRule.onNodeWithText("Time for a mindful break.").assertIsDisplayed()
        composeRule.onNodeWithText("Back to Feed").performScrollTo().performClick()
        composeRule.onNodeWithText("Open ScrollGuard Dashboard").performScrollTo().performClick()
        assertTrue(backClicked && dashClicked)
    }

    @Test
    fun darkThemeMoodAccentsAndPillText_meetReadableContrast() {
        val colors = darkScrollGuardColors()
        fun contrastRatio(fg: androidx.compose.ui.graphics.Color, bg: androidx.compose.ui.graphics.Color): Float {
            val l1 = fg.luminance()
            val l2 = bg.luminance()
            return (max(l1, l2) + 0.05f) / (min(l1, l2) + 0.05f)
        }

        // Primary pill text over slate backdrop
        assertTrue(contrastRatio(PillText, PillBackground.copy(alpha = 1f)) >= 7.0f)

        // All mood accents achieve >= 4.5:1 AA contrast against dark surface
        ScrollBuddyMood.entries.forEach { mood ->
            val accent = ScrollBuddyMoodResolver.accentColor(mood, colors)
            val ratio = contrastRatio(accent, colors.surface)
            assertTrue("Contrast too low for $mood accent: $ratio", ratio >= 4.5f)
        }
    }
}
