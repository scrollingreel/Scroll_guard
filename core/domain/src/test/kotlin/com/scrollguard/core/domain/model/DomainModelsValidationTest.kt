package com.scrollguard.core.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM unit tests validating core domain configuration constraints,
 * enum mappings, immutable summary models, and reclaimed time calculations.
 */
class DomainModelsValidationTest {

    @Test
    fun platformDetectionConfig_defaultAndValidationBounds() {
        val def = PlatformDetectionConfig.Default
        assertEquals(0.75f, def.confidenceThreshold, 0.0001f)
        assertEquals(0L, def.fastSwipeDebounceMs)

        val minValid = PlatformDetectionConfig(confidenceThreshold = 0.0f, fastSwipeDebounceMs = 0L)
        val maxValid = PlatformDetectionConfig(confidenceThreshold = 1.0f, fastSwipeDebounceMs = 250L)
        assertEquals(0.0f, minValid.confidenceThreshold, 0.0001f)
        assertEquals(250L, maxValid.fastSwipeDebounceMs)
    }

    @Test(expected = IllegalArgumentException::class)
    fun platformDetectionConfig_rejectsThresholdAboveOne() {
        PlatformDetectionConfig(confidenceThreshold = 1.01f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun platformDetectionConfig_rejectsNegativeThreshold() {
        PlatformDetectionConfig(confidenceThreshold = -0.05f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun platformDetectionConfig_rejectsNegativeDebounce() {
        PlatformDetectionConfig(fastSwipeDebounceMs = -1L)
    }

    @Test
    fun usageLimit_defaultsAndPlatformMapping() {
        val limits = UsageLimit()
        assertEquals(UsageLimit.DEFAULT_INSTAGRAM_LIMIT, limits.limitFor(ShortVideoApp.INSTAGRAM))
        assertEquals(UsageLimit.DEFAULT_YOUTUBE_LIMIT, limits.limitFor(ShortVideoApp.YOUTUBE))
        assertEquals(UsageLimit.DEFAULT_FACEBOOK_LIMIT, limits.limitFor(ShortVideoApp.FACEBOOK))
        assertFalse(limits.globalLimitEnabled)
        assertEquals(UsageLimit.DEFAULT_GLOBAL_LIMIT, limits.globalLimitCount)
    }

    @Test(expected = IllegalArgumentException::class)
    fun usageLimit_rejectsNonPositiveAppLimit() {
        UsageLimit(instagramLimit = 0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun usageLimit_rejectsNonPositiveGlobalLimit() {
        UsageLimit(globalLimitCount = -10)
    }

    @Test
    fun reclaimedTimeMetrics_calculatesAndFormatsAccurately() {
        val zero = ReclaimedTimeMetrics(0)
        assertEquals(0L, zero.estimatedSecondsSaved)
        assertEquals("0m", zero.formattedTimeSaved)

        val negative = ReclaimedTimeMetrics(-5)
        assertEquals(0L, negative.estimatedSecondsSaved)
        assertEquals("0m", negative.formattedTimeSaved)

        val subHour = ReclaimedTimeMetrics(10)
        assertEquals(350L, subHour.estimatedSecondsSaved)
        assertEquals(0L, subHour.hoursSaved)
        assertEquals(5L, subHour.minutesSaved)
        assertEquals("5m", subHour.formattedTimeSaved)

        val multiHour = ReclaimedTimeMetrics(120)
        assertEquals(4200L, multiHour.estimatedSecondsSaved)
        assertEquals(1L, multiHour.hoursSaved)
        assertEquals(10L, multiHour.minutesSaved)
        assertEquals("1h 10m", multiHour.formattedTimeSaved)
    }

    @Test
    fun shortVideoApp_packageResolutionMatchesOnlySupportedPackages() {
        assertEquals(ShortVideoApp.INSTAGRAM, ShortVideoApp.fromPackageName("com.instagram.android"))
        assertEquals(ShortVideoApp.YOUTUBE, ShortVideoApp.fromPackageName("com.google.android.youtube"))
        assertEquals(ShortVideoApp.FACEBOOK, ShortVideoApp.fromPackageName("com.facebook.katana"))
        assertNull(ShortVideoApp.fromPackageName("com.facebook.orca"))
        assertNull(ShortVideoApp.fromPackageName(""))
        assertNull(ShortVideoApp.fromPackageName("com.android.settings"))
    }

    @Test
    fun summaryAndStructureModels_exposeAccurateDefaultsAndHelpers() {
        val summary = DailyUsageSummary(
            dateKey = "2026-12-14",
            instagramCount = 12,
            youtubeCount = 7,
            facebookCount = 3,
            totalCount = 22
        )
        assertEquals(12, summary.countFor(ShortVideoApp.INSTAGRAM))
        assertEquals(7, summary.countFor(ShortVideoApp.YOUTUBE))
        assertEquals(3, summary.countFor(ShortVideoApp.FACEBOOK))

        val node = NodeStructureEvidence(
            className = "androidx.recyclerview.widget.RecyclerView",
            viewIdResourceName = "com.instagram.android:id/clips_viewer",
            childCount = 2
        )
        assertTrue(node.isVisibleToUser)
        assertEquals(0, node.depth)
        assertTrue(node.children.isEmpty())

        val lifetime = LifetimeUsageSummary()
        val streak = StreakRecord()
        assertEquals(0, lifetime.totalWatched)
        assertEquals(0, streak.currentStreakDays)
        assertNull(streak.lastActiveDateKey)
        assertEquals(4, DetectorHealth.entries.size)
        assertEquals(DetectorState.Uninitialized, DetectorState.Uninitialized)
    }
}
