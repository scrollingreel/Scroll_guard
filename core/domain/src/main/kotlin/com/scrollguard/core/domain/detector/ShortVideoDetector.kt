package com.scrollguard.core.domain.detector

import com.scrollguard.core.domain.model.DetectionResult
import com.scrollguard.core.domain.model.DetectorState
import com.scrollguard.core.domain.model.NodeStructureEvidence
import com.scrollguard.core.domain.model.PlatformDetectionConfig
import com.scrollguard.core.domain.model.ShortVideoApp

/**
 * Contract for platform-specific short-video detection state machines.
 */
interface ShortVideoDetector {

    /**
     * Target platform managed by this detector.
     */
    val targetApp: ShortVideoApp

    /**
     * Current state of the detector finite state machine.
     */
    val currentState: DetectorState

    /**
     * Platform-specific calibration configuration.
     */
    val config: PlatformDetectionConfig

    /**
     * Evaluates an immutable structural snapshot of the active window hierarchy.
     *
     * @param evidence Structural container snapshot (zero text/PII).
     * @param eventType Accessibility event type triggering the evaluation.
     * @param timestamp System epoch timestamp of the event.
     * @return [DetectionResult] indicating Confirmed, Unknown, Evaluating, or Ignored.
     */
    fun onNodeHierarchyChanged(
        evidence: NodeStructureEvidence?,
        eventType: Int,
        timestamp: Long
    ): DetectionResult

    /**
     * Captures an ephemeral structural baseline without incrementing counts,
     * used upon service connection or cold start to prevent spurious initial counts.
     */
    fun establishBaseline(evidence: NodeStructureEvidence?)

    /**
     * Resets the state machine back to [DetectorState.Uninitialized] or [DetectorState.Idle].
     */
    fun reset()
}
