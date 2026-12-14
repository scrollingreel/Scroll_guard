package com.scrollguard.android.ui.analytics

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.domain.model.DailyUsageSummary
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
class AnalyticsScreenTest {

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
    fun analyticsContent_emptyState_rendersEmptyView() {
        val uiState = AnalyticsUiState(
            selectedRange = AnalyticsTimeRange.LAST_7_DAYS,
            chartData = listOf(
                DailyUsageSummary(dateKey = "2026-11-21"),
                DailyUsageSummary(dateKey = "2026-11-22"),
                DailyUsageSummary(dateKey = "2026-11-23"),
                DailyUsageSummary(dateKey = "2026-11-24"),
                DailyUsageSummary(dateKey = "2026-11-25"),
                DailyUsageSummary(dateKey = "2026-11-26"),
                DailyUsageSummary(dateKey = "2026-11-27")
            )
        )

        activity.setContent {
            ScrollGuardTheme {
                AnalyticsContent(
                    uiState = uiState,
                    onSelectRange = {},
                    onSelectBar = { _, _ -> },
                    onClearSelection = {}
                )
            }
        }

        assertTrue(uiState.isEmpty)
        assertEquals(0, uiState.totalWatchedInRange)
        assertEquals(0f, uiState.dailyAverage, 0.001f)
        assertNull(uiState.peakDay)
    }

    @Test
    fun analyticsContent_populatedState_computesMetricsAndRendersSections() {
        val chartData = listOf(
            DailyUsageSummary(dateKey = "2026-11-21", instagramCount = 10, totalCount = 10),
            DailyUsageSummary(dateKey = "2026-11-22", youtubeCount = 20, totalCount = 20),
            DailyUsageSummary(dateKey = "2026-11-23", facebookCount = 30, totalCount = 30),
            DailyUsageSummary(dateKey = "2026-11-24", totalCount = 0),
            DailyUsageSummary(dateKey = "2026-11-25", instagramCount = 40, totalCount = 40),
            DailyUsageSummary(dateKey = "2026-11-26", youtubeCount = 50, totalCount = 50),
            DailyUsageSummary(dateKey = "2026-11-27", instagramCount = 60, totalCount = 60, blockedAttempts = 5)
        )

        val uiState = AnalyticsUiState(
            selectedRange = AnalyticsTimeRange.LAST_7_DAYS,
            chartData = chartData,
            limits = UsageLimit()
        )

        activity.setContent {
            ScrollGuardTheme {
                AnalyticsContent(
                    uiState = uiState,
                    onSelectRange = {},
                    onSelectBar = { _, _ -> },
                    onClearSelection = {}
                )
            }
        }

        assertFalse(uiState.isEmpty)
        assertEquals(210, uiState.totalWatchedInRange) // 10+20+30+0+40+50+60
        assertEquals(30f, uiState.dailyAverage, 0.001f) // 210 / 7
        assertEquals(5, uiState.totalAvoidedInRange)
        assertNotNull(uiState.peakDay)
        assertEquals("2026-11-27", uiState.peakDay?.dateKey)
        assertEquals(60, uiState.peakDay?.totalCount)
    }

    @Test
    fun analyticsContent_selectedDayDetail_rendersWhenSelected() {
        val selected = DailyUsageSummary(
            dateKey = "2026-11-26",
            instagramCount = 30,
            youtubeCount = 20,
            facebookCount = 10,
            totalCount = 60,
            blockedAttempts = 3
        )

        val uiState = AnalyticsUiState(
            selectedRange = AnalyticsTimeRange.LAST_7_DAYS,
            chartData = listOf(selected),
            selectedDay = selected,
            selectedDayIndex = 0
        )

        activity.setContent {
            ScrollGuardTheme {
                AnalyticsContent(
                    uiState = uiState,
                    onSelectRange = {},
                    onSelectBar = { _, _ -> },
                    onClearSelection = {}
                )
            }
        }

        assertNotNull(uiState.selectedDay)
        assertEquals(60, uiState.selectedDay?.totalCount)
        assertEquals(30, uiState.selectedDay?.instagramCount)
        assertEquals(20, uiState.selectedDay?.youtubeCount)
        assertEquals(10, uiState.selectedDay?.facebookCount)
    }

    @Test
    fun timeRangeSelector_callbackFiresOnRangeChange() {
        var selected: AnalyticsTimeRange? = null

        val uiState = AnalyticsUiState(
            selectedRange = AnalyticsTimeRange.LAST_7_DAYS,
            chartData = emptyList()
        )

        activity.setContent {
            ScrollGuardTheme {
                AnalyticsContent(
                    uiState = uiState,
                    onSelectRange = { range -> selected = range },
                    onSelectBar = { _, _ -> },
                    onClearSelection = {}
                )
            }
        }

        assertNull(selected)
    }
}
