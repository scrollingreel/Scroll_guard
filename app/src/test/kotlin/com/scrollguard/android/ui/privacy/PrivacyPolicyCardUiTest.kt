package com.scrollguard.android.ui.privacy

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.domain.model.AccessibilityServiceState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PrivacyPolicyCardUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun privacyCenter_displaysPrivacyPolicyAndRetentionSectionAndConsentGuidance() {
        composeRule.setContent {
            ScrollGuardTheme {
                PrivacyCenterContent(
                    isConsentGranted = true,
                    serviceState = AccessibilityServiceState.Connected,
                    onNavigateBack = {},
                    onNavigateToDisclosure = {},
                    onRevokeConsent = {}
                )
            }
        }

        composeRule.onNodeWithText("Privacy Policy & Retention").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(
            "ScrollGuard operates 100% on-device with zero analytics SDKs, zero cloud servers, and Android cloud backup disabled."
        ).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Revoke Consent").performScrollTo().assertIsDisplayed()
    }
}
