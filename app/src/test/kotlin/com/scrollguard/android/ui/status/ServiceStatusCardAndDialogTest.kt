package com.scrollguard.android.ui.status

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.scrollguard.android.ui.dashboard.QuickLimitAdjustmentDialog
import com.scrollguard.android.ui.dashboard.QuickLimitDialogState
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.domain.model.AccessibilityServiceState
import com.scrollguard.core.domain.model.ShortVideoApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ServiceStatusCardAndDialogTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun serviceStatusCard_connected_togglesDisableInstructions() {
        composeRule.setContent {
            ScrollGuardTheme {
                ServiceStatusCard(
                    serviceState = AccessibilityServiceState.Connected,
                    onReviewDisclosure = {}
                )
            }
        }

        composeRule.onNodeWithText("Active").assertIsDisplayed()
        composeRule.onNodeWithText("Keep active").performClick()
        composeRule.onNodeWithText("Prevent Auto-Disable (One-Time Setup):").assertIsDisplayed()
        composeRule.onNodeWithText("Open App Settings").assertIsDisplayed()
        composeRule.onNodeWithText("How to disable").performClick()
        composeRule.onNodeWithText("How to Disable ScrollGuard Service:").assertIsDisplayed()
        composeRule.onNodeWithText("Hide instructions").performClick()
    }

    @Test
    fun serviceStatusCard_consentPending_firesReviewDisclosureCallback() {
        var reviewClicked = false
        composeRule.setContent {
            ScrollGuardTheme {
                ServiceStatusCard(
                    serviceState = AccessibilityServiceState.ConsentPending,
                    onReviewDisclosure = { reviewClicked = true }
                )
            }
        }

        composeRule.onNodeWithText("Setup Required").assertIsDisplayed()
        composeRule.onNodeWithText("Review Disclosure").performClick()
        assertTrue(reviewClicked)
    }

    @Test
    fun serviceStatusCard_disabledAndDisconnected_renderExpectedBadges() {
        composeRule.setContent {
            ScrollGuardTheme {
                ServiceStatusCard(
                    serviceState = AccessibilityServiceState.DisabledInSettings,
                    onReviewDisclosure = {}
                )
            }
        }

        composeRule.onNodeWithText("Disabled in Settings").assertIsDisplayed()
        composeRule.onNodeWithText("Open Settings to Enable").assertIsDisplayed()
        composeRule.onNodeWithText("Keep it from turning off").performClick()
        composeRule.onNodeWithText("Prevent Auto-Disable (One-Time Setup):").assertIsDisplayed()
    }

    @Test
    fun quickLimitAdjustmentDialog_stepsClampBoundsAndSavesUpdatedValue() {
        var savedApp: ShortVideoApp? = null
        var savedLimit = -1
        var dismissed = false

        composeRule.setContent {
            ScrollGuardTheme {
                QuickLimitAdjustmentDialog(
                    state = QuickLimitDialogState(
                        app = ShortVideoApp.INSTAGRAM,
                        currentLimit = 10
                    ),
                    onSaveLimit = { app, limit ->
                        savedApp = app
                        savedLimit = limit
                    },
                    onDismiss = { dismissed = true }
                )
            }
        }

        composeRule.onNodeWithTag("QuickLimitValueText").assertTextEquals("10")

        // Decrement by 10 should clamp at DashboardViewModel.MIN_LIMIT (5)
        composeRule.onNodeWithText("-10").performClick()
        composeRule.onNodeWithTag("QuickLimitValueText").assertTextEquals("5")

        // Increment +10 then +5 -> 20
        composeRule.onNodeWithText("+10").performClick()
        composeRule.onNodeWithText("+5").performClick()
        composeRule.onNodeWithTag("QuickLimitValueText").assertTextEquals("20")

        composeRule.onNodeWithTag("QuickLimitSaveButton").performClick()
        assertEquals(ShortVideoApp.INSTAGRAM, savedApp)
        assertEquals(20, savedLimit)

        composeRule.onNodeWithTag("QuickLimitCancelButton").performClick()
        assertTrue(dismissed)
    }
}
