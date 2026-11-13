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

class YouTubeShortsDetectorTest {

    private lateinit var detector: YouTubeShortsDetector

    @Before
    fun setup() {
        detector = YouTubeShortsDetector(PlatformDetectionConfig.Default)
    }

    @Test
    fun initialColdStartObservation_establishesBaselineWithoutCounting() {
        assertEquals(DetectorState.Uninitialized, detector.currentState)

        val initialShort = SyntheticTreeFixtures.createYouTubeShortsTree(itemId = 1)
        val result = detector.onNodeHierarchyChanged(initialShort, eventType = 32, timestamp = 1000L)

        assertTrue(result is DetectionResult.Evaluating)
        assertEquals(DetectorState.InShortMode, detector.currentState)
    }

    @Test
    fun subsequentTransitionToNewItem_emitsConfirmedWithUniqueEventId() {
        val short1 = SyntheticTreeFixtures.createYouTubeShortsTree(itemId = 1)
        detector.onNodeHierarchyChanged(short1, eventType = 32, timestamp = 1000L)

        val short2 = SyntheticTreeFixtures.createYouTubeShortsTree(itemId = 2)
        val result = detector.onNodeHierarchyChanged(short2, eventType = 32, timestamp = 2000L)

        assertTrue(result is DetectionResult.Confirmed)
        val confirmed = result as DetectionResult.Confirmed
        assertEquals(ShortVideoApp.YOUTUBE, confirmed.app)
        assertTrue(confirmed.eventId.startsWith("yt_"))
        assertTrue(confirmed.confidence.isConfident())
    }

    @Test
    fun repeatedCallbacksForSameEpoch_reusesSameEventId() {
        val short1 = SyntheticTreeFixtures.createYouTubeShortsTree(itemId = 1)
        detector.onNodeHierarchyChanged(short1, eventType = 32, timestamp = 1000L)

        val short2 = SyntheticTreeFixtures.createYouTubeShortsTree(itemId = 2)
        val firstResult = detector.onNodeHierarchyChanged(short2, eventType = 32, timestamp = 2000L)
        assertTrue(firstResult is DetectionResult.Confirmed)
        val firstEventId = (firstResult as DetectionResult.Confirmed).eventId

        val secondResult = detector.onNodeHierarchyChanged(short2, eventType = 32, timestamp = 2100L)
        assertTrue(secondResult is DetectionResult.Confirmed)
        assertEquals(firstEventId, (secondResult as DetectionResult.Confirmed).eventId)
    }

    @Test
    fun rapidDistinctSwipes_emitDistinctEventIdsEvenUnderOneSecond() {
        val short1 = SyntheticTreeFixtures.createYouTubeShortsTree(itemId = 1)
        detector.onNodeHierarchyChanged(short1, eventType = 32, timestamp = 1000L)

        val short2 = SyntheticTreeFixtures.createYouTubeShortsTree(itemId = 2)
        val result2 = detector.onNodeHierarchyChanged(short2, eventType = 32, timestamp = 2000L)

        val short3 = SyntheticTreeFixtures.createYouTubeShortsTree(itemId = 3)
        val result3 = detector.onNodeHierarchyChanged(short3, eventType = 32, timestamp = 2500L)

        assertTrue(result2 is DetectionResult.Confirmed)
        assertTrue(result3 is DetectionResult.Confirmed)
        assertNotEquals(
            (result2 as DetectionResult.Confirmed).eventId,
            (result3 as DetectionResult.Confirmed).eventId
        )
    }

    @Test
    fun conflictingEvidence_engagementPanelOverridesShortsContainer() {
        val conflictingTree = SyntheticTreeFixtures.createYouTubeShortsTree(itemId = 1, isCommentsOpen = true)
        val result = detector.onNodeHierarchyChanged(conflictingTree, eventType = 32, timestamp = 1000L)

        assertTrue(result is DetectionResult.Ignored)
        assertEquals(DetectorState.CommentsOpen, detector.currentState)
    }

    @Test
    fun regularWatchPlayerAndFeed_produceIgnored() {
        val watchTree = SyntheticTreeFixtures.createYouTubeWatchPlayerTree()
        val watchResult = detector.onNodeHierarchyChanged(watchTree, eventType = 32, timestamp = 1000L)
        assertTrue(watchResult is DetectionResult.Ignored)

        val feedTree = SyntheticTreeFixtures.createYouTubeFeedTree()
        val feedResult = detector.onNodeHierarchyChanged(feedTree, eventType = 32, timestamp = 2000L)
        assertTrue(feedResult is DetectionResult.Ignored)
    }

    @Test
    fun ambiguousTree_producesUnknownWithoutCounting() {
        val ambiguousTree = SyntheticTreeFixtures.createAmbiguousTree()
        val result = detector.onNodeHierarchyChanged(ambiguousTree, eventType = 32, timestamp = 1000L)

        assertTrue(result is DetectionResult.Unknown)
    }

    @Test
    fun reset_clearsStateAndBaseline() {
        val shortTree = SyntheticTreeFixtures.createYouTubeShortsTree(itemId = 1)
        detector.onNodeHierarchyChanged(shortTree, eventType = 32, timestamp = 1000L)
        assertEquals(DetectorState.InShortMode, detector.currentState)

        detector.reset()
        assertEquals(DetectorState.Uninitialized, detector.currentState)
    }
}
