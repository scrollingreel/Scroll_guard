package com.scrollguard.android.detector

import com.scrollguard.core.domain.model.DetectionResult
import com.scrollguard.core.domain.model.DetectorState
import com.scrollguard.core.domain.model.PlatformDetectionConfig
import com.scrollguard.core.domain.model.ShortVideoApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class InstagramReelsDetectorTest {

    private lateinit var detector: InstagramReelsDetector

    @Before
    fun setup() {
        detector = InstagramReelsDetector(PlatformDetectionConfig.Default)
    }

    @Test
    fun initialColdStartObservation_establishesBaselineWithoutCounting() {
        assertEquals(DetectorState.Uninitialized, detector.currentState)

        val initialReel = SyntheticTreeFixtures.createInstagramReelsTree(itemId = 1)
        val result = detector.onNodeHierarchyChanged(initialReel, eventType = 32, timestamp = 1000L)

        // Baseline must be captured without emitting a confirmed count
        assertTrue(result is DetectionResult.Evaluating)
        assertEquals(DetectorState.InShortMode, detector.currentState)
    }

    @Test
    fun subsequentTransitionToNewItem_emitsConfirmedWithUniqueEventId() {
        val reel1 = SyntheticTreeFixtures.createInstagramReelsTree(itemId = 1)
        detector.onNodeHierarchyChanged(reel1, eventType = 32, timestamp = 1000L)

        val reel2 = SyntheticTreeFixtures.createInstagramReelsTree(itemId = 2)
        val result = detector.onNodeHierarchyChanged(reel2, eventType = 32, timestamp = 2000L)

        assertTrue(result is DetectionResult.Confirmed)
        val confirmed = result as DetectionResult.Confirmed
        assertEquals(ShortVideoApp.INSTAGRAM, confirmed.app)
        assertTrue(confirmed.eventId.startsWith("ig_"))
        assertTrue(confirmed.confidence.isConfident())
    }

    @Test
    fun repeatedCallbacksForSameEpoch_reusesSameEventId() {
        val reel1 = SyntheticTreeFixtures.createInstagramReelsTree(itemId = 1)
        detector.onNodeHierarchyChanged(reel1, eventType = 32, timestamp = 1000L)

        val reel2 = SyntheticTreeFixtures.createInstagramReelsTree(itemId = 2)
        val firstResult = detector.onNodeHierarchyChanged(reel2, eventType = 32, timestamp = 2000L)
        assertTrue(firstResult is DetectionResult.Confirmed)
        val firstEventId = (firstResult as DetectionResult.Confirmed).eventId

        // Repeated callbacks for the same observation epoch (e.g. minor window change / animation)
        val secondResult = detector.onNodeHierarchyChanged(reel2, eventType = 32, timestamp = 2100L)
        val thirdResult = detector.onNodeHierarchyChanged(reel2, eventType = 32, timestamp = 2200L)

        assertTrue(secondResult is DetectionResult.Confirmed)
        assertTrue(thirdResult is DetectionResult.Confirmed)
        assertEquals(firstEventId, (secondResult as DetectionResult.Confirmed).eventId)
        assertEquals(firstEventId, (thirdResult as DetectionResult.Confirmed).eventId)
    }

    @Test
    fun rapidDistinctSwipes_emitDistinctEventIdsEvenUnderOneSecond() {
        val reel1 = SyntheticTreeFixtures.createInstagramReelsTree(itemId = 1)
        detector.onNodeHierarchyChanged(reel1, eventType = 32, timestamp = 1000L)

        // Swipe 1 at T=2000ms
        val reel2 = SyntheticTreeFixtures.createInstagramReelsTree(itemId = 2)
        val result2 = detector.onNodeHierarchyChanged(reel2, eventType = 32, timestamp = 2000L)
        assertTrue(result2 is DetectionResult.Confirmed)

        // Rapid Swipe 2 at T=2400ms (400ms later)
        val reel3 = SyntheticTreeFixtures.createInstagramReelsTree(itemId = 3)
        val result3 = detector.onNodeHierarchyChanged(reel3, eventType = 32, timestamp = 2400L)
        assertTrue(result3 is DetectionResult.Confirmed)

        val id2 = (result2 as DetectionResult.Confirmed).eventId
        val id3 = (result3 as DetectionResult.Confirmed).eventId
        assertNotEquals(id2, id3)
    }

    @Test
    fun returningToPreviouslyObservedItem_emitsNewEventIdForNewTransition() {
        val reel1 = SyntheticTreeFixtures.createInstagramReelsTree(itemId = 1)
        detector.onNodeHierarchyChanged(reel1, eventType = 32, timestamp = 1000L)

        val reel2 = SyntheticTreeFixtures.createInstagramReelsTree(itemId = 2)
        val result2 = detector.onNodeHierarchyChanged(reel2, eventType = 32, timestamp = 2000L)

        // Swiping back to reel 1
        val resultReturn = detector.onNodeHierarchyChanged(reel1, eventType = 32, timestamp = 3000L)
        assertTrue(resultReturn is DetectionResult.Confirmed)

        val id2 = (result2 as DetectionResult.Confirmed).eventId
        val idReturn = (resultReturn as DetectionResult.Confirmed).eventId
        assertNotEquals(id2, idReturn)
    }

    @Test
    fun conflictingEvidence_negativeExclusionOverridesPositiveContainer() {
        val conflictingTree = SyntheticTreeFixtures.createInstagramConflictingTree()
        val result = detector.onNodeHierarchyChanged(conflictingTree, eventType = 32, timestamp = 1000L)

        // Negative override: comment sheet presence drops score to 0.0 and returns Ignored
        assertTrue(result is DetectionResult.Ignored)
        assertEquals(DetectorState.CommentsOpen, detector.currentState)
    }

    @Test
    fun feedAndDirectMessages_produceIgnored() {
        val feedTree = SyntheticTreeFixtures.createInstagramFeedTree()
        val feedResult = detector.onNodeHierarchyChanged(feedTree, eventType = 32, timestamp = 1000L)
        assertTrue(feedResult is DetectionResult.Ignored)

        val dmTree = SyntheticTreeFixtures.createInstagramDmTree()
        val dmResult = detector.onNodeHierarchyChanged(dmTree, eventType = 32, timestamp = 2000L)
        assertTrue(dmResult is DetectionResult.Ignored)
    }

    @Test
    fun ambiguousTree_producesUnknownWithoutCounting() {
        val ambiguousTree = SyntheticTreeFixtures.createAmbiguousTree()
        val result = detector.onNodeHierarchyChanged(ambiguousTree, eventType = 32, timestamp = 1000L)

        // Ambiguous vertical scroll lacking reel containers returns Unknown
        assertTrue(result is DetectionResult.Unknown)
    }

    @Test
    fun reset_clearsStateAndBaseline() {
        val reel = SyntheticTreeFixtures.createInstagramReelsTree(itemId = 1)
        detector.onNodeHierarchyChanged(reel, eventType = 32, timestamp = 1000L)
        assertEquals(DetectorState.InShortMode, detector.currentState)

        detector.reset()
        assertEquals(DetectorState.Uninitialized, detector.currentState)
    }
}
