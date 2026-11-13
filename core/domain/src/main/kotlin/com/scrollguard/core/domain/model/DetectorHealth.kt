package com.scrollguard.core.domain.model

/**
 * Health status of an individual platform detector, derived from rolling evaluation metrics.
 */
enum class DetectorHealth {
    /**
     * Detector is operating reliably with consistent high-confidence evaluations.
     */
    Healthy,

    /**
     * Insufficient evaluation sample size or ambiguous evaluation patterns without layout mismatch.
     */
    Unknown,

    /**
     * Frequent low-confidence evaluations or structural layout shifts observed.
     * User may be notified gracefully; detector continues failing safe without over-counting.
     */
    Degraded,

    /**
     * Platform layout changes have permanently broken structural matchers.
     * Host app undergoes breaking UI changes; detector enters safe fallback mode.
     */
    Unavailable
}
