package com.scrollguard.android.detector

import com.scrollguard.core.domain.model.DetectionConfidence
import com.scrollguard.core.domain.model.DetectionResult
import com.scrollguard.core.domain.model.DetectorHealth
import com.scrollguard.core.domain.model.ShortVideoApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PlatformHealthObserverTest {

    private lateinit var observer: PlatformHealthObserver
    private lateinit var healthManager: DetectorHealthManager

    @Before
    fun setUp() {
        observer = PlatformHealthObserver(
            app = ShortVideoApp.INSTAGRAM,
            windowCapacity = 50,
            minEvaluationsForDecision = 10,
            hysteresisThreshold = 5
        )
        healthManager = DetectorHealthManager()
    }

    private fun confirmedResult(app: ShortVideoApp = ShortVideoApp.INSTAGRAM) =
        DetectionResult.Confirmed(
            app = app,
            eventId = "evt-${System.nanoTime()}",
            confidence = DetectionConfidence(0.95f),
            timestamp = 1000L
        )

    private fun unknownResult(app: ShortVideoApp = ShortVideoApp.INSTAGRAM) =
        DetectionResult.Unknown(
            app = app,
            confidence = DetectionConfidence(0.40f),
            reason = "ambiguous structure"
        )

    private fun ignoredResult(app: ShortVideoApp = ShortVideoApp.INSTAGRAM) =
        DetectionResult.Ignored(
            app = app,
            reason = "feed exclusion"
        )

    @Test
    fun initialStateIsUnknown() {
        assertEquals(DetectorHealth.Unknown, observer.health.value)
        assertEquals(0, observer.currentSampleSize)
    }

    @Test
    fun remainsUnknownWhenSampleSizeBelowMinimum() {
        repeat(9) {
            observer.recordEvaluation(confirmedResult())
        }
        assertEquals(9, observer.currentSampleSize)
        assertEquals(DetectorHealth.Unknown, observer.health.value)
    }

    @Test
    fun transitionsToHealthyAfterMinimumEvaluationsAndHysteresis() {
        // Feed 10 evaluations to reach minimum sample size
        repeat(10) {
            observer.recordEvaluation(confirmedResult())
        }
        // At evaluation 10, candidate becomes Healthy (first candidate vote).
        // Hysteresis threshold = 5, so we need 4 more consecutive Healthy candidate evaluations.
        repeat(4) {
            observer.recordEvaluation(confirmedResult())
        }

        assertEquals(DetectorHealth.Healthy, observer.health.value)
    }

    @Test
    fun singleOutlierDoesNotTriggerHealthFlapping() {
        // Establish Healthy state (14 confirmed)
        repeat(14) {
            observer.recordEvaluation(confirmedResult())
        }
        assertEquals(DetectorHealth.Healthy, observer.health.value)

        // Inject 1 unknown result (outlier)
        observer.recordEvaluation(unknownResult())

        // State remains Healthy due to hysteresis and window ratio
        assertEquals(DetectorHealth.Healthy, observer.health.value)
    }

    @Test
    fun transitionsToDegradedWithPersistentAmbiguityAndHysteresis() {
        // Establish Healthy baseline: 20 confirmed evaluations
        repeat(20) {
            observer.recordEvaluation(confirmedResult())
        }
        assertEquals(DetectorHealth.Healthy, observer.health.value)

        // Add unknown evaluations to push unknown ratio into (0.15, 0.40]
        // In a window of 30 items, 8 unknowns = 8/30 = 26.6% -> candidate Degraded.
        // We feed unknowns until hysteresis threshold (5 consecutive Degraded candidate votes) is reached.
        repeat(15) {
            observer.recordEvaluation(unknownResult())
        }

        assertEquals(DetectorHealth.Degraded, observer.health.value)
    }

    @Test
    fun transitionsToUnavailableWhenMatchBroken() {
        // Populate 10 confirmed to meet sample size, then 40 unknowns
        repeat(10) { observer.recordEvaluation(confirmedResult()) }
        repeat(40) { observer.recordEvaluation(unknownResult()) }

        assertEquals(DetectorHealth.Unavailable, observer.health.value)
    }

    @Test
    fun windowCapacityIsClampedAtConfiguredLimit() {
        repeat(75) {
            observer.recordEvaluation(confirmedResult())
        }
        assertEquals(50, observer.currentSampleSize)
    }

    @Test
    fun resetRestoresUnknownStateAndClearsWindow() {
        repeat(20) {
            observer.recordEvaluation(confirmedResult())
        }
        assertEquals(DetectorHealth.Healthy, observer.health.value)

        observer.reset()

        assertEquals(DetectorHealth.Unknown, observer.health.value)
        assertEquals(0, observer.currentSampleSize)
    }

    @Test
    fun detectorHealthManagerTracksPlatformsIndependently() {
        val igObserver = healthManager.getObserver(ShortVideoApp.INSTAGRAM)
        val ytObserver = healthManager.getObserver(ShortVideoApp.YOUTUBE)
        val fbObserver = healthManager.getObserver(ShortVideoApp.FACEBOOK)

        // Drive Instagram to Healthy
        repeat(15) {
            healthManager.recordEvaluation(ShortVideoApp.INSTAGRAM, confirmedResult(ShortVideoApp.INSTAGRAM))
        }

        val healthMap = healthManager.healthMap.value
        assertEquals(DetectorHealth.Healthy, healthMap[ShortVideoApp.INSTAGRAM])
        assertEquals(DetectorHealth.Unknown, healthMap[ShortVideoApp.YOUTUBE])
        assertEquals(DetectorHealth.Unknown, healthMap[ShortVideoApp.FACEBOOK])
    }
}
