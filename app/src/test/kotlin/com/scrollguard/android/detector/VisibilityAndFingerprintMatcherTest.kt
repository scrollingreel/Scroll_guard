package com.scrollguard.android.detector

import android.view.accessibility.AccessibilityEvent
import com.scrollguard.core.domain.model.DetectionConfidence
import com.scrollguard.core.domain.model.DetectionResult
import com.scrollguard.core.domain.model.DetectorState
import com.scrollguard.core.domain.model.NodeStructureEvidence
import com.scrollguard.core.domain.model.PlatformDetectionConfig
import com.scrollguard.core.domain.model.ShortVideoApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class VisibilityAndFingerprintMatcherTest {

    private lateinit var igDetector: InstagramReelsDetector
    private lateinit var ytDetector: YouTubeShortsDetector
    private lateinit var fbDetector: FacebookReelsDetector

    @Before
    fun setUp() {
        igDetector = InstagramReelsDetector(PlatformDetectionConfig.Default)
        ytDetector = YouTubeShortsDetector(PlatformDetectionConfig.Default)
        fbDetector = FacebookReelsDetector(PlatformDetectionConfig.Default)
    }

    private fun node(
        className: String? = "android.widget.FrameLayout",
        viewId: String? = null,
        childCount: Int = 0,
        isScrollable: Boolean = false,
        isVisibleToUser: Boolean = true,
        depth: Int = 0,
        children: List<NodeStructureEvidence> = emptyList()
    ): NodeStructureEvidence = NodeStructureEvidence(
        className = className,
        viewIdResourceName = viewId,
        childCount = maxOf(childCount, children.size),
        isScrollable = isScrollable,
        isVisibleToUser = isVisibleToUser,
        depth = depth,
        children = children
    )

    @Test
    fun instagram_offScreenInactiveFeedAndProfileTabsDoNotFalseExcludeActiveReels() {
        val treeWithHiddenTabs = node(
            viewId = "com.instagram.android:id/root",
            depth = 0,
            children = listOf(
                node(
                    className = "androidx.recyclerview.widget.RecyclerView",
                    viewId = "com.instagram.android:id/feed_recycler_view",
                    isScrollable = true,
                    isVisibleToUser = false,
                    depth = 1,
                    children = listOf(
                        node(viewId = "com.instagram.android:id/user_profile_header", isVisibleToUser = false, depth = 2),
                        node(viewId = "com.instagram.android:id/direct_thread_layout", isVisibleToUser = false, depth = 2)
                    )
                ),
                node(
                    className = "androidx.viewpager2.widget.ViewPager2",
                    viewId = "com.instagram.android:id/clips_viewer",
                    isScrollable = true,
                    isVisibleToUser = true,
                    depth = 1,
                    children = listOf(
                        node(viewId = "com.instagram.android:id/clips_video_container", isVisibleToUser = true, depth = 2)
                    )
                )
            )
        )

        val baseline = igDetector.onNodeHierarchyChanged(
            treeWithHiddenTabs,
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED,
            1000L
        )
        assertTrue(baseline is DetectionResult.Evaluating)
        assertEquals(1.0f, (baseline as DetectionResult.Evaluating).confidence.score, 0.001f)
        assertEquals(DetectorState.InShortMode, igDetector.currentState)

        val swipedReel = node(
            viewId = "com.instagram.android:id/root",
            depth = 0,
            children = listOf(
                treeWithHiddenTabs.children[0],
                node(
                    className = "androidx.viewpager2.widget.ViewPager2",
                    viewId = "com.instagram.android:id/clips_viewer",
                    isScrollable = true,
                    isVisibleToUser = true,
                    depth = 1,
                    children = listOf(
                        node(viewId = "com.instagram.android:id/layout_clips_item_container", isVisibleToUser = true, depth = 2),
                        node(viewId = "com.instagram.android:id/clips_ufi_component", isVisibleToUser = true, depth = 2)
                    )
                )
            )
        )

        val confirmed = igDetector.onNodeHierarchyChanged(
            swipedReel,
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED,
            1500L
        )
        assertTrue(confirmed is DetectionResult.Confirmed)
        assertEquals(1.0f, (confirmed as DetectionResult.Confirmed).confidence.score, 0.001f)
    }

    @Test
    fun youtube_offScreenWatchPlayerDoesNotExcludeShortsWhileVisibleWatchBarDoes() {
        val shortsWithHiddenWatch = node(
            viewId = "com.google.android.youtube:id/coordinator",
            depth = 0,
            children = listOf(
                node(
                    className = "android.widget.FrameLayout",
                    viewId = "com.google.android.youtube:id/player_fragment_container",
                    isVisibleToUser = false,
                    depth = 1,
                    children = listOf(
                        node(viewId = "com.google.android.youtube:id/inline_playback_time_bar", isVisibleToUser = false, depth = 2)
                    )
                ),
                node(
                    className = "androidx.recyclerview.widget.RecyclerView",
                    viewId = "com.google.android.youtube:id/reel_recycler",
                    isScrollable = true,
                    isVisibleToUser = true,
                    depth = 1,
                    children = listOf(
                        node(viewId = "com.google.android.youtube:id/reel_player_page_container", isVisibleToUser = true, depth = 2)
                    )
                )
            )
        )

        val eval = ytDetector.onNodeHierarchyChanged(shortsWithHiddenWatch, 32, 1000L)
        assertTrue(eval is DetectionResult.Evaluating)
        assertEquals(1.0f, (eval as DetectionResult.Evaluating).confidence.score, 0.001f)

        val visibleWatchPlayer = node(
            viewId = "com.google.android.youtube:id/coordinator",
            depth = 0,
            children = listOf(
                node(
                    className = "android.widget.FrameLayout",
                    viewId = "com.google.android.youtube:id/inline_playback_time_bar",
                    isVisibleToUser = true,
                    depth = 1
                ),
                shortsWithHiddenWatch.children[1]
            )
        )

        val excluded = ytDetector.onNodeHierarchyChanged(visibleWatchPlayer, 2048, 2000L)
        assertTrue(excluded is DetectionResult.Ignored)
        assertEquals(DetectorState.Idle, ytDetector.currentState)
    }

    @Test
    fun facebook_offScreenFeedDoesNotExcludeVisibleReelsWhileVisibleFeedDoes() {
        val reelsWithHiddenFeed = node(
            viewId = "com.facebook.katana:id/root",
            depth = 0,
            children = listOf(
                node(
                    className = "androidx.recyclerview.widget.RecyclerView",
                    viewId = "com.facebook.katana:id/news_feed_stream",
                    isScrollable = true,
                    isVisibleToUser = false,
                    depth = 1
                ),
                node(
                    className = "androidx.viewpager2.widget.ViewPager2",
                    viewId = "com.facebook.katana:id/fb_reels_viewer",
                    isScrollable = true,
                    isVisibleToUser = true,
                    depth = 1
                )
            )
        )

        val eval = fbDetector.onNodeHierarchyChanged(reelsWithHiddenFeed, 32, 1000L)
        assertTrue(eval is DetectionResult.Evaluating)
        assertEquals(DetectorState.InShortMode, fbDetector.currentState)

        val visibleFeed = node(
            viewId = "com.facebook.katana:id/root",
            depth = 0,
            children = listOf(
                node(
                    className = "androidx.recyclerview.widget.RecyclerView",
                    viewId = "com.facebook.katana:id/news_feed_stream",
                    isScrollable = true,
                    isVisibleToUser = true,
                    depth = 1
                )
            )
        )

        val ignored = fbDetector.onNodeHierarchyChanged(visibleFeed, 2048, 2000L)
        assertTrue(ignored is DetectionResult.Ignored)
        assertEquals(DetectorState.Idle, fbDetector.currentState)
    }

    @Test
    fun structuralMatcher_allInvisibleFallbackAllowsSyntheticTreesWithoutVisibleNodes() {
        val allInvisible = node(
            className = "androidx.viewpager2.widget.ViewPager2",
            viewId = "com.instagram.android:id/clips_viewer",
            isScrollable = true,
            isVisibleToUser = false,
            depth = 0
        )

        assertFalse(StructuralMatcher.hasAnyVisibleNode(allInvisible))
        assertTrue(StructuralMatcher.hasAnyVisibleViewIdSubstring(allInvisible, "clips_viewer"))
        assertTrue(StructuralMatcher.hasAnyVisibleClassName(allInvisible, "ViewPager2"))
        assertTrue(StructuralMatcher.hasAnyVisibleScrollable(allInvisible))
    }

    @Test
    fun computeContainerFingerprint_ignoresSeekBarProgressTicksButDetectsSwipeShifts() {
        fun buildReelWithProgress(
            progressClass: String,
            progressViewId: String,
            itemId: String,
            extraOverlay: Boolean
        ): NodeStructureEvidence {
            val itemChildren = mutableListOf(
                node(className = "android.view.ViewGroup", viewId = itemId, depth = 2),
                node(className = progressClass, viewId = progressViewId, depth = 2)
            )
            if (extraOverlay) {
                itemChildren.add(node(className = "android.widget.ImageView", viewId = "com.instagram.android:id/like_button", depth = 2))
            }
            return node(
                viewId = "com.instagram.android:id/root",
                depth = 0,
                children = listOf(
                    node(
                        className = "androidx.viewpager2.widget.ViewPager2",
                        viewId = "com.instagram.android:id/clips_viewer",
                        isScrollable = true,
                        depth = 1,
                        children = itemChildren
                    )
                )
            )
        }

        val tick1 = buildReelWithProgress(
            progressClass = "android.widget.SeekBar",
            progressViewId = "com.instagram.android:id/video_scrubber",
            itemId = "com.instagram.android:id/item_a",
            extraOverlay = false
        )
        val tick2DifferentBar = buildReelWithProgress(
            progressClass = "android.widget.ProgressBar",
            progressViewId = "com.instagram.android:id/scrubber_bar_tick",
            itemId = "com.instagram.android:id/item_a",
            extraOverlay = false
        )

        val fp1 = StructuralMatcher.computeContainerFingerprint(tick1, *InstagramReelsDetector.REEL_CONTAINERS)
        val fp2 = StructuralMatcher.computeContainerFingerprint(tick2DifferentBar, *InstagramReelsDetector.REEL_CONTAINERS)
        assertEquals("SeekBar/ProgressBar/scrubber mutations must not alter epoch fingerprint", fp1, fp2)

        val nextSwipe = buildReelWithProgress(
            progressClass = "android.widget.SeekBar",
            progressViewId = "com.instagram.android:id/video_scrubber",
            itemId = "com.instagram.android:id/item_b",
            extraOverlay = true
        )
        val fpSwipe = StructuralMatcher.computeContainerFingerprint(nextSwipe, *InstagramReelsDetector.REEL_CONTAINERS)
        assertNotEquals("Genuine item child shift must mutate fingerprint", fp1, fpSwipe)
    }

    @Test
    fun transientNullEvidence_emitsEvaluatingAndPreservesEpochDuringActiveModes() {
        fun verifyHoldAndReplay(
            detector: com.scrollguard.core.domain.detector.ShortVideoDetector,
            reelTreeA: NodeStructureEvidence,
            reelTreeB: NodeStructureEvidence
        ) {
            // Establish cold-start baseline
            val baseline = detector.onNodeHierarchyChanged(reelTreeA, 32, 1000L)
            assertTrue(baseline is DetectionResult.Evaluating)

            // Transition to distinct item -> emits Confirmed(eventId = E1)
            val firstConfirm = detector.onNodeHierarchyChanged(reelTreeB, 4096, 1500L)
            assertTrue(firstConfirm is DetectionResult.Confirmed)
            val eventId1 = (firstConfirm as DetectionResult.Confirmed).eventId

            // Transient null during transition frame -> Evaluating with ZERO confidence, keeping epoch
            val transientHold = detector.onNodeHierarchyChanged(null, 2048, 1700L)
            assertTrue(transientHold is DetectionResult.Evaluating)
            assertEquals(DetectionConfidence.ZERO, (transientHold as DetectionResult.Evaluating).confidence)
            assertEquals(DetectorState.InShortMode, detector.currentState)

            // Same tree resumes -> replays E1 rather than incrementing falsely
            val resumedReplay = detector.onNodeHierarchyChanged(reelTreeB, 2048, 2000L)
            assertTrue(resumedReplay is DetectionResult.Confirmed)
            assertEquals(eventId1, (resumedReplay as DetectionResult.Confirmed).eventId)
        }

        val igA = node(className = "androidx.viewpager2.widget.ViewPager2", viewId = "com.instagram.android:id/clips_viewer", isScrollable = true, children = listOf(node(viewId = "ig_1")))
        val igB = node(className = "androidx.viewpager2.widget.ViewPager2", viewId = "com.instagram.android:id/clips_viewer", isScrollable = true, children = listOf(node(viewId = "ig_2"), node(viewId = "ig_2b")))
        verifyHoldAndReplay(igDetector, igA, igB)

        val ytA = node(className = "androidx.recyclerview.widget.RecyclerView", viewId = "com.google.android.youtube:id/reel_recycler", isScrollable = true, children = listOf(node(viewId = "yt_1")))
        val ytB = node(className = "androidx.recyclerview.widget.RecyclerView", viewId = "com.google.android.youtube:id/reel_recycler", isScrollable = true, children = listOf(node(viewId = "yt_2"), node(viewId = "yt_2b")))
        verifyHoldAndReplay(ytDetector, ytA, ytB)

        val fbA = node(className = "androidx.viewpager2.widget.ViewPager2", viewId = "com.facebook.katana:id/fb_reels_viewer", isScrollable = true, children = listOf(node(viewId = "fb_1")))
        val fbB = node(className = "androidx.viewpager2.widget.ViewPager2", viewId = "com.facebook.katana:id/fb_reels_viewer", isScrollable = true, children = listOf(node(viewId = "fb_2"), node(viewId = "fb_2b")))
        verifyHoldAndReplay(fbDetector, fbA, fbB)

        // Fresh idle detector receiving null returns Ignored and transitions to Idle
        val freshDetector = InstagramReelsDetector(PlatformDetectionConfig.Default)
        val idleIgnored = freshDetector.onNodeHierarchyChanged(null, 2048, 3000L)
        assertTrue(idleIgnored is DetectionResult.Ignored)
        assertEquals(DetectorState.Idle, freshDetector.currentState)
    }
}
