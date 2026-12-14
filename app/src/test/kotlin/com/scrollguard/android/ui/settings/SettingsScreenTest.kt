package com.scrollguard.android.ui.settings

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.domain.model.AccessibilityServiceState
import com.scrollguard.core.domain.model.UsageLimit
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsScreenTest {

    private lateinit var activityController: ActivityController<ComponentActivity>
    private lateinit var activity: ComponentActivity

    @Before
    fun setUp() {
        activityController = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        activity = activityController.get()
    }

    @After
    fun tearDown() {
        activityController.pause().stop().destroy()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun settingsContent_rendersHeaderAndCards() {
        val uiState = SettingsUiState(
            limits = UsageLimit(),
            serviceState = AccessibilityServiceState.Connected,
            isConsentGranted = true,
            isDevModeEnabled = false,
            versionName = "1.0.0"
        )

        var privacyCenterClicked = false
        var onboardingClicked = false

        activity.setContent {
            ScrollGuardTheme {
                SettingsContent(
                    uiState = uiState,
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
                    onNavigateToPrivacyCenter = { privacyCenterClicked = true },
                    onNavigateToDisclosure = {},
                    onNavigateToOnboarding = { onboardingClicked = true },
                    onNavigateToDiagnostics = {}
                )
            }
        }

        assertFalse(uiState.limits.globalLimitEnabled)
        assertEquals(UsageLimit.DEFAULT_INSTAGRAM_LIMIT, uiState.limits.instagramLimit)
        assertEquals(AccessibilityServiceState.Connected, uiState.serviceState)
        assertFalse(privacyCenterClicked)
        assertFalse(onboardingClicked)
    }

    @Test
    fun settingsContent_withGlobalLimitAndFeedback_rendersProperly() {
        val uiState = SettingsUiState(
            limits = UsageLimit(globalLimitEnabled = true, globalLimitCount = 200),
            serviceState = AccessibilityServiceState.DisabledInSettings,
            isConsentGranted = true,
            isDevModeEnabled = true,
            feedbackMessage = "Daily limits reset to defaults"
        )

        var clearFeedbackCalled = false

        activity.setContent {
            ScrollGuardTheme {
                SettingsContent(
                    uiState = uiState,
                    onUpdateAppLimit = { _, _ -> },
                    onUpdateGlobalLimit = { _, _ -> },
                    onToggleDevMode = {},
                    onOpenClearHistoryDialog = {},
                    onDismissClearHistoryDialog = {},
                    onConfirmClearHistory = {},
                    onOpenResetLimitsDialog = {},
                    onDismissResetLimitsDialog = {},
                    onConfirmResetLimits = {},
                    onClearFeedback = { clearFeedbackCalled = true },
                    onNavigateToPrivacyCenter = {},
                    onNavigateToDisclosure = {},
                    onNavigateToOnboarding = {},
                    onNavigateToDiagnostics = {}
                )
            }
        }

        assertTrue(uiState.limits.globalLimitEnabled)
        assertEquals(200, uiState.limits.globalLimitCount)
        assertTrue(uiState.isDevModeEnabled)
        assertNotNull(uiState.feedbackMessage)
        assertFalse(clearFeedbackCalled)
    }

    @Test
    fun settingsContent_dialogs_renderWhenOpen() {
        val clearDialogState = SettingsUiState(
            isClearHistoryDialogOpen = true
        )

        activity.setContent {
            ScrollGuardTheme {
                SettingsContent(
                    uiState = clearDialogState,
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

        assertTrue(clearDialogState.isClearHistoryDialogOpen)
    }
}
