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

class FacebookReelsDetectorTest {

    private lateinit var detector: FacebookReelsDetector

    @Before
    fun setup() {
        detector = FacebookReelsDetector(PlatformDetectionConfig.Default)
    }

    @Test
    fun initialColdStartObservation_establishesBaselineWithoutCounting() {
        assertEquals(DetectorState.Uninitialized, detector.currentState)

        val initialReel = SyntheticTreeFixtures.createFacebookReelsTree(itemId = 1)
        val result = detector.onNodeHierarchyChanged(initialReel, eventType = 32, timestamp = 1000L)

        assertTrue(result is DetectionResult.Evaluating)
        assertEquals(DetectorState.InShortMode, detector.currentState)
    }

    @Test
    fun subsequentTransitionToNewItem_emitsConfirmedWithUniqueEventId() {
        val reel1 = SyntheticTreeFixtures.createFacebookReelsTree(itemId = 1)
        detector.onNodeHierarchyChanged(reel1, eventType = 32, timestamp = 1000L)

        val reel2 = SyntheticTreeFixtures.createFacebookReelsTree(itemId = 2)
        val result = detector.onNodeHierarchyChanged(reel2, eventType = 32, timestamp = 2000L)

        assertTrue(result is DetectionResult.Confirmed)
        val confirmed = result as DetectionResult.Confirmed
        assertEquals(ShortVideoApp.FACEBOOK, confirmed.app)
        assertTrue(confirmed.eventId.startsWith("fb_"))
        assertTrue(confirmed.confidence.isConfident())
    }

    @Test
    fun repeatedCallbacksForSameEpoch_reusesSameEventId() {
        val reel1 = SyntheticTreeFixtures.createFacebookReelsTree(itemId = 1)
        detector.onNodeHierarchyChanged(reel1, eventType = 32, timestamp = 1000L)

        val reel2 = SyntheticTreeFixtures.createFacebookReelsTree(itemId = 2)
        val firstResult = detector.onNodeHierarchyChanged(reel2, eventType = 32, timestamp = 2000L)
        assertTrue(firstResult is DetectionResult.Confirmed)
        val firstEventId = (firstResult as DetectionResult.Confirmed).eventId

        val secondResult = detector.onNodeHierarchyChanged(reel2, eventType = 32, timestamp = 2100L)
        assertTrue(secondResult is DetectionResult.Confirmed)
        assertEquals(firstEventId, (secondResult as DetectionResult.Confirmed).eventId)
    }

    @Test
    fun rapidDistinctSwipes_emitDistinctEventIdsEvenUnderOneSecond() {
        val reel1 = SyntheticTreeFixtures.createFacebookReelsTree(itemId = 1)
        detector.onNodeHierarchyChanged(reel1, eventType = 32, timestamp = 1000L)

        val reel2 = SyntheticTreeFixtures.createFacebookReelsTree(itemId = 2)
        val result2 = detector.onNodeHierarchyChanged(reel2, eventType = 32, timestamp = 2000L)

        val reel3 = SyntheticTreeFixtures.createFacebookReelsTree(itemId = 3)
        val result3 = detector.onNodeHierarchyChanged(reel3, eventType = 32, timestamp = 2600L)

        assertTrue(result2 is DetectionResult.Confirmed)
        assertTrue(result3 is DetectionResult.Confirmed)
        assertNotEquals(
            (result2 as DetectionResult.Confirmed).eventId,
            (result3 as DetectionResult.Confirmed).eventId
        )
    }

    @Test
    fun conflictingEvidence_commentsFlyoutOverridesReelsContainer() {
        val conflictingTree = SyntheticTreeFixtures.createFacebookReelsTree(itemId = 1, isCommentsOpen = true)
        val result = detector.onNodeHierarchyChanged(conflictingTree, eventType = 32, timestamp = 1000L)

        assertTrue(result is DetectionResult.Ignored)
        assertEquals(DetectorState.CommentsOpen, detector.currentState)
    }

    @Test
    fun newsFeed_producesIgnored() {
        val feedTree = SyntheticTreeFixtures.createFacebookNewsFeedTree()
        val result = detector.onNodeHierarchyChanged(feedTree, eventType = 32, timestamp = 1000L)
        assertTrue(result is DetectionResult.Ignored)
    }

    @Test
    fun ambiguousTree_producesUnknownWithoutCounting() {
        val ambiguousTree = SyntheticTreeFixtures.createAmbiguousTree()
        val result = detector.onNodeHierarchyChanged(ambiguousTree, eventType = 32, timestamp = 1000L)

        assertTrue(result is DetectionResult.Unknown)
    }

    @Test
    fun reset_clearsStateAndBaseline() {
        val reel = SyntheticTreeFixtures.createFacebookReelsTree(itemId = 1)
        detector.onNodeHierarchyChanged(reel, eventType = 32, timestamp = 1000L)
        assertEquals(DetectorState.InShortMode, detector.currentState)

        detector.reset()
        assertEquals(DetectorState.Uninitialized, detector.currentState)
    }
}
