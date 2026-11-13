package com.scrollguard.core.domain.model

/**
 * Normalized confidence evaluation score for short-video transitions.
 *
 * Values range strictly from 0.0f (no match or excluded) to 1.0f (perfect structural match).
 */
data class DetectionConfidence(
    val score: Float
) : Comparable<DetectionConfidence> {

    init {
        require(score in 0.0f..1.0f) {
            "Confidence score must be in range [0.0, 1.0], but was: $score"
        }
    }

    /**
     * Evaluates whether this confidence meets or exceeds the platform calibration threshold.
     */
    fun isConfident(config: PlatformDetectionConfig = PlatformDetectionConfig.Default): Boolean {
        return score >= config.confidenceThreshold
    }

    override fun compareTo(other: DetectionConfidence): Int {
        return score.compareTo(other.score)
    }

    companion object {
        val ZERO = DetectionConfidence(0.0f)
        val DEFAULT_THRESHOLD = DetectionConfidence(PlatformDetectionConfig.DEFAULT_THRESHOLD)
        val MAX = DetectionConfidence(1.0f)

        fun of(score: Float): DetectionConfidence {
            return DetectionConfidence(score.coerceIn(0.0f, 1.0f))
        }
    }
}
