package com.scrollguard.core.domain.overlay

import com.scrollguard.core.domain.model.ShortVideoApp

/**
 * Immutable state representing the visual presentation mode of the overlay system.
 *
 * ZERO-PII GUARANTEE:
 * Contains strictly app enum, counts, and limit flags. Zero raw user text, titles, or captions.
 */
sealed interface OverlayPresentationState {

    /**
     * Overlay is completely hidden and not rendered.
     */
    data object Hidden : OverlayPresentationState

    /**
     * Floating counter pill is visible over a confirmed short-video surface.
     *
     * @param app Active platform being viewed.
     * @param currentCount Number of videos consumed today on this platform.
     * @param dailyLimit Daily quota limit for this platform.
     * @param isBlocked Whether the daily limit has been reached.
     */
    data class Pill(
        val app: ShortVideoApp,
        val currentCount: Int,
        val dailyLimit: Int,
        val isBlocked: Boolean = false
    ) : OverlayPresentationState {
        val remainingCount: Int
            get() = (dailyLimit - currentCount).coerceAtLeast(0)

        val progressRatio: Float
            get() = if (dailyLimit > 0) (currentCount.toFloat() / dailyLimit).coerceAtLeast(0f) else 0f
    }

    /**
     * Daily limit intervention overlay is visible.
     *
     * @param app Active platform where intervention triggered.
     * @param currentCount Consumption count recorded today.
     * @param dailyLimit Configured daily quota limit.
     * @param isGlobal Whether triggered by the global daily limit cap.
     */
    data class Intervention(
        val app: ShortVideoApp,
        val currentCount: Int,
        val dailyLimit: Int,
        val isGlobal: Boolean = false
    ) : OverlayPresentationState
}
