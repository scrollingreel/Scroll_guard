package com.scrollguard.core.designsystem.component

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChartMathTest {

    @Test
    fun computeScaleMax_roundsUpToCleanThresholds() {
        assertEquals(10, ChartMath.computeScaleMax(0))
        assertEquals(10, ChartMath.computeScaleMax(5))
        assertEquals(10, ChartMath.computeScaleMax(10))
        assertEquals(25, ChartMath.computeScaleMax(11))
        assertEquals(25, ChartMath.computeScaleMax(25))
        assertEquals(50, ChartMath.computeScaleMax(26))
        assertEquals(50, ChartMath.computeScaleMax(50))
        assertEquals(100, ChartMath.computeScaleMax(51))
        assertEquals(100, ChartMath.computeScaleMax(100))
        assertEquals(200, ChartMath.computeScaleMax(142))
        assertEquals(500, ChartMath.computeScaleMax(420))
    }

    @Test
    fun computeSweepAngles_zeroTotal_returnsZeroSweeps() {
        val (ig, yt, fb) = ChartMath.computeSweepAngles(0, 0, 0)
        assertEquals(0f, ig, 0.001f)
        assertEquals(0f, yt, 0.001f)
        assertEquals(0f, fb, 0.001f)
    }

    @Test
    fun computeSweepAngles_equalDistribution_sumsTo360() {
        val (ig, yt, fb) = ChartMath.computeSweepAngles(10, 10, 10)
        assertEquals(120f, ig, 0.001f)
        assertEquals(120f, yt, 0.001f)
        assertEquals(120f, fb, 0.001f)
        assertEquals(360f, ig + yt + fb, 0.001f)
    }

    @Test
    fun computeSweepAngles_asymmetricDistribution_sumsToExactly360() {
        val (ig, yt, fb) = ChartMath.computeSweepAngles(50, 30, 20)
        assertEquals(180f, ig, 0.001f)
        assertEquals(108f, yt, 0.001f)
        assertEquals(72f, fb, 0.001f)
        assertEquals(360f, ig + yt + fb, 0.001f)
    }

    @Test
    fun computeSweepAngles_singlePlatformDominates_givesFullCircle() {
        val (ig, yt, fb) = ChartMath.computeSweepAngles(100, 0, 0)
        assertEquals(360f, ig, 0.001f)
        assertEquals(0f, yt, 0.001f)
        assertEquals(0f, fb, 0.001f)
        assertEquals(360f, ig + yt + fb, 0.001f)
    }

    @Test
    fun computeSweepAngles_arbitraryNumbers_neverNegativeAndAlways360() {
        val testCases = listOf(
            Triple(1, 2, 3),
            Triple(87, 14, 5),
            Triple(1, 999, 0),
            Triple(0, 42, 58)
        )

        for ((igCount, ytCount, fbCount) in testCases) {
            val (ig, yt, fb) = ChartMath.computeSweepAngles(igCount, ytCount, fbCount)
            assertTrue("Instagram sweep must be non-negative", ig >= 0f)
            assertTrue("YouTube sweep must be non-negative", yt >= 0f)
            assertTrue("Facebook sweep must be non-negative", fb >= 0f)
            assertEquals("Sweep sum must equal 360", 360f, ig + yt + fb, 0.001f)
        }
    }
}
