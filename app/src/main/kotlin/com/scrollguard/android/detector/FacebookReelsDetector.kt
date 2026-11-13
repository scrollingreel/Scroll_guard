package com.scrollguard.android.detector

import com.scrollguard.core.domain.detector.ShortVideoDetector
import com.scrollguard.core.domain.model.DetectionConfidence
import com.scrollguard.core.domain.model.DetectionResult
import com.scrollguard.core.domain.model.DetectorState
import com.scrollguard.core.domain.model.NodeStructureEvidence
import com.scrollguard.core.domain.model.PlatformDetectionConfig
import com.scrollguard.core.domain.model.ShortVideoApp
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Concrete state machine detector for Facebook Reels (`com.facebook.katana`).
 *
 * DETECTION STRATEGY:
 * - Positive matchers: fb_shorts_container, fb_reels_viewer, reels_page_container.
 * - Negative exclusions: Comments flyout dialog, news feed, stories tray, watch card feeds.
 * - Negative override: Score zeroed immediately if comments flyout or general feed detected.
 * - Epoch Replay Protection: Reuses the same eventId for callbacks within the same observation epoch.
 * - Distinct Transitions: Emits a new unique eventId for distinct reels even if < 1s apart.
 * - Cold Start Baseline: Initial observation in Uninitialized state captures baseline without counting.
 */
