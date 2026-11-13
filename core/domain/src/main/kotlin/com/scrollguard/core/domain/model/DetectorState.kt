package com.scrollguard.core.domain.model

/**
 * State of a platform short-video detector finite state machine.
 */
sealed class DetectorState {

    /**
     * Cold start or service restart: initial baseline fingerprint has not yet been established.
     * The detector samples the initial screen without incrementing counts.
     */
    data object Uninitialized : DetectorState()

    /**
     * Target app is in foreground, but user is outside short-video surfaces (e.g. feed, DM, profile).
     */
    data object Idle : DetectorState()

    /**
     * User is actively in the short-video player experience (e.g. Instagram Reels, YouTube Shorts).
     */
    data object InShortMode : DetectorState()

    /**
     * Comments sheet, reply thread, or reaction overlay is currently visible over the video.
     * Scrolling within this sheet must be suppressed and ignored.
     */
    data object CommentsOpen : DetectorState()

    /**
     * Auxiliary dialog or share sheet is active over the video.
     */
    data object DialogActive : DetectorState()
}
