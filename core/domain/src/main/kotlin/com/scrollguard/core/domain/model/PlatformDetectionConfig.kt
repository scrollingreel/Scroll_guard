package com.scrollguard.core.domain.model

/**
 * Platform-specific detection calibration configuration.
 *
 * @property confidenceThreshold Minimum confidence score required to confirm a transition (default 0.75f).
 * @property fastSwipeDebounceMs Minimal duration for temporal debounce if enabled (default 0L, unthrottled).
 */
data class PlatformDetectionConfig(
    val confidenceThreshold: Float = DEFAULT_THRESHOLD,
    val fastSwipeDebounceMs: Long = 0L
) {
    init {
        require(confidenceThreshold in 0.0f..1.0f) {
            "Confidence threshold must be between 0.0 and 1.0, but was: $confidenceThreshold"
        }
        require(fastSwipeDebounceMs >= 0L) {
            "Debounce duration must be non-negative, but was: $fastSwipeDebounceMs"
        }
    }

    companion object {
        const val DEFAULT_THRESHOLD = 0.75f

        val Default = PlatformDetectionConfig()
    }
}
