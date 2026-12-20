package com.scrollguard.android.ui.disclosure

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.domain.model.AccessibilityServiceState
import com.scrollguard.core.domain.repository.AccessibilityStateRepository
import com.scrollguard.core.domain.repository.ConsentRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProminentDisclosureScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun prominentDisclosureContent_displaysRequiredDisclosuresAndHandlesActions() {
        var agreed = false
        var declined = false

        composeRule.setContent {
            ScrollGuardTheme {
                ProminentDisclosureContent(
                    onAgree = { agreed = true },
                    onDecline = { declined = true }
                )
            }
        }

        composeRule.onNodeWithText("Accessibility Permission").assertIsDisplayed()
        composeRule.onNodeWithText("Why ScrollGuard Needs Accessibility").assertIsDisplayed()
        composeRule.onNodeWithText("What We Access").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("What We NEVER Access").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("100% On-Device Privacy Guarantee").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Not Now / Decline").performScrollTo().performClick()
        assertTrue(declined)
        assertFalse(agreed)

        composeRule.onNodeWithText("Agree & Continue").performScrollTo().performClick()
        assertTrue(agreed)
    }

    @Test
    fun prominentDisclosureScreen_declineLeavesConsentFalseAndAgreeGrantsConsent() {
        val consentRepo = FakeConsentRepository()
        val stateRepo = FakeAccessibilityStateRepository()
        val viewModel = AccessibilityViewModel(consentRepo, stateRepo)

        var grantedNav = false
        var declinedNav = false

        composeRule.setContent {
            ScrollGuardTheme {
                ProminentDisclosureScreen(
                    onConsentGrantedNavigate = { grantedNav = true },
                    onConsentDeclinedNavigate = { declinedNav = true },
                    viewModel = viewModel
                )
            }
        }

        composeRule.onNodeWithText("Not Now / Decline").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(declinedNav)
        assertFalse(consentRepo.consentFlow.value)

        composeRule.onNodeWithText("Agree & Continue").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(grantedNav)
        assertTrue(consentRepo.consentFlow.value)
    }

    private class FakeConsentRepository : ConsentRepository {
        val consentFlow = MutableStateFlow(false)
        override fun observeConsentState(): Flow<Boolean> = consentFlow
        override suspend fun isConsentGranted(): Boolean = consentFlow.value
        override suspend fun grantConsent(timestamp: Long) {
            consentFlow.value = true
        }
        override suspend fun revokeConsent() {
            consentFlow.value = false
        }
    }

    private class FakeAccessibilityStateRepository : AccessibilityStateRepository {
        private val state = MutableStateFlow<AccessibilityServiceState>(AccessibilityServiceState.ConsentPending)
        override fun observeServiceState(): Flow<AccessibilityServiceState> = state
        override suspend fun getServiceState(): AccessibilityServiceState = state.value
        override fun updateConnectionState(isConnected: Boolean) {}
    }
}
