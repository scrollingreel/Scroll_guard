package com.scrollguard.android.detector

import com.scrollguard.core.domain.model.DetectionResult
import com.scrollguard.core.domain.model.DetectorHealth
import com.scrollguard.core.domain.model.ShortVideoApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.ArrayDeque

/**
 * Independent health observer for a single short-video platform detector.
 *
 * REQUIREMENTS:
 * - Operates independently per app (Instagram, YouTube, Facebook).
 * - Tracks a rolling window of up to [windowCapacity] (default: 50) distinct eligible evaluations.
 * - Enforces state transitions across [DetectorHealth.Healthy], [DetectorHealth.Unknown],
 *   [DetectorHealth.Degraded], and [DetectorHealth.Unavailable].
 * - Employs a hysteresis mechanism ([hysteresisThreshold] consecutive candidate evaluations)
 *   to eliminate status flapping caused by transient noise or rapid navigation.
 * - Thread-safe across concurrent accessibility callbacks.
 */
class PlatformHealthObserver(
    val app: ShortVideoApp,
    val windowCapacity: Int = DEFAULT_WINDOW_CAPACITY,
    val minEvaluationsForDecision: Int = DEFAULT_MIN_EVALUATIONS,
    val hysteresisThreshold: Int = DEFAULT_HYSTERESIS_THRESHOLD
) {
    companion object {
        const val DEFAULT_WINDOW_CAPACITY = 50
        const val DEFAULT_MIN_EVALUATIONS = 10
        const val DEFAULT_HYSTERESIS_THRESHOLD = 5

        private const val HEALTHY_UNKNOWN_RATIO_MAX = 0.15
        private const val DEGRADED_UNKNOWN_RATIO_MAX = 0.40
    }

    private val lock = Any()
    private val evaluationWindow = ArrayDeque<DetectionResult>(windowCapacity)

    private val _health = MutableStateFlow(DetectorHealth.Unknown)
    val health: StateFlow<DetectorHealth> = _health.asStateFlow()

    private var pendingCandidate: DetectorHealth? = null
    private var pendingCandidateCount: Int = 0

    /**
     * Records a detection evaluation outcome and updates the rolling health status with hysteresis.
     */
    fun recordEvaluation(result: DetectionResult) {
        synchronized(lock) {
            if (evaluationWindow.size >= windowCapacity) {
                evaluationWindow.removeFirst()
            }
            evaluationWindow.addLast(result)

            val candidate = evaluateCandidate()
            val current = _health.value

            if (candidate == current) {
                pendingCandidate = null
                pendingCandidateCount = 0
            } else {
                if (candidate == pendingCandidate) {
                    pendingCandidateCount++
                    if (pendingCandidateCount >= hysteresisThreshold) {
                        _health.value = candidate
                        pendingCandidate = null
                        pendingCandidateCount = 0
                    }
                } else {
                    pendingCandidate = candidate
                    pendingCandidateCount = 1
                }
            }
        }
    }

    /**
     * Evaluates the candidate health state based on the current evaluation window.
     */
    private fun evaluateCandidate(): DetectorHealth {
        val total = evaluationWindow.size
        if (total < minEvaluationsForDecision) {
            return DetectorHealth.Unknown
        }

        val unknownCount = evaluationWindow.count { it is DetectionResult.Unknown }
        val unknownRatio = unknownCount.toDouble() / total

        return when {
            unknownRatio <= HEALTHY_UNKNOWN_RATIO_MAX -> DetectorHealth.Healthy
            unknownRatio <= DEGRADED_UNKNOWN_RATIO_MAX -> DetectorHealth.Degraded
            else -> DetectorHealth.Unavailable
        }
    }

    /**
     * Snapshot of the current window evaluation count.
     */
    val currentSampleSize: Int
        get() = synchronized(lock) { evaluationWindow.size }

    /**
     * Snapshot count of unknown/ambiguous evaluations in the active window.
     */
    val currentUnknownCount: Int
        get() = synchronized(lock) { evaluationWindow.count { it is DetectionResult.Unknown } }

    /**
     * Resets the rolling window and health status to [DetectorHealth.Unknown].
     */
    fun reset() {
        synchronized(lock) {
            evaluationWindow.clear()
            pendingCandidate = null
            pendingCandidateCount = 0
            _health.value = DetectorHealth.Unknown
        }
    }
}
