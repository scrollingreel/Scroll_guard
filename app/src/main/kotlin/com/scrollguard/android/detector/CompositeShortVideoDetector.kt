package com.scrollguard.android.detector

import com.scrollguard.core.domain.detector.ShortVideoDetector
import com.scrollguard.core.domain.model.DetectionResult
import com.scrollguard.core.domain.model.DetectorState
import com.scrollguard.core.domain.model.NodeStructureEvidence
import com.scrollguard.core.domain.model.ShortVideoApp
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Composite detector orchestrating platform-specific state machine detectors.
 *
 * Dispatches incoming structural node evidence to [InstagramReelsDetector],
 * [YouTubeShortsDetector], or [FacebookReelsDetector] based on target [ShortVideoApp].
 */
@Singleton
class CompositeShortVideoDetector @Inject constructor(
    private val instagramDetector: InstagramReelsDetector,
    private val youtubeDetector: YouTubeShortsDetector,
    private val facebookDetector: FacebookReelsDetector
) {

    /**
     * Resolves the dedicated [ShortVideoDetector] for [app].
     */
    fun getDetector(app: ShortVideoApp): ShortVideoDetector {
        return when (app) {
            ShortVideoApp.INSTAGRAM -> instagramDetector
            ShortVideoApp.YOUTUBE -> youtubeDetector
            ShortVideoApp.FACEBOOK -> facebookDetector
        }
    }

    /**
     * Dispatches structural hierarchy evidence to the corresponding platform detector.
     */
    fun onNodeHierarchyChanged(
        app: ShortVideoApp,
        evidence: NodeStructureEvidence?,
        eventType: Int,
        timestamp: Long
    ): DetectionResult {
        return getDetector(app).onNodeHierarchyChanged(evidence, eventType, timestamp)
    }

    /**
     * Captures a structural baseline on the target platform upon service connect or restart.
     */
    fun establishBaseline(app: ShortVideoApp, evidence: NodeStructureEvidence?) {
        getDetector(app).establishBaseline(evidence)
    }

    /**
     * Queries the current [DetectorState] of [app].
     */
    fun getState(app: ShortVideoApp): DetectorState {
        return getDetector(app).currentState
    }

    /**
     * Resets detector state for [app], or for all platforms if [app] is null.
     */
    fun reset(app: ShortVideoApp? = null) {
        if (app != null) {
            getDetector(app).reset()
        } else {
            instagramDetector.reset()
            youtubeDetector.reset()
            facebookDetector.reset()
        }
    }
}
