package com.scrollguard.core.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DetectionConfidenceTest {

    @Test
    fun validScoresInstantiateCorrectly() {
        assertEquals(0.0f, DetectionConfidence(0.0f).score, 0.0001f)
        assertEquals(0.75f, DetectionConfidence(0.75f).score, 0.0001f)
        assertEquals(1.0f, DetectionConfidence(1.0f).score, 0.0001f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun negativeScoreThrows() {
        DetectionConfidence(-0.01f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun scoreAboveOneThrows() {
        DetectionConfidence(1.01f)
    }

    @Test
    fun ofHelperClampsValuesSafely() {
        assertEquals(0.0f, DetectionConfidence.of(-0.5f).score, 0.0001f)
        assertEquals(1.0f, DetectionConfidence.of(1.5f).score, 0.0001f)
        assertEquals(0.5f, DetectionConfidence.of(0.5f).score, 0.0001f)
    }

    @Test
    fun isConfidentEvaluatesAgainstDefaultThreshold() {
        val below = DetectionConfidence(0.74f)
        val atThreshold = DetectionConfidence(0.75f)
        val above = DetectionConfidence(0.85f)

        assertFalse(below.isConfident())
        assertTrue(atThreshold.isConfident())
        assertTrue(above.isConfident())
    }

    @Test
    fun isConfidentEvaluatesAgainstPlatformCustomCalibration() {
        val customConfig = PlatformDetectionConfig(confidenceThreshold = 0.80f)
        val score = DetectionConfidence(0.78f)

        // Below custom 0.80 threshold
        assertFalse(score.isConfident(customConfig))
        // But above default 0.75 threshold
        assertTrue(score.isConfident(PlatformDetectionConfig.Default))
    }

    @Test
    fun compareToOrdersByScore() {
        val low = DetectionConfidence(0.3f)
        val high = DetectionConfidence(0.9f)

        assertTrue(low < high)
        assertTrue(high > low)
        assertEquals(0, low.compareTo(DetectionConfidence(0.3f)))
    }
}
