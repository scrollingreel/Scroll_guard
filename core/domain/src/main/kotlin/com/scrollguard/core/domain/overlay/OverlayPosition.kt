package com.scrollguard.core.domain.overlay

/**
 * Alignment anchors for overlay positioning without Android SDK dependencies.
 */
enum class OverlayGravity {
    TopStart,
    TopCenter,
    TopEnd,
    BottomStart,
    BottomCenter,
    BottomEnd
}

/**
 * Responsive coordinate and anchor position for floating overlays.
 *
 * @param x Horizontal offset in density-independent units (dp).
 * @param y Vertical offset in density-independent units (dp).
 * @param gravity Alignment anchor relative to display bounds.
 */
data class OverlayPosition(
    val x: Int = 16,
    val y: Int = 48,
    val gravity: OverlayGravity = OverlayGravity.TopEnd
)
