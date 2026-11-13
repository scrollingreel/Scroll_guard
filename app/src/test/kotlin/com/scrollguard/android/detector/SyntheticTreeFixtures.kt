package com.scrollguard.android.detector

import com.scrollguard.core.domain.model.NodeStructureEvidence

/**
 * Synthetic test fixtures generating immutable [NodeStructureEvidence] trees
 * for simulating platform UI states without accessing live third-party applications.
 *
 * PRIVACY GUARANTEE:
 * All nodes strictly contain structural container tags, class names, and child counts.
 * Zero text, content descriptions, or private user data are present in these trees.
 */
object SyntheticTreeFixtures {

    /**
     * Creates a synthetic Instagram Reels node hierarchy.
     */
    fun createInstagramReelsTree(itemId: Int, isCommentsOpen: Boolean = false): NodeStructureEvidence {
        val actionColumn = NodeStructureEvidence(
            className = "android.widget.LinearLayout",
            viewIdResourceName = "com.instagram.android:id/reel_viewer_actions",
            childCount = 4,
            isScrollable = false
        )

        val itemView = NodeStructureEvidence(
            className = "android.widget.FrameLayout",
            viewIdResourceName = "com.instagram.android:id/layout_clips_item_container",
            childCount = 2,
            isScrollable = false,
            children = listOf(actionColumn)
        )

        val children = mutableListOf<NodeStructureEvidence>()
        children.add(itemView)

        if (isCommentsOpen) {
            val commentsSheet = NodeStructureEvidence(
                className = "androidx.recyclerview.widget.RecyclerView",
                viewIdResourceName = "com.instagram.android:id/comments_recycler_view",
                childCount = 10,
                isScrollable = true
            )
            val bottomSheetContainer = NodeStructureEvidence(
                className = "android.widget.FrameLayout",
                viewIdResourceName = "com.instagram.android:id/bottom_sheet_container",
                childCount = 1,
                isScrollable = false,
                children = listOf(commentsSheet)
            )
            children.add(bottomSheetContainer)
        }

        return NodeStructureEvidence(
            className = "androidx.viewpager2.widget.ViewPager2",
            viewIdResourceName = "com.instagram.android:id/clips_viewer",
            childCount = itemId,
            isScrollable = true,
            children = children
        )
    }

    /**
     * Creates a conflicting Instagram hierarchy containing both a reel viewer container
     * and an active comments bottom sheet to verify negative override precedence.
     */
    fun createInstagramConflictingTree(): NodeStructureEvidence {
        return createInstagramReelsTree(itemId = 1, isCommentsOpen = true)
    }

    /**
     * Creates a synthetic Instagram Main Feed tree.
     */
    fun createInstagramFeedTree(): NodeStructureEvidence {
        val feedRecycler = NodeStructureEvidence(
            className = "androidx.recyclerview.widget.RecyclerView",
            viewIdResourceName = "com.instagram.android:id/feed_recycler_view",
            childCount = 12,
            isScrollable = true
        )
        return NodeStructureEvidence(
            className = "android.widget.FrameLayout",
            viewIdResourceName = "com.instagram.android:id/feed_tab",
            childCount = 1,
            isScrollable = false,
            children = listOf(feedRecycler)
        )
    }

    /**
     * Creates a synthetic Instagram Direct Message thread tree.
     */
    fun createInstagramDmTree(): NodeStructureEvidence {
        val messageList = NodeStructureEvidence(
            className = "androidx.recyclerview.widget.RecyclerView",
            viewIdResourceName = "com.instagram.android:id/direct_message_list",
            childCount = 20,
            isScrollable = true
        )
        return NodeStructureEvidence(
            className = "android.widget.FrameLayout",
            viewIdResourceName = "com.instagram.android:id/direct_thread_layout",
            childCount = 1,
            isScrollable = false,
            children = listOf(messageList)
        )
    }

    /**
     * Creates a synthetic YouTube Shorts node hierarchy.
     */
    fun createYouTubeShortsTree(itemId: Int, isCommentsOpen: Boolean = false): NodeStructureEvidence {
        val actionsContainer = NodeStructureEvidence(
            className = "android.view.ViewGroup",
            viewIdResourceName = "com.google.android.youtube:id/shorts_actions_container",
            childCount = 4,
            isScrollable = false
        )

        val playerPageView = NodeStructureEvidence(
            className = "android.widget.FrameLayout",
            viewIdResourceName = "com.google.android.youtube:id/reel_player_page_view",
            childCount = 1,
            isScrollable = false,
            children = listOf(actionsContainer)
        )

        val children = mutableListOf<NodeStructureEvidence>()
        children.add(playerPageView)

        if (isCommentsOpen) {
            val commentSection = NodeStructureEvidence(
                className = "androidx.recyclerview.widget.RecyclerView",
                viewIdResourceName = "com.google.android.youtube:id/comment_section",
                childCount = 8,
                isScrollable = true
            )
            val engagementPanel = NodeStructureEvidence(
                className = "android.widget.FrameLayout",
                viewIdResourceName = "com.google.android.youtube:id/engagement_panel",
                childCount = 1,
                isScrollable = false,
                children = listOf(commentSection)
            )
            children.add(engagementPanel)
        }

        return NodeStructureEvidence(
            className = "androidx.viewpager2.widget.ViewPager2",
            viewIdResourceName = "com.google.android.youtube:id/shorts_container",
            childCount = itemId,
            isScrollable = true,
            children = children
        )
    }

