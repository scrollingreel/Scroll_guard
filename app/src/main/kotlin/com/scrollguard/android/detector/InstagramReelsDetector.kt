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
 * Concrete state machine detector for Instagram Reels (`com.instagram.android`).
 *
 * DETECTION STRATEGY:
 * - Positive matchers: clips viewer container IDs, ReboundViewPager/ViewPager2 classes.
 * - Negative exclusions: Comments bottom sheet, DMs, feed recycler, profile, dialogs.
 * - Negative override: Any exclusion signal immediately resets score to 0.0 and returns Ignored.
 * - Epoch Replay Protection: Reuses the same eventId for callbacks within the same observation epoch.
 * - Distinct Transitions: Emits a new unique eventId for distinct items even if < 1s apart.
 * - Cold Start Baseline: Initial observation in Uninitialized state captures baseline without counting.
 */
@Singleton
class InstagramReelsDetector @Inject constructor(
    override val config: PlatformDetectionConfig
) : ShortVideoDetector {

    /**
     * Non-DI constructor using [PlatformDetectionConfig.Default].
     */
    constructor() : this(PlatformDetectionConfig.Default)

    override val targetApp: ShortVideoApp = ShortVideoApp.INSTAGRAM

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

        if (hasPositiveReelSignature(evidence)) {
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
        if (StructuralMatcher.hasAnyViewIdSubstring(evidence, *COMMENT_EXCLUSIONS)) {
            _currentState = DetectorState.CommentsOpen
            return DetectionResult.Ignored(targetApp, "Instagram comments sheet open")
        }

        if (StructuralMatcher.hasAnyViewIdSubstring(evidence, *DM_EXCLUSIONS)) {
            _currentState = DetectorState.Idle
            return DetectionResult.Ignored(targetApp, "Instagram direct messages active")
        }

        if (StructuralMatcher.hasAnyViewIdSubstring(evidence, *FEED_EXCLUSIONS)) {
            _currentState = DetectorState.Idle
            return DetectionResult.Ignored(targetApp, "Instagram feed active")
        }

        if (StructuralMatcher.hasAnyViewIdSubstring(evidence, *PROFILE_EXCLUSIONS)) {
            _currentState = DetectorState.Idle
            return DetectionResult.Ignored(targetApp, "Instagram profile or search active")
        }

        if (StructuralMatcher.hasAnyViewIdSubstring(evidence, *DIALOG_EXCLUSIONS)) {
            _currentState = DetectorState.DialogActive
            return DetectionResult.Ignored(targetApp, "Instagram dialog or action sheet active")
        }

        // 2. Score Calculation
        val hasContainerId = StructuralMatcher.hasAnyViewIdSubstring(evidence, *REEL_CONTAINERS)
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
                return DetectionResult.Ignored(targetApp, "No reel signatures detected")
            }
        }

        // 4. Baseline & Epoch Replay Evaluation
        val fingerprint = StructuralMatcher.computeStructuralFingerprint(evidence)

        if (_currentState == DetectorState.Uninitialized) {
            currentEpochFingerprint = fingerprint
            _currentState = DetectorState.InShortMode
            return DetectionResult.Evaluating(targetApp, confidence, "Initial baseline established on reel")
        }

        if (fingerprint == currentEpochFingerprint && lastEventId != null) {
            // Replay / static callback for same reel observation epoch
            return DetectionResult.Confirmed(
                app = targetApp,
                eventId = lastEventId!!,
                confidence = confidence,
                timestamp = timestamp
            )
        }

        // 5. Confirmed Distinct Item Transition
        sessionSequence++
        val newEventId = "ig_${sessionToken}_$sessionSequence"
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
        return StructuralMatcher.hasAnyViewIdSubstring(evidence, *COMMENT_EXCLUSIONS) ||
            StructuralMatcher.hasAnyViewIdSubstring(evidence, *DM_EXCLUSIONS) ||
            StructuralMatcher.hasAnyViewIdSubstring(evidence, *FEED_EXCLUSIONS) ||
            StructuralMatcher.hasAnyViewIdSubstring(evidence, *PROFILE_EXCLUSIONS) ||
            StructuralMatcher.hasAnyViewIdSubstring(evidence, *DIALOG_EXCLUSIONS)
    }

    private fun hasPositiveReelSignature(evidence: NodeStructureEvidence): Boolean {
        return StructuralMatcher.hasAnyViewIdSubstring(evidence, *REEL_CONTAINERS) ||
            StructuralMatcher.hasAnyClassName(evidence, *PAGER_CLASSES)
    }

    companion object {
        private val REEL_CONTAINERS = arrayOf(
            "clips_viewer",
            "reel_viewer_container",
            "layout_clips_item_container",
            "reels_viewer_pager",
            "clips_video_container"
        )

        private val PAGER_CLASSES = arrayOf(
            "ViewPager2",
            "ReboundViewPager",
            "RecyclerView"
        )

        private val COMMENT_EXCLUSIONS = arrayOf(
            "bottom_sheet_container",
            "comments_recycler_view",
            "comment_thread",
            "comment_composer"
        )

        private val DM_EXCLUSIONS = arrayOf(
            "direct_thread_layout",
            "direct_message_list",
            "message_composer"
        )

        private val FEED_EXCLUSIONS = arrayOf(
            "feed_tab",
            "feed_recycler_view",
            "stories_tray"
        )

        private val PROFILE_EXCLUSIONS = arrayOf(
            "profile_tab",
            "user_profile_header",
            "search_results"
        )

        private val DIALOG_EXCLUSIONS = arrayOf(
            "action_sheet_container",
            "dialog_container"
        )
    }
}
