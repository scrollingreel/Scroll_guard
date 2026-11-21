package com.scrollguard.android.detector

import com.scrollguard.android.di.ApplicationScope
import com.scrollguard.android.overlay.OverlayCoordinator
import com.scrollguard.core.data.diagnostic.DiagnosticEventRingBuffer
import com.scrollguard.core.domain.accessibility.ShortVideoEventConsumer
import com.scrollguard.core.domain.model.DetectionResult
import com.scrollguard.core.domain.model.DiagnosticDetectorEvent
import com.scrollguard.core.domain.model.NodeStructureEvidence
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.usecase.IncrementUsageUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * End-to-end detection pipeline coordinating structural evaluation, platform health telemetry,
 * diagnostic event recording, transactional usage increment persistence, and overlay presentation.
 *
 * PIPELINE GUARANTEES:
 * - Thread Safety: Accessibility callbacks execute synchronously on the main accessibility thread,
 *   while Room persistence transactions are dispatched into [applicationScope].
 * - Event Idempotency: Duplicate transitions within the same observation epoch reuse identical eventIds
 *   and are rejected by SQLite uniqueness without double-counting.
 * - Golden Rule (DECISION-003): [DetectionResult.Unknown] and [DetectionResult.Ignored] outcomes
 *   never increment usage counters.
 * - Overlay Presentation: Evaluated outcomes are dispatched to [OverlayCoordinator] to display the
 *   floating counter pill strictly during confirmed short-video viewports.
 * - Privacy: Diagnostic events logged to [ringBuffer] strictly exclude private user content,
 *   captions, URLs, and creator IDs.
 */
@Singleton
class ShortVideoDetectionPipeline @Inject constructor(
    private val compositeDetector: CompositeShortVideoDetector,
    private val incrementUsageUseCase: IncrementUsageUseCase,
    private val healthManager: DetectorHealthManager,
    private val ringBuffer: DiagnosticEventRingBuffer,
    private val overlayCoordinator: OverlayCoordinator,
    @ApplicationScope private val applicationScope: CoroutineScope
) : ShortVideoEventConsumer {

    /**
     * Secondary constructor for unit testing without an [OverlayCoordinator].
     */
    constructor(
        compositeDetector: CompositeShortVideoDetector,
        incrementUsageUseCase: IncrementUsageUseCase,
        healthManager: DetectorHealthManager,
        ringBuffer: DiagnosticEventRingBuffer,
        applicationScope: CoroutineScope
    ) : this(
        compositeDetector = compositeDetector,
        incrementUsageUseCase = incrementUsageUseCase,
        healthManager = healthManager,
        ringBuffer = ringBuffer,
        overlayCoordinator = OverlayCoordinator.createNoOp(applicationScope),
        applicationScope = applicationScope
    )

    /**
     * Implements [ShortVideoEventConsumer] for legacy accessibility routing without pre-extracted evidence.
     */
    override fun onShortVideoEvent(app: ShortVideoApp, eventType: Int, eventTime: Long) {
        onEvent(app, eventType, eventTime, null)
    }

    /**
     * Processes an incoming accessibility event with its extracted [NodeStructureEvidence].
     */
    fun onEvent(
        app: ShortVideoApp,
        eventType: Int,
        eventTime: Long,
        evidence: NodeStructureEvidence?
    ): DetectionResult {
        val result = compositeDetector.onNodeHierarchyChanged(app, evidence, eventType, eventTime)

        // Update independent platform health observer
        healthManager.recordEvaluation(app, result)

        val detectorStateName = compositeDetector.getDetector(app).currentState::class.simpleName ?: "Unknown"

        when (result) {
            is DetectionResult.Confirmed -> {
                // Record in diagnostic ring buffer (strictly zero PII)
                ringBuffer.record(
                    DiagnosticDetectorEvent(
                        app = result.app,
                        timestamp = result.timestamp,
                        eventType = eventType,
                        state = detectorStateName,
                        confidenceScore = result.confidence.score,
                        outcome = "Confirmed",
                        reasonCode = "REEL_TRANSITION",
                        matchedContainerId = evidence?.viewIdResourceName
                    )
                )

                // Dispatch transactional database update asynchronously
                applicationScope.launch {
                    incrementUsageUseCase(result.app, result.eventId, result.timestamp)
                }
            }

            is DetectionResult.Unknown -> {
                ringBuffer.record(
                    DiagnosticDetectorEvent(
                        app = result.app,
                        timestamp = eventTime,
                        eventType = eventType,
                        state = detectorStateName,
                        confidenceScore = result.confidence.score,
                        outcome = "Unknown",
                        reasonCode = result.reason,
                        matchedContainerId = evidence?.viewIdResourceName
                    )
                )
            }

            is DetectionResult.Ignored -> {
                ringBuffer.record(
                    DiagnosticDetectorEvent(
                        app = result.app,
                        timestamp = eventTime,
                        eventType = eventType,
                        state = detectorStateName,
                        confidenceScore = 0.0f,
                        outcome = "Ignored",
                        reasonCode = result.reason,
                        matchedContainerId = evidence?.viewIdResourceName
                    )
                )
            }

            is DetectionResult.Evaluating -> {
                // In-flight debounce; no diagnostic record or database write
            }
        }

        // Notify overlay coordinator of the evaluated outcome
        overlayCoordinator.onDetectionResult(result)

        return result
    }

    /**
     * Establishes cold-start / reconnection baseline to avoid false initial counts.
     */
    fun establishBaseline(app: ShortVideoApp, evidence: NodeStructureEvidence?) {
        compositeDetector.getDetector(app).establishBaseline(evidence)
    }

    /**
     * Resets detection states across all platforms (e.g. on service disconnect).
     */
    fun resetAll() {
        overlayCoordinator.reset()
        ShortVideoApp.entries.forEach { app ->
            compositeDetector.getDetector(app).reset()
        }
    }
}
