package com.scrollguard.android.detector

import com.scrollguard.android.accessibility.PrivacySafeLogger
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

    private val lastLoggedConfirmedEventIds = mutableMapOf<ShortVideoApp, String>()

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

        val diagnosticsEnabled = ringBuffer.isDiagnosticsEnabled()

        val nodesInspected = if (diagnosticsEnabled) StructuralMatcher.countNodes(evidence) else 0
        val structuralFields = if (diagnosticsEnabled) StructuralMatcher.countStructuralFieldsPopulated(evidence) else 0
        val scrollableCount = if (diagnosticsEnabled) StructuralMatcher.countScrollableNodes(evidence) else 0

        val resourceMatchCount = if (!diagnosticsEnabled) 0 else when (app) {
            ShortVideoApp.INSTAGRAM -> StructuralMatcher.countMatchingViewIdSubstrings(
                evidence,
                *InstagramReelsDetector.ALL_KNOWN_RESOURCE_IDS
            )
            ShortVideoApp.YOUTUBE -> StructuralMatcher.countMatchingViewIdSubstrings(
                evidence,
                *YouTubeShortsDetector.ALL_KNOWN_RESOURCE_IDS
            )
            ShortVideoApp.FACEBOOK -> StructuralMatcher.countMatchingViewIdSubstrings(
                evidence,
                *FacebookReelsDetector.ALL_KNOWN_RESOURCE_IDS
            )
        }
        val classMatchCount = if (!diagnosticsEnabled) 0 else when (app) {
            ShortVideoApp.INSTAGRAM -> StructuralMatcher.countMatchingClassNames(
                evidence,
                *InstagramReelsDetector.PAGER_CLASSES
            )
            ShortVideoApp.YOUTUBE -> StructuralMatcher.countMatchingClassNames(
                evidence,
                *YouTubeShortsDetector.PAGER_CLASSES
            )
            ShortVideoApp.FACEBOOK -> StructuralMatcher.countMatchingClassNames(
                evidence,
                *FacebookReelsDetector.PAGER_CLASSES
            )
        }
        val positiveMatchedId = if (!diagnosticsEnabled) null else when (app) {
            ShortVideoApp.INSTAGRAM -> StructuralMatcher.findFirstMatchingViewId(
                evidence,
                *InstagramReelsDetector.REEL_CONTAINERS
            )
            ShortVideoApp.YOUTUBE -> StructuralMatcher.findFirstMatchingViewId(
                evidence,
                *YouTubeShortsDetector.SHORTS_CONTAINERS
            )
            ShortVideoApp.FACEBOOK -> StructuralMatcher.findFirstMatchingViewId(
                evidence,
                *FacebookReelsDetector.REELS_CONTAINERS
            )
        } ?: evidence?.viewIdResourceName

        if (diagnosticsEnabled) {
            val outcomeLabel = result::class.simpleName ?: "Unknown"
            val scoreVal = when (result) {
                is DetectionResult.Confirmed -> result.confidence.score
                is DetectionResult.Unknown -> result.confidence.score
                is DetectionResult.Evaluating -> result.confidence.score
                is DetectionResult.Ignored -> 0.0f
            }
            val reasonText = when (result) {
                is DetectionResult.Confirmed -> "REEL_TRANSITION(${result.eventId})"
                is DetectionResult.Unknown -> result.reason
                is DetectionResult.Evaluating -> result.reason
                is DetectionResult.Ignored -> result.reason
            }
            PrivacySafeLogger.logStructuralTrace(
                "EVAL",
                "app=$app outcome=$outcomeLabel score=${(scoreVal * 100).toInt()}% state=$detectorStateName reason=$reasonText nodes=$nodesInspected fields=$structuralFields resMatch=$resourceMatchCount clsMatch=$classMatchCount scroll=$scrollableCount id=$positiveMatchedId"
            )
        }

        when (result) {
            is DetectionResult.Confirmed -> {
                if (diagnosticsEnabled) {
                    val isReplay = lastLoggedConfirmedEventIds[result.app] == result.eventId
                    lastLoggedConfirmedEventIds[result.app] = result.eventId
                    val reasonCode = if (isReplay) "REEL_ACTIVE_EPOCH" else "REEL_TRANSITION"

                    ringBuffer.recordEvaluationMetrics(
                        outcome = "Confirmed",
                        confidenceScore = result.confidence.score,
                        resourceIdsMatched = resourceMatchCount,
                        classNamesMatched = classMatchCount,
                        zeroConfidenceReason = null
                    )
                    ringBuffer.record(
                        DiagnosticDetectorEvent(
                            app = result.app,
                            timestamp = result.timestamp,
                            eventType = eventType,
                            state = detectorStateName,
                            confidenceScore = result.confidence.score,
                            outcome = "Confirmed",
                            reasonCode = reasonCode,
                            matchedContainerId = positiveMatchedId,
                            nodesInspected = nodesInspected,
                            structuralFieldsPopulated = structuralFields,
                            resourceIdsMatched = resourceMatchCount,
                            classNamesMatched = classMatchCount,
                            scrollableNodesFound = scrollableCount
                        )
                    )
                }

                // Dispatch transactional database update asynchronously
                applicationScope.launch {
                    incrementUsageUseCase(result.app, result.eventId, result.timestamp)
                }
            }

            is DetectionResult.Unknown -> {
                if (diagnosticsEnabled) {
                    val zeroReason = if (result.confidence.score == 0.0f) result.reason else null
                    ringBuffer.recordEvaluationMetrics(
                        outcome = "Unknown",
                        confidenceScore = result.confidence.score,
                        resourceIdsMatched = resourceMatchCount,
                        classNamesMatched = classMatchCount,
                        zeroConfidenceReason = zeroReason
                    )
                    ringBuffer.record(
                        DiagnosticDetectorEvent(
                            app = result.app,
                            timestamp = eventTime,
                            eventType = eventType,
                            state = detectorStateName,
                            confidenceScore = result.confidence.score,
                            outcome = "Unknown",
                            reasonCode = result.reason,
                            matchedContainerId = positiveMatchedId,
                            nodesInspected = nodesInspected,
                            structuralFieldsPopulated = structuralFields,
                            resourceIdsMatched = resourceMatchCount,
                            classNamesMatched = classMatchCount,
                            scrollableNodesFound = scrollableCount,
                            zeroConfidenceReason = zeroReason
                        )
                    )
                }
            }

            is DetectionResult.Ignored -> {
                if (diagnosticsEnabled) {
                    ringBuffer.recordEvaluationMetrics(
                        outcome = "Ignored",
                        confidenceScore = 0.0f,
                        resourceIdsMatched = resourceMatchCount,
                        classNamesMatched = classMatchCount,
                        zeroConfidenceReason = result.reason
                    )
                    ringBuffer.record(
                        DiagnosticDetectorEvent(
                            app = result.app,
                            timestamp = eventTime,
                            eventType = eventType,
                            state = detectorStateName,
                            confidenceScore = 0.0f,
                            outcome = "Ignored",
                            reasonCode = result.reason,
                            matchedContainerId = positiveMatchedId,
                            nodesInspected = nodesInspected,
                            structuralFieldsPopulated = structuralFields,
                            resourceIdsMatched = resourceMatchCount,
                            classNamesMatched = classMatchCount,
                            scrollableNodesFound = scrollableCount,
                            zeroConfidenceReason = result.reason
                        )
                    )
                }
            }

            is DetectionResult.Evaluating -> {
                if (diagnosticsEnabled) {
                    val zeroReason = if (result.confidence.score == 0.0f) result.reason else null
                    ringBuffer.recordEvaluationMetrics(
                        outcome = "Evaluating",
                        confidenceScore = result.confidence.score,
                        resourceIdsMatched = resourceMatchCount,
                        classNamesMatched = classMatchCount,
                        zeroConfidenceReason = zeroReason
                    )
                }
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
        lastLoggedConfirmedEventIds.clear()
        overlayCoordinator.reset()
        ShortVideoApp.entries.forEach { app ->
            compositeDetector.getDetector(app).reset()
        }
    }
}
