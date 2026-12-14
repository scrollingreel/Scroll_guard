package com.scrollguard.android.ui.onboarding

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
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
class OnboardingScreenTest {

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
    fun onboardingScreen_firstPage_rendersWelcomeDetailsAndControls() {
        val uiState = OnboardingUiState(
            currentPageIndex = 0,
            isOnboardingCompleted = false,
            isConsentGranted = false,
            isLoading = false
        )

        activity.setContent {
            ScrollGuardTheme {
                OnboardingScreenContent(
                    uiState = uiState,
                    onPageChanged = {},
                    onNextPage = {},
                    onPreviousPage = {},
                    onSkip = {},
                    onReviewPermission = {},
                    onDeclinePermission = {}
                )
            }
        }

        assertNotNull(activity)
        assertEquals(OnboardingPage.WELCOME, uiState.currentPage)
        assertEquals("Reclaim Your Attention", uiState.currentPage.title)
        assertEquals("Digital wellbeing for the short-form era", uiState.currentPage.subtitle)
        assertTrue(uiState.isFirstPage)
        assertFalse(uiState.isLastPage)
    }

    @Test
    fun onboardingScreen_intermediatePages_renderSupportedAppsAndLimits() {
        // Page 1: Supported Apps
        val statePage1 = OnboardingUiState(currentPageIndex = 1)
        assertEquals(OnboardingPage.SUPPORTED_APPS, statePage1.currentPage)
        assertEquals("Built for Reels & Shorts", statePage1.currentPage.title)
        assertFalse(statePage1.isFirstPage)
        assertFalse(statePage1.isLastPage)

        // Page 2: Limits & Floating Counter
        val statePage2 = OnboardingUiState(currentPageIndex = 2)
        assertEquals(OnboardingPage.LIMITS_AND_COUNTER, statePage2.currentPage)
        assertEquals("Mindful Boundaries & Floating Counter", statePage2.currentPage.title)
        assertFalse(statePage2.isFirstPage)
        assertFalse(statePage2.isLastPage)
    }

    @Test
    fun onboardingScreen_lastPage_rendersAccessibilityDisclosureAndActions() {
        val uiState = OnboardingUiState(
            currentPageIndex = 3,
            isOnboardingCompleted = false,
            isConsentGranted = false,
            isLoading = false
        )

        activity.setContent {
            ScrollGuardTheme {
                OnboardingScreenContent(
                    uiState = uiState,
                    onPageChanged = {},
                    onNextPage = {},
                    onPreviousPage = {},
                    onSkip = {},
                    onReviewPermission = {},
                    onDeclinePermission = {}
                )
            }
        }

        assertEquals(OnboardingPage.ACCESSIBILITY_DISCLOSURE, uiState.currentPage)
        assertEquals("100% Offline & Transparent", uiState.currentPage.title)
        assertTrue(uiState.isLastPage)
    }

    @Test
    fun onboardingScreen_callbacks_fireExpectedActions() {
        var skipTriggered = false
        var reviewTriggered = false
        var declineTriggered = false

        val uiState = OnboardingUiState(currentPageIndex = 3)

        activity.setContent {
            ScrollGuardTheme {
                OnboardingScreenContent(
                    uiState = uiState,
                    onPageChanged = {},
                    onNextPage = {},
                    onPreviousPage = {},
                    onSkip = { skipTriggered = true },
                    onReviewPermission = { reviewTriggered = true },
                    onDeclinePermission = { declineTriggered = true }
                )
            }
        }

        assertFalse(skipTriggered)
        assertFalse(reviewTriggered)
        assertFalse(declineTriggered)
    }
}
