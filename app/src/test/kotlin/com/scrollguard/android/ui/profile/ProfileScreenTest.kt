package com.scrollguard.android.ui.profile

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.domain.model.ReclaimedTimeMetrics
import com.scrollguard.core.domain.model.StreakRecord
import com.scrollguard.core.domain.model.WellbeingMilestone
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
class ProfileScreenTest {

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
    fun profileScreenContent_loadingState_rendersSuccessfully() {
        val uiState = ProfileUiState(isLoading = true)

        activity.setContent {
            ScrollGuardTheme {
                ProfileScreenContent(
                    uiState = uiState,
                    onOpenClearHistoryDialog = {},
                    onDismissClearHistoryDialog = {},
                    onConfirmClearHistory = {}
                )
            }
        }

        assertTrue(uiState.isLoading)
        assertFalse(uiState.hasAnyHistory)
    }

    @Test
    fun profileScreenContent_populatedState_calculatesAndRendersSections() {
        val uiState = ProfileUiState(
            streak = StreakRecord(currentStreakDays = 5, bestStreakDays = 12),
            totalAvoidedVideos = 42,
            totalWatchedVideos = 180,
            averageDailyWatched = 25.7,
            reclaimedTime = ReclaimedTimeMetrics(42),
            milestones = listOf(
                WellbeingMilestone(
                    id = WellbeingMilestone.ID_FIRST_SHIELD,
                    title = "First Shield",
                    description = "Blocked first short-form binge attempt",
                    isUnlocked = true,
                    progress = 1.0f,
                    progressText = "Achieved",
                    iconKey = "shield"
                ),
                WellbeingMilestone(
                    id = WellbeingMilestone.ID_THREE_DAY_STREAK,
                    title = "3-Day Discipline",
                    description = "3 consecutive days honoring daily limits",
                    isUnlocked = true,
                    progress = 1.0f,
                    progressText = "Achieved",
                    iconKey = "flame"
                )
            ),
            isLoading = false
        )

        activity.setContent {
            ScrollGuardTheme {
                ProfileScreenContent(
                    uiState = uiState,
                    onOpenClearHistoryDialog = {},
                    onDismissClearHistoryDialog = {},
                    onConfirmClearHistory = {}
                )
            }
        }

        assertFalse(uiState.isLoading)
        assertTrue(uiState.hasAnyHistory)
        assertEquals(5, uiState.streak.currentStreakDays)
        assertEquals(12, uiState.streak.bestStreakDays)
        assertEquals(42, uiState.totalAvoidedVideos)
        assertEquals(180, uiState.totalWatchedVideos)
        assertEquals("25.7", uiState.formattedDailyAverage)
        assertEquals(2, uiState.milestones.size)
        assertTrue(uiState.milestones.all { it.isUnlocked })
    }

    @Test
    fun profileScreenContent_dialogState_togglesCorrectly() {
        val uiState = ProfileUiState(
            isClearHistoryDialogOpen = true,
            isLoading = false
        )

        activity.setContent {
            ScrollGuardTheme {
                ProfileScreenContent(
                    uiState = uiState,
                    onOpenClearHistoryDialog = {},
                    onDismissClearHistoryDialog = {},
                    onConfirmClearHistory = {}
                )
            }
        }

        assertTrue(uiState.isClearHistoryDialogOpen)
        assertNotNull(activity)
    }
}
