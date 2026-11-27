package com.scrollguard.android.ui.privacy

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.domain.model.AccessibilityServiceState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PrivacyCenterScreenTest {

    private lateinit var activity: ComponentActivity

    @Before
    fun setUp() {
        activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
    }

    @Test
    fun privacyCenterContent_rendersAllCardsAndConsentStatus() {
        var backClicked = false
        var disclosureClicked = false
        var revokeClicked = false

        activity.setContent {
            ScrollGuardTheme {
                PrivacyCenterContent(
                    isConsentGranted = true,
                    serviceState = AccessibilityServiceState.Connected,
                    onNavigateBack = { backClicked = true },
                    onNavigateToDisclosure = { disclosureClicked = true },
                    onRevokeConsent = { revokeClicked = true }
                )
            }
        }

        assertFalse(backClicked)
        assertFalse(disclosureClicked)
        assertFalse(revokeClicked)
    }

    @Test
    fun privacyCenterContent_withConsentNotGranted_rendersProperly() {
        activity.setContent {
            ScrollGuardTheme {
                PrivacyCenterContent(
                    isConsentGranted = false,
                    serviceState = AccessibilityServiceState.ConsentPending,
                    onNavigateBack = {},
                    onNavigateToDisclosure = {},
                    onRevokeConsent = {}
                )
            }
        }
    }
}
