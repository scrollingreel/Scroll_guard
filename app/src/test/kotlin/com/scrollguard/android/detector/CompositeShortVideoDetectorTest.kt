package com.scrollguard.android.detector

import com.scrollguard.core.domain.model.DetectionResult
import com.scrollguard.core.domain.model.DetectorState
import com.scrollguard.core.domain.model.PlatformDetectionConfig
import com.scrollguard.core.domain.model.ShortVideoApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class CompositeShortVideoDetectorTest {

    private lateinit var instagramDetector: InstagramReelsDetector
    private lateinit var youtubeDetector: YouTubeShortsDetector
    private lateinit var facebookDetector: FacebookReelsDetector
    private lateinit var compositeDetector: CompositeShortVideoDetector

    @Before
    fun setup() {
        val config = PlatformDetectionConfig.Default
        instagramDetector = InstagramReelsDetector(config)
        youtubeDetector = YouTubeShortsDetector(config)
        facebookDetector = FacebookReelsDetector(config)
        compositeDetector = CompositeShortVideoDetector(
            instagramDetector,
            youtubeDetector,
            facebookDetector
        )
    }

    @Test
    fun getDetectorReturnsPlatformSpecificInstance() {
        assertEquals(instagramDetector, compositeDetector.getDetector(ShortVideoApp.INSTAGRAM))
        assertEquals(youtubeDetector, compositeDetector.getDetector(ShortVideoApp.YOUTUBE))
        assertEquals(facebookDetector, compositeDetector.getDetector(ShortVideoApp.FACEBOOK))
    }

    @Test
    fun onNodeHierarchyChangedRoutesToCorrectPlatformDetector() {
        // 1. Instagram routing
        val igTree = SyntheticTreeFixtures.createInstagramReelsTree(itemId = 1)
        val igResult = compositeDetector.onNodeHierarchyChanged(
            ShortVideoApp.INSTAGRAM,
            igTree,
            eventType = 32,
            timestamp = 1000L
        )
        assertTrue(igResult is DetectionResult.Evaluating)
        assertEquals(DetectorState.InShortMode, compositeDetector.getState(ShortVideoApp.INSTAGRAM))
        assertEquals(DetectorState.Uninitialized, compositeDetector.getState(ShortVideoApp.YOUTUBE))

        // 2. YouTube routing
        val ytTree = SyntheticTreeFixtures.createYouTubeShortsTree(itemId = 1)
        val ytResult = compositeDetector.onNodeHierarchyChanged(
            ShortVideoApp.YOUTUBE,
            ytTree,
            eventType = 32,
            timestamp = 2000L
        )
        assertTrue(ytResult is DetectionResult.Evaluating)
        assertEquals(DetectorState.InShortMode, compositeDetector.getState(ShortVideoApp.YOUTUBE))

        // 3. Facebook routing
        val fbTree = SyntheticTreeFixtures.createFacebookReelsTree(itemId = 1)
        val fbResult = compositeDetector.onNodeHierarchyChanged(
            ShortVideoApp.FACEBOOK,
            fbTree,
            eventType = 32,
            timestamp = 3000L
        )
        assertTrue(fbResult is DetectionResult.Evaluating)
        assertEquals(DetectorState.InShortMode, compositeDetector.getState(ShortVideoApp.FACEBOOK))
    }

    @Test
    fun establishBaselineInitializesTargetPlatformWithoutCounting() {
        val igTree = SyntheticTreeFixtures.createInstagramReelsTree(itemId = 1)
        compositeDetector.establishBaseline(ShortVideoApp.INSTAGRAM, igTree)

        assertEquals(DetectorState.InShortMode, compositeDetector.getState(ShortVideoApp.INSTAGRAM))
        assertEquals(DetectorState.Uninitialized, compositeDetector.getState(ShortVideoApp.YOUTUBE))
    }

    @Test
    fun resetClearsIndividualOrAllPlatforms() {
        val igTree = SyntheticTreeFixtures.createInstagramReelsTree(itemId = 1)
        val ytTree = SyntheticTreeFixtures.createYouTubeShortsTree(itemId = 1)

        compositeDetector.establishBaseline(ShortVideoApp.INSTAGRAM, igTree)
        compositeDetector.establishBaseline(ShortVideoApp.YOUTUBE, ytTree)

        assertEquals(DetectorState.InShortMode, compositeDetector.getState(ShortVideoApp.INSTAGRAM))
        assertEquals(DetectorState.InShortMode, compositeDetector.getState(ShortVideoApp.YOUTUBE))

        // Reset single platform
        compositeDetector.reset(ShortVideoApp.INSTAGRAM)
        assertEquals(DetectorState.Uninitialized, compositeDetector.getState(ShortVideoApp.INSTAGRAM))
        assertEquals(DetectorState.InShortMode, compositeDetector.getState(ShortVideoApp.YOUTUBE))

        // Reset all platforms
        compositeDetector.reset()
        assertEquals(DetectorState.Uninitialized, compositeDetector.getState(ShortVideoApp.INSTAGRAM))
        assertEquals(DetectorState.Uninitialized, compositeDetector.getState(ShortVideoApp.YOUTUBE))
        assertEquals(DetectorState.Uninitialized, compositeDetector.getState(ShortVideoApp.FACEBOOK))
    }
}
