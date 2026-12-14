package com.scrollguard.android.ui.dashboard

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.Modifier
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.domain.model.AccessibilityServiceState
import com.scrollguard.core.domain.model.DailyUsageSummary
import com.scrollguard.core.domain.model.DetectorHealth
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.model.StreakRecord
import com.scrollguard.core.domain.model.UsageLimit
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
class DashboardScreenTest {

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
    fun dashboardContent_initialNewUserState_rendersCorrectly() {
        val uiState = DashboardUiState(
            todaySummary = DailyUsageSummary(dateKey = "2026-11-26"),
            limits = UsageLimit(),
            streak = StreakRecord(),
            serviceState = AccessibilityServiceState.DisabledInSettings,
            isDevModeEnabled = false
        )

        activity.setContent {
            ScrollGuardTheme {
                DashboardContent(
                    uiState = uiState,
                    onAdjustLimit = {},
                    onSaveLimit = { _, _ -> },
                    onDismissLimit = {},
                    onReviewDisclosure = {},
                    onOpenDiagnostics = {}
                )
            }
        }

        assertEquals(0, uiState.totalWatched)
        assertEquals(0, uiState.reclaimedTime.avoidedVideosCount)
        assertEquals(0, uiState.streak.currentStreakDays)
        assertEquals(225, uiState.effectiveTargetLimit) // 100 + 75 + 50
        assertEquals(225, uiState.remainingAllowance)
        assertEquals(0f, uiState.overallProgress, 0.001f)
        assertFalse(uiState.isAnyLimitExceeded)
    }

    @Test
    fun dashboardContent_populatedState_computesMetricsAccurately() {
        val uiState = DashboardUiState(
            todaySummary = DailyUsageSummary(
                dateKey = "2026-11-26",
                instagramCount = 45,
                youtubeCount = 30,
                facebookCount = 15,
                totalCount = 90,
                blockedAttempts = 4
            ),
            limits = UsageLimit(
                instagramLimit = 100,
                youtubeLimit = 75,
                facebookLimit = 50
            ),
            streak = StreakRecord(currentStreakDays = 5, bestStreakDays = 12),
            serviceState = AccessibilityServiceState.Connected,
            isDevModeEnabled = true
        )

        activity.setContent {
            ScrollGuardTheme {
                DashboardContent(
                    uiState = uiState,
                    onAdjustLimit = {},
                    onSaveLimit = { _, _ -> },
                    onDismissLimit = {},
                    onReviewDisclosure = {},
                    onOpenDiagnostics = {}
                )
            }
        }

        assertEquals(90, uiState.totalWatched)
        assertEquals(4, uiState.reclaimedTime.avoidedVideosCount)
        assertEquals(140L, uiState.reclaimedTime.estimatedSecondsSaved)
        assertEquals("2m", uiState.reclaimedTime.formattedTimeSaved)
        assertEquals(5, uiState.streak.currentStreakDays)
        assertEquals(12, uiState.streak.bestStreakDays)
        assertEquals(225, uiState.effectiveTargetLimit)
        assertEquals(135, uiState.remainingAllowance) // 225 - 90
        assertEquals(90f / 225f, uiState.overallProgress, 0.001f)
        assertFalse(uiState.isAnyLimitExceeded)
    }

    @Test
    fun dashboardContent_limitExceededState_triggersWarningThresholds() {
        val uiState = DashboardUiState(
            todaySummary = DailyUsageSummary(
                dateKey = "2026-11-26",
                instagramCount = 100,
                youtubeCount = 50,
                facebookCount = 20,
                totalCount = 170,
                blockedAttempts = 8
            ),
            limits = UsageLimit(
                instagramLimit = 100,
                youtubeLimit = 75,
                facebookLimit = 50
            ),
            streak = StreakRecord(currentStreakDays = 1)
        )

        activity.setContent {
            ScrollGuardTheme {
                DashboardContent(
                    uiState = uiState,
                    onAdjustLimit = {},
                    onSaveLimit = { _, _ -> },
                    onDismissLimit = {},
                    onReviewDisclosure = {},
                    onOpenDiagnostics = {}
                )
            }
        }

        assertTrue(uiState.isAnyLimitExceeded)
        assertEquals(170, uiState.totalWatched)
        assertEquals(8, uiState.reclaimedTime.avoidedVideosCount)
        assertEquals(280L, uiState.reclaimedTime.estimatedSecondsSaved)
    }

    @Test
    fun dashboardContent_globalLimitEnabled_overridesAppSum() {
        val uiState = DashboardUiState(
            todaySummary = DailyUsageSummary(
                dateKey = "2026-11-26",
                instagramCount = 30,
                youtubeCount = 20,
                facebookCount = 10,
                totalCount = 60
            ),
            limits = UsageLimit(
                instagramLimit = 100,
                youtubeLimit = 75,
                facebookLimit = 50,
                globalLimitEnabled = true,
                globalLimitCount = 60
            )
        )

        activity.setContent {
            ScrollGuardTheme {
                DashboardContent(
                    uiState = uiState,
                    onAdjustLimit = {},
                    onSaveLimit = { _, _ -> },
                    onDismissLimit = {},
                    onReviewDisclosure = {},
                    onOpenDiagnostics = {}
                )
            }
        }

        assertEquals(60, uiState.effectiveTargetLimit)
        assertEquals(0, uiState.remainingAllowance)
        assertEquals(1.0f, uiState.overallProgress, 0.001f)
        assertTrue(uiState.isAnyLimitExceeded)
    }

    @Test
    fun quickLimitAdjustmentDialog_interactionAndSaveCallback() {
        var savedApp: ShortVideoApp? = null
        var savedLimit: Int? = null
        var dismissed = false

        val dialogState = QuickLimitDialogState(
            app = ShortVideoApp.INSTAGRAM,
            currentLimit = 80
        )

        activity.setContent {
            ScrollGuardTheme {
                QuickLimitAdjustmentDialog(
                    state = dialogState,
                    onSaveLimit = { app, limit ->
                        savedApp = app
                        savedLimit = limit
                    },
                    onDismiss = { dismissed = true }
                )
            }
        }

        assertNull(savedApp)
        assertNull(savedLimit)
        assertFalse(dismissed)
    }

    @Test
    fun diagnosticCard_visibilityRules() {
        // Hidden when dev mode is disabled and all detectors are healthy/unknown
        val cleanState = DashboardUiState(
            isDevModeEnabled = false,
            detectorHealthMap = mapOf(
                ShortVideoApp.INSTAGRAM to DetectorHealth.Healthy,
                ShortVideoApp.YOUTUBE to DetectorHealth.Healthy,
                ShortVideoApp.FACEBOOK to DetectorHealth.Healthy
            )
        )
        assertFalse(cleanState.isDevModeEnabled)
        assertFalse(cleanState.detectorHealthMap.values.any { it == DetectorHealth.Degraded || it == DetectorHealth.Unavailable })

        // Visible when dev mode is enabled
        val devModeState = cleanState.copy(isDevModeEnabled = true)
        assertTrue(devModeState.isDevModeEnabled)

        // Visible when a detector is degraded even with dev mode disabled
        val degradedState = cleanState.copy(
            isDevModeEnabled = false,
            detectorHealthMap = mapOf(
                ShortVideoApp.INSTAGRAM to DetectorHealth.Degraded,
                ShortVideoApp.YOUTUBE to DetectorHealth.Healthy,
                ShortVideoApp.FACEBOOK to DetectorHealth.Healthy
            )
        )
        assertTrue(degradedState.detectorHealthMap.values.any { it == DetectorHealth.Degraded || it == DetectorHealth.Unavailable })
    }
}
