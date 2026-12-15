package com.scrollguard.android.navigation

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.scrollguard.android.MainActivity
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NavHostEndToEndIntegrationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun waitForTag(tag: String) {
        composeRule.waitUntil(timeoutMillis = 8_000L) {
            composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(timeoutMillis = 8_000L) {
            composeRule.run {
                try {
                    onNodeWithText(text).fetchSemanticsNode()
                    true
                } catch (_: AssertionError) {
                    false
                }
            }
        }
    }

    @Test
    fun onboardingToDashboard_bottomTabs_privacyCenterDisclosureAndBackStackWorkEndToEnd() {
        waitForTag("OnboardingScreenContent")

        // Step across all 4 Onboarding slides (0 -> 1 -> 2 -> 3) and decline permission to enter Dashboard without granting consent
        repeat(3) {
            composeRule.onNodeWithTag("Onboarding_ContinueButton").performClick()
            composeRule.waitForIdle()
        }
        waitForTag("Onboarding_DeclinePermissionButton")
        composeRule.onNodeWithTag("Onboarding_DeclinePermissionButton").performClick()

        waitForTag("DashboardScreen")
        composeRule.onNodeWithTag("DashboardScreen").assertIsDisplayed()
        composeRule.onNodeWithTag("BottomNav_Dashboard").assertIsDisplayed()
        composeRule.onNodeWithTag("BottomNav_Analytics").assertIsDisplayed()
        composeRule.onNodeWithTag("BottomNav_Profile").assertIsDisplayed()
        composeRule.onNodeWithTag("BottomNav_Settings").assertIsDisplayed()

        // Navigate across tabs including single-top duplicate tap
        composeRule.onNodeWithTag("BottomNav_Analytics").performClick()
        waitForTag("AnalyticsScreen")
        composeRule.onNodeWithTag("BottomNav_Analytics").performClick()
        composeRule.onNodeWithTag("AnalyticsScreen").assertIsDisplayed()

        composeRule.onNodeWithTag("BottomNav_Profile").performClick()
        waitForTag("ProfileScreenContent")
        composeRule.onNodeWithTag("ProfileScreenContent").assertIsDisplayed()

        composeRule.onNodeWithTag("BottomNav_Settings").performClick()
        waitForTag("SettingsScreen")
        composeRule.onNodeWithTag("SettingsScreen").assertIsDisplayed()

        // Settings -> Privacy Center (must hide bottom nav bar)
        composeRule.onNodeWithTag("OpenPrivacyCenterButton").performScrollTo().performClick()
        waitForTag("PrivacyCenterScreen")
        assertTrue(composeRule.onAllNodesWithTag("BottomNav_Dashboard").fetchSemanticsNodes().isEmpty())
        waitForText("Not Granted")

        // Privacy Center -> Disclosure
        composeRule.onNodeWithTag("ReviewDisclosureButton").performScrollTo().performClick()
        waitForText("Accessibility Permission")

        // Back -> Privacy Center -> Settings -> Dashboard
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        waitForTag("PrivacyCenterScreen")

        composeRule.onNodeWithTag("PrivacyCenterBackButton").performScrollTo().performClick()
        composeRule.waitForIdle()
        waitForTag("SettingsScreen")
        composeRule.onNodeWithTag("BottomNav_Dashboard").performClick()
        waitForTag("DashboardScreen")

        // System Back from root Dashboard finishes activity cleanly rather than popping back into Onboarding
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithTag("OnboardingScreenContent").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.activity.isFinishing)
    }

    @Test
    fun skipOnboarding_entersDashboardAndReopeningFromSettingsPreservesState() {
        waitForTag("Onboarding_SkipButton")
        composeRule.onNodeWithTag("Onboarding_SkipButton").performClick()

        waitForTag("DashboardScreen")
        composeRule.onNodeWithTag("BottomNav_Settings").performClick()
        waitForTag("SettingsScreen")

        // Toggle Global Limit switch ON and await DataStore IO commit before navigating
        composeRule.onNodeWithTag("GlobalLimitSwitch").performScrollTo().assertIsOff().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onNodeWithTag("GlobalLimitSwitch")
                .fetchSemanticsNode().config[SemanticsProperties.ToggleableState] == ToggleableState.On
        }
        composeRule.onNodeWithTag("GlobalLimitSwitch").assertIsOn()

        // Reopen Onboarding tutorial from Settings
        composeRule.onNodeWithTag("HowScrollGuardWorksButton").performScrollTo().performClick()
        waitForTag("OnboardingScreenContent")
        assertTrue(composeRule.onAllNodesWithTag("BottomNav_Settings").fetchSemanticsNodes().isEmpty())

        // Skip back to Dashboard, return to Settings, verify GlobalLimitSwitch preference preserved
        composeRule.onNodeWithTag("Onboarding_SkipButton").performClick()
        waitForTag("DashboardScreen")
        composeRule.onNodeWithTag("BottomNav_Settings").performClick()
        waitForTag("SettingsScreen")
        composeRule.onNodeWithTag("GlobalLimitSwitch").performScrollTo()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onNodeWithTag("GlobalLimitSwitch")
                .fetchSemanticsNode().config[SemanticsProperties.ToggleableState] == ToggleableState.On
        }
        composeRule.onNodeWithTag("GlobalLimitSwitch").assertIsOn()
    }
}
