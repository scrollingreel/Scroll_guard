package com.scrollguard.core.domain.overlay

import com.scrollguard.core.domain.model.ShortVideoApp
import kotlinx.coroutines.flow.StateFlow

/**
 * Platform-independent abstraction contract for controlling overlay presentation states.
 */
interface OverlayManager {

    /**
     * Observable stream of current overlay presentation state.
     */
    val presentationState: StateFlow<OverlayPresentationState>

    /**
     * Requests the display or update of the floating counter pill.
     *
     * @param app Target platform being viewed.
     * @param currentCount Current consumption count today.
     * @param dailyLimit Configured daily quota limit.
     * @param isBlocked Whether the daily quota limit has been reached.
     */
    fun showPill(
        app: ShortVideoApp,
        currentCount: Int,
        dailyLimit: Int,
        isBlocked: Boolean = false
    )

    /**
     * Requests the display of the daily limit intervention screen.
     *
     * @param app Target platform where limit was reached.
     * @param currentCount Final consumption count recorded today.
     * @param dailyLimit Configured daily limit.
     * @param isGlobal Whether triggered by global limit cap.
     */
    fun showIntervention(
        app: ShortVideoApp,
        currentCount: Int,
        dailyLimit: Int,
        isGlobal: Boolean = false
    )

    /**
     * Hides the floating counter pill if currently displayed.
     */
    fun hidePill()

    /**
     * Hides the limit intervention overlay if currently displayed.
     */
    fun hideIntervention()

    /**
     * Immediately dismisses and removes all active overlay views.
     */
    fun hideAll()
}