@Singleton
class FacebookReelsDetector @Inject constructor(
    override val config: PlatformDetectionConfig
) : ShortVideoDetector {

    /**
     * Non-DI constructor using [PlatformDetectionConfig.Default].
     */
    constructor() : this(PlatformDetectionConfig.Default)

    override val targetApp: ShortVideoApp = ShortVideoApp.FACEBOOK

    private var _currentState: DetectorState = DetectorState.Uninitialized
    override val currentState: DetectorState get() = _currentState

    private val sessionToken: String = UUID.randomUUID().toString().take(8)
    private var sessionSequence: Long = 0L

    private var currentEpochFingerprint: String? = null
    private var lastEventId: String? = null

    override fun establishBaseline(evidence: NodeStructureEvidence?) {
        if (evidence == null) {
            _currentState = DetectorState.Idle
            currentEpochFingerprint = null
            return
        }

        if (hasExclusion(evidence)) {
            _currentState = DetectorState.Idle
            currentEpochFingerprint = null
            return
        }

        if (hasPositiveReelsSignature(evidence)) {
            currentEpochFingerprint = StructuralMatcher.computeStructuralFingerprint(evidence)
            _currentState = DetectorState.InShortMode
        } else {
            _currentState = DetectorState.Idle
            currentEpochFingerprint = null
        }
    }

    override fun onNodeHierarchyChanged(
        evidence: NodeStructureEvidence?,
        eventType: Int,
        timestamp: Long
    ): DetectionResult {
        if (evidence == null) {
            _currentState = DetectorState.Idle
            return DetectionResult.Ignored(targetApp, "Empty hierarchy evidence")
        }

        // 1. Strict Negative Exclusion Overrides
        if (StructuralMatcher.hasAnyViewIdSubstring(evidence, *COMMENTS_EXCLUSIONS)) {
            _currentState = DetectorState.CommentsOpen
            return DetectionResult.Ignored(targetApp, "Facebook Reels comments flyout open")
        }

        if (StructuralMatcher.hasAnyViewIdSubstring(evidence, *FEED_EXCLUSIONS)) {
            _currentState = DetectorState.Idle
            return DetectionResult.Ignored(targetApp, "Facebook news feed active")
        }

        if (StructuralMatcher.hasAnyViewIdSubstring(evidence, *STORIES_EXCLUSIONS)) {
            _currentState = DetectorState.Idle
            return DetectionResult.Ignored(targetApp, "Facebook stories tray active")
        }

        if (StructuralMatcher.hasAnyViewIdSubstring(evidence, *WATCH_EXCLUSIONS)) {
            _currentState = DetectorState.Idle
            return DetectionResult.Ignored(targetApp, "Facebook watch feed active")
        }

        // 2. Score Calculation
        val hasContainerId = StructuralMatcher.hasAnyViewIdSubstring(evidence, *REELS_CONTAINERS)
        val hasPagerClass = StructuralMatcher.hasAnyClassName(evidence, *PAGER_CLASSES)
        val isScrollable = evidence.isScrollable || evidence.children.any { it.isScrollable }

        var rawScore = 0.0f
        if (hasContainerId) rawScore += 0.50f
        if (hasPagerClass) rawScore += 0.30f
        if (isScrollable) rawScore += 0.20f

        val confidence = DetectionConfidence.of(rawScore)

        // 3. Ambiguity & Threshold Evaluation
        if (!confidence.isConfident(config)) {
            if (rawScore > 0.0f) {
                return DetectionResult.Unknown(
                    targetApp,
                    confidence,
                    "Ambiguous evidence below confidence threshold ($rawScore < ${config.confidenceThreshold})"
                )
            } else {
                _currentState = DetectorState.Idle
                return DetectionResult.Ignored(targetApp, "No reels signatures detected")
            }
        }

        // 4. Baseline & Epoch Replay Evaluation
        val fingerprint = StructuralMatcher.computeStructuralFingerprint(evidence)

        if (_currentState == DetectorState.Uninitialized) {
            currentEpochFingerprint = fingerprint
            _currentState = DetectorState.InShortMode
            return DetectionResult.Evaluating(targetApp, confidence, "Initial baseline established on Facebook reels")
        }

        if (fingerprint == currentEpochFingerprint && lastEventId != null) {
            // Replay callback for same reels observation epoch
            return DetectionResult.Confirmed(
                app = targetApp,
                eventId = lastEventId!!,
                confidence = confidence,
                timestamp = timestamp
            )
        }

        // 5. Confirmed Distinct Item Transition
        sessionSequence++
        val newEventId = "fb_${sessionToken}_$sessionSequence"
        currentEpochFingerprint = fingerprint
        lastEventId = newEventId
        _currentState = DetectorState.InShortMode

        return DetectionResult.Confirmed(
            app = targetApp,
            eventId = newEventId,
            confidence = confidence,
            timestamp = timestamp
        )
    }

    override fun reset() {
        _currentState = DetectorState.Uninitialized
        currentEpochFingerprint = null
        lastEventId = null
        sessionSequence = 0L
    }

    private fun hasExclusion(evidence: NodeStructureEvidence): Boolean {
        return StructuralMatcher.hasAnyViewIdSubstring(evidence, *COMMENTS_EXCLUSIONS) ||
            StructuralMatcher.hasAnyViewIdSubstring(evidence, *FEED_EXCLUSIONS) ||
            StructuralMatcher.hasAnyViewIdSubstring(evidence, *STORIES_EXCLUSIONS) ||
            StructuralMatcher.hasAnyViewIdSubstring(evidence, *WATCH_EXCLUSIONS)
    }

    private fun hasPositiveReelsSignature(evidence: NodeStructureEvidence): Boolean {
        return StructuralMatcher.hasAnyViewIdSubstring(evidence, *REELS_CONTAINERS) ||
            StructuralMatcher.hasAnyClassName(evidence, *PAGER_CLASSES)
    }

    companion object {
        private val REELS_CONTAINERS = arrayOf(
            "fb_shorts_container",
            "fb_reels_viewer",
            "reels_page_container",
            "reels_action_bar",
            "reels_overlay_container"
        )

        private val PAGER_CLASSES = arrayOf(
            "ViewPager2",
            "RecyclerView",
            "ViewPager"
        )

        private val COMMENTS_EXCLUSIONS = arrayOf(
            "comments_flyout_container",
            "flyout_fragment_container",
            "ufi_container"
        )

        private val FEED_EXCLUSIONS = arrayOf(
            "news_feed_stream",
            "feed_recycler_view",
            "feed_root"
        )

        private val STORIES_EXCLUSIONS = arrayOf(
            "stories_viewer_container",
            "stories_tray"
        )

        private val WATCH_EXCLUSIONS = arrayOf(
            "watch_feed",
            "watch_fragment"
        )
    }
}
