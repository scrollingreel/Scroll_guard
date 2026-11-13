package com.scrollguard.core.domain.model

/**
 * Result outcome of an accessibility node hierarchy evaluation.
 */
sealed class DetectionResult {

    abstract val app: ShortVideoApp

    /**
     * A confirmed short-video transition meeting or exceeding the platform confidence threshold.
     *
     * @param app Target platform.
     * @param eventId Opaque unique transition identifier (reused for identical observation epochs).
     * @param confidence Calibrated confidence score.
     * @param timestamp System epoch timestamp of the detection.
     */
    data class Confirmed(
        override val app: ShortVideoApp,
        val eventId: String,
        val confidence: DetectionConfidence,
        val timestamp: Long
    ) : DetectionResult()

    /**
     * Ambiguous, conflicting, or low-confidence structural signals.
     *
     * MUST NOT increment counters or trigger blocking overlays.
     *
     * @param app Target platform.
     * @param confidence Calibrated confidence score.
     * @param reason Human-readable diagnostic reason (e.g. "Conflicting comments overlay").
     */
    data class Unknown(
        override val app: ShortVideoApp,
        val confidence: DetectionConfidence,
        val reason: String
    ) : DetectionResult()

    /**
     * Intermediate transition in progress (e.g. swipe active, waiting for settling).
     *
     * @param app Target platform.
     * @param confidence Preliminary confidence score.
     * @param reason Diagnostic explanation.
     */
    data class Evaluating(
        override val app: ShortVideoApp,
        val confidence: DetectionConfidence,
        val reason: String
    ) : DetectionResult()

    /**
     * Non-short video experience or explicit negative exclusion triggered.
     *
     * @param app Target platform.
     * @param reason Negative matcher reason (e.g. "Main feed tab active", "Comments sheet opened").
     */
    data class Ignored(
        override val app: ShortVideoApp,
        val reason: String
    ) : DetectionResult()
}
