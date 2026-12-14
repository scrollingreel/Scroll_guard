package com.scrollguard.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp")
class DesignSystemComponentsUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun scrollGuardButton_respectsEnabledStateAndClickCallback() {
        var enabledClicks = 0
        var disabledClicks = 0

        composeRule.setContent {
            ScrollGuardTheme {
                Column {
                    ScrollGuardButton(
                        text = "Primary Action",
                        onClick = { enabledClicks++ },
                        enabled = true
                    )
                    ScrollGuardButton(
                        text = "Disabled Action",
                        onClick = { disabledClicks++ },
                        enabled = false
                    )
                }
            }
        }

        composeRule.onNodeWithText("Primary Action").performClick()
        composeRule.onNodeWithText("Disabled Action").performClick()

        assertEquals(1, enabledClicks)
        assertEquals(0, disabledClicks)
    }

    @Test
    fun scrollGuardDialog_rendersTextAndInvokesConfirmAndDismiss() {
        var confirmed = false
        var dismissed = false

        composeRule.setContent {
            ScrollGuardTheme {
                ScrollGuardDialog(
                    title = "Reset Daily Limits",
                    message = "All app caps return to defaults.",
                    confirmButtonText = "Reset",
                    onConfirm = { confirmed = true },
                    onDismissRequest = { dismissed = true },
                    dismissButtonText = "Cancel",
                    onDismiss = { dismissed = true }
                )
            }
        }

        composeRule.onNodeWithText("Reset Daily Limits").assertIsDisplayed()
        composeRule.onNodeWithText("All app caps return to defaults.").assertIsDisplayed()

        composeRule.onNodeWithText("Cancel").performClick()
        assertTrue(dismissed)
        assertFalse(confirmed)

        composeRule.onNodeWithText("Reset").performClick()
        assertTrue(confirmed)
    }

    @Test
    fun cardsAndEmptyState_renderSemanticsAndHandleActions() {
        var cardClicked = false
        var emptyActionClicked = false

        composeRule.setContent {
            ScrollGuardTheme {
                Column {
                    AppUsageCard(
                        data = AppUsageData(
                            appName = "Instagram Reels",
                            watchedCount = 18,
                            dailyLimit = 50,
                            brandColor = Color.Magenta
                        ),
                        onClick = { cardClicked = true }
                    )
                    MetricCard(
                        data = MetricCardData(
                            title = "Reclaimed Time",
                            value = "14m",
                            trendText = "+12%",
                            trendPositive = true
                        )
                    )
                    EmptyStateView(
                        title = "No Trends Yet",
                        description = "Watch or block shorts to generate stats.",
                        actionText = "Refresh",
                        onActionClicked = { emptyActionClicked = true }
                    )
                }
            }
        }

        composeRule.onNodeWithText("Instagram Reels").performClick()
        assertTrue(cardClicked)

        composeRule.onNodeWithText("RECLAIMED TIME").assertIsDisplayed()
        composeRule.onNodeWithText("14m").assertIsDisplayed()
        composeRule.onNodeWithText("+12%").assertIsDisplayed()

        composeRule.onNodeWithText("No Trends Yet").assertIsDisplayed()
        composeRule.onNodeWithText("Refresh").performClick()
        assertTrue(emptyActionClicked)
    }

    @Test
    fun chartComposables_renderBarAndDonutTagsAndTotal() {
        composeRule.setContent {
            ScrollGuardTheme {
                Column {
                    UsageBarChart(
                        data = listOf(
                            BarChartEntry("2026-12-12", 12),
                            BarChartEntry("2026-12-13", 18)
                        ),
                        dailyLimit = 25
                    )
                    PlatformShareDonut(
                        slices = listOf(
                            DonutSlice("Instagram", 10, Color.Magenta),
                            DonutSlice("YouTube", 5, Color.Red)
                        )
                    )
                }
            }
        }

        composeRule.onNodeWithTag("UsageBarChart").assertExists()
        composeRule.onNodeWithTag("PlatformShareDonut").assertExists()
        composeRule.onNodeWithText("15").assertExists()
    }
}
