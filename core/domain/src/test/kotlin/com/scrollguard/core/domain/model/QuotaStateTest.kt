package com.scrollguard.core.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM unit tests validating domain models, quota state evaluations,
 * dual limit granularity, and reclaimed time metrics.
 */
class QuotaStateTest {

    private val defaultLimits = UsageLimit(
        instagramLimit = 100,
        youtubeLimit = 75,
        facebookLimit = 50,
        globalLimitEnabled = false,
        globalLimitCount = 150
    )

    @Test
    fun evaluate_normalUrgency_whenBelow80Percent() {
        val state = QuotaState.evaluate(
            app = ShortVideoApp.INSTAGRAM,
            appCount = 50,
            appLimit = 100,
            totalCount = 50,
            limits = defaultLimits
        )

        assertEquals(QuotaState.Urgency.Normal, state.urgency)
        assertFalse(state.isBlocked)
        assertEquals(QuotaState.BlockReason.None, state.blockReason)
        assertEquals(50, state.remainingCount)
    }

    @Test
    fun evaluate_warningUrgency_whenBetween80And99Percent() {
        val state80 = QuotaState.evaluate(
            app = ShortVideoApp.INSTAGRAM,
            appCount = 80,
            appLimit = 100,
            totalCount = 80,
            limits = defaultLimits
        )
        assertEquals(QuotaState.Urgency.Warning, state80.urgency)
        assertFalse(state80.isBlocked)
        assertEquals(20, state80.remainingCount)

        val state99 = QuotaState.evaluate(
            app = ShortVideoApp.INSTAGRAM,
            appCount = 99,
            appLimit = 100,
            totalCount = 99,
            limits = defaultLimits
        )
        assertEquals(QuotaState.Urgency.Warning, state99.urgency)
        assertFalse(state99.isBlocked)
        assertEquals(1, state99.remainingCount)
    }

    @Test
    fun evaluate_exceededUrgencyAndBlocked_whenReachingAppLimit() {
        val state = QuotaState.evaluate(
            app = ShortVideoApp.YOUTUBE,
            appCount = 75,
            appLimit = 75,
            totalCount = 75,
            limits = defaultLimits
        )

        assertEquals(QuotaState.Urgency.Exceeded, state.urgency)
        assertTrue(state.isBlocked)
        assertEquals(QuotaState.BlockReason.AppLimitExceeded, state.blockReason)
        assertEquals(0, state.remainingCount)
    }

    @Test
    fun evaluate_blockedByGlobalLimit_whenAppIsUnderLimitButTotalExceedsGlobal() {
        val globalEnabledLimits = defaultLimits.copy(
            globalLimitEnabled = true,
            globalLimitCount = 120
        )

        // Instagram at 60 (under its 100 limit), but total across apps is 120
        val state = QuotaState.evaluate(
            app = ShortVideoApp.INSTAGRAM,
            appCount = 60,
            appLimit = 100,
            totalCount = 120,
            limits = globalEnabledLimits
        )

        assertTrue(state.isBlocked)
        assertEquals(QuotaState.Urgency.Exceeded, state.urgency)
        assertEquals(QuotaState.BlockReason.GlobalLimitExceeded, state.blockReason)
        assertEquals(40, state.remainingCount)
        assertEquals(120, state.globalLimit)
    }

    @Test
    fun evaluate_globalLimitDisabled_doesNotBlockEvenWhenTotalExceedsGlobalCount() {
        val limits = defaultLimits.copy(
            globalLimitEnabled = false,
            globalLimitCount = 100
        )

        val state = QuotaState.evaluate(
            app = ShortVideoApp.INSTAGRAM,
            appCount = 50,
            appLimit = 100,
            totalCount = 120,
            limits = limits
        )

        assertFalse(state.isBlocked)
        assertNull(state.globalLimit)
        assertEquals(QuotaState.BlockReason.None, state.blockReason)
    }

    @Test
    fun shortVideoApp_fromPackageName_resolvesCorrectly() {
        assertEquals(ShortVideoApp.INSTAGRAM, ShortVideoApp.fromPackageName("com.instagram.android"))
        assertEquals(ShortVideoApp.YOUTUBE, ShortVideoApp.fromPackageName("com.google.android.youtube"))
        assertEquals(ShortVideoApp.FACEBOOK, ShortVideoApp.fromPackageName("com.facebook.katana"))
        assertNull(ShortVideoApp.fromPackageName("com.unknown.app"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun usageLimit_rejectsZeroOrNegativeLimit() {
        UsageLimit(instagramLimit = 0)
    }

    @Test
    fun reclaimedTimeMetrics_calculatesTimeAccurately() {
        // 100 avoided videos * 35s = 3500s -> 58m
        val metrics58m = ReclaimedTimeMetrics(avoidedVideosCount = 100)
        assertEquals(3500L, metrics58m.estimatedSecondsSaved)
        assertEquals(0L, metrics58m.hoursSaved)
        assertEquals(58L, metrics58m.minutesSaved)
        assertEquals("58m", metrics58m.formattedTimeSaved)

        // 200 avoided videos * 35s = 7000s -> 1h 56m
        val metrics1h56m = ReclaimedTimeMetrics(avoidedVideosCount = 200)
        assertEquals(1L, metrics1h56m.hoursSaved)
        assertEquals(56L, metrics1h56m.minutesSaved)
        assertEquals("1h 56m", metrics1h56m.formattedTimeSaved)
    }
}