    /**
     * Creates a synthetic YouTube standard long-form 16:9 watch player tree.
     */
    fun createYouTubeWatchPlayerTree(): NodeStructureEvidence {
        val playerView = NodeStructureEvidence(
            className = "android.widget.FrameLayout",
            viewIdResourceName = "com.google.android.youtube:id/player_view",
            childCount = 2,
            isScrollable = false
        )
        return NodeStructureEvidence(
            className = "android.view.ViewGroup",
            viewIdResourceName = "com.google.android.youtube:id/watch_while_layout",
            childCount = 1,
            isScrollable = false,
            children = listOf(playerView)
        )
    }

    /**
     * Creates a synthetic YouTube browse / search feed tree.
     */
    fun createYouTubeFeedTree(): NodeStructureEvidence {
        val resultsRecycler = NodeStructureEvidence(
            className = "androidx.recyclerview.widget.RecyclerView",
            viewIdResourceName = "com.google.android.youtube:id/results_recycler_view",
            childCount = 15,
            isScrollable = true
        )
        return NodeStructureEvidence(
            className = "android.widget.FrameLayout",
            viewIdResourceName = "com.google.android.youtube:id/feed_view",
            childCount = 1,
            isScrollable = false,
            children = listOf(resultsRecycler)
        )
    }

    /**
     * Creates a synthetic Facebook Reels node hierarchy.
     */
    fun createFacebookReelsTree(itemId: Int, isCommentsOpen: Boolean = false): NodeStructureEvidence {
        val actionBar = NodeStructureEvidence(
            className = "android.widget.LinearLayout",
            viewIdResourceName = "com.facebook.katana:id/reels_action_bar",
            childCount = 4,
            isScrollable = false
        )

        val pageContainer = NodeStructureEvidence(
            className = "android.widget.FrameLayout",
            viewIdResourceName = "com.facebook.katana:id/reels_page_container",
            childCount = 1,
            isScrollable = false,
            children = listOf(actionBar)
        )

        val children = mutableListOf<NodeStructureEvidence>()
        children.add(pageContainer)

        if (isCommentsOpen) {
            val commentsFlyout = NodeStructureEvidence(
                className = "android.widget.FrameLayout",
                viewIdResourceName = "com.facebook.katana:id/comments_flyout_container",
                childCount = 5,
                isScrollable = true
            )
            children.add(commentsFlyout)
        }

        return NodeStructureEvidence(
            className = "androidx.viewpager2.widget.ViewPager2",
            viewIdResourceName = "com.facebook.katana:id/fb_shorts_container",
            childCount = itemId,
            isScrollable = true,
            children = children
        )
    }

    /**
     * Creates a synthetic Facebook standard News Feed tree.
     */
    fun createFacebookNewsFeedTree(): NodeStructureEvidence {
        val feedRecycler = NodeStructureEvidence(
            className = "androidx.recyclerview.widget.RecyclerView",
            viewIdResourceName = "com.facebook.katana:id/feed_recycler_view",
            childCount = 10,
            isScrollable = true
        )
        return NodeStructureEvidence(
            className = "android.widget.FrameLayout",
            viewIdResourceName = "com.facebook.katana:id/news_feed_stream",
            childCount = 1,
            isScrollable = false,
            children = listOf(feedRecycler)
        )
    }

    /**
     * Creates an ambiguous vertical scrolling tree lacking recognizable short-video container signatures.
     */
    fun createAmbiguousTree(): NodeStructureEvidence {
        val ambiguousItem = NodeStructureEvidence(
            className = "android.widget.LinearLayout",
            viewIdResourceName = "com.example.unknown:id/generic_item",
            childCount = 2,
            isScrollable = false
        )
        return NodeStructureEvidence(
            className = "androidx.recyclerview.widget.RecyclerView",
            viewIdResourceName = "com.example.unknown:id/generic_list",
            childCount = 5,
            isScrollable = true,
            children = listOf(ambiguousItem)
        )
    }
}
