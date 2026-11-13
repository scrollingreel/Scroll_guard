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
 * Concrete state machine detector for YouTube Shorts (`com.google.android.youtube`).
 *
 * DETECTION STRATEGY:
 * - Positive matchers: shorts_container, reel_recycler_view, reel_player_page_view.
 * - Negative exclusions: Engagement panel (comments), 16:9 regular watch player, home/search feeds.
 * - Negative override: Immediate score zeroing if comments or regular player layout matches.
 * - Epoch Replay Protection: Reuses the same eventId for callbacks within the same observation epoch.
 * - Distinct Transitions: Emits a new unique eventId for distinct shorts even if < 1s apart.
 * - Cold Start Baseline: Initial observation in Uninitialized state captures baseline without counting.
 */
@Singleton
class YouTubeShortsDetector @Inject constructor(
    override val config: PlatformDetectionConfig
) : ShortVideoDetector {

    /**
     * Non-DI constructor using [PlatformDetectionConfig.Default].
     */
    constructor() : this(PlatformDetectionConfig.Default)

    override val targetApp: ShortVideoApp = ShortVideoApp.YOUTUBE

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

        if (hasPositiveShortsSignature(evidence)) {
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
            return DetectionResult.Ignored(targetApp, "YouTube Shorts engagement panel / comments open")
        }

        if (StructuralMatcher.hasAnyViewIdSubstring(evidence, *WATCH_PLAYER_EXCLUSIONS)) {
            _currentState = DetectorState.Idle
            return DetectionResult.Ignored(targetApp, "YouTube standard watch player active")
        }

        if (StructuralMatcher.hasAnyViewIdSubstring(evidence, *FEED_EXCLUSIONS)) {
            _currentState = DetectorState.Idle
            return DetectionResult.Ignored(targetApp, "YouTube browse / results feed active")
        }

        if (StructuralMatcher.hasAnyViewIdSubstring(evidence, *SOUND_TRAY_EXCLUSIONS)) {
            _currentState = DetectorState.DialogActive
            return DetectionResult.Ignored(targetApp, "YouTube audio pivot / sound tray active")
        }

        // 2. Score Calculation
        val hasContainerId = StructuralMatcher.hasAnyViewIdSubstring(evidence, *SHORTS_CONTAINERS)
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
                return DetectionResult.Ignored(targetApp, "No shorts signatures detected")
            }
        }

        // 4. Baseline & Epoch Replay Evaluation
        val fingerprint = StructuralMatcher.computeStructuralFingerprint(evidence)

        if (_currentState == DetectorState.Uninitialized) {
            currentEpochFingerprint = fingerprint
            _currentState = DetectorState.InShortMode
            return DetectionResult.Evaluating(targetApp, confidence, "Initial baseline established on shorts")
        }

        if (fingerprint == currentEpochFingerprint && lastEventId != null) {
            // Replay callback for same shorts observation epoch
            return DetectionResult.Confirmed(
                app = targetApp,
                eventId = lastEventId!!,
                confidence = confidence,
                timestamp = timestamp
            )
        }

        // 5. Confirmed Distinct Item Transition
        sessionSequence++
        val newEventId = "yt_${sessionToken}_$sessionSequence"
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
            StructuralMatcher.hasAnyViewIdSubstring(evidence, *WATCH_PLAYER_EXCLUSIONS) ||
            StructuralMatcher.hasAnyViewIdSubstring(evidence, *FEED_EXCLUSIONS) ||
            StructuralMatcher.hasAnyViewIdSubstring(evidence, *SOUND_TRAY_EXCLUSIONS)
    }

    private fun hasPositiveShortsSignature(evidence: NodeStructureEvidence): Boolean {
        return StructuralMatcher.hasAnyViewIdSubstring(evidence, *SHORTS_CONTAINERS) ||
            StructuralMatcher.hasAnyClassName(evidence, *PAGER_CLASSES)
    }

    companion object {
        private val SHORTS_CONTAINERS = arrayOf(
            "reel_recycler_view",
            "shorts_container",
            "reel_player_page_view",
            "shorts_player_container",
            "reel_player_overlay",
            "shorts_actions_container"
        )

        private val PAGER_CLASSES = arrayOf(
            "ViewPager2",
            "RecyclerView",
            "ViewPager"
        )

        private val COMMENTS_EXCLUSIONS = arrayOf(
            "engagement_panel",
            "comment_section",
            "comments_list",
            "comment_thread"
        )

        private val WATCH_PLAYER_EXCLUSIONS = arrayOf(
            "watch_while_layout",
            "player_fragment_container",
            "player_view",
            "youtube_controls"
        )

        private val FEED_EXCLUSIONS = arrayOf(
            "results_recycler_view",
            "feed_view",
            "browse_grid"
        )

        private val SOUND_TRAY_EXCLUSIONS = arrayOf(
            "audio_pivot_panel",
            "sound_tray_container"
        )
    }
}
