package com.scrollguard.core.designsystem.overlay

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme

/**
 * Previews for Daily-Limit Blocking Screen across supported platforms and global limits.
 *
 * NOTE: All data is static mock fixtures. No background service or real blocking logic is invoked.
 */

private val MockInstagramBlockedState = BlockingScreenState(
    appName = "Instagram Reels",
    dailyLimit = 100,
    consumedCount = 100,
    avoidedCountToday = 18,
    reclaimedTimeFormatted = "10m 30s",
    resetTimeNotice = "Resets at midnight (00:00 local time)",
    isGlobalLimit = false
)

private val MockYouTubeBlockedState = BlockingScreenState(
    appName = "YouTube Shorts",
    dailyLimit = 75,
    consumedCount = 75,
    avoidedCountToday = 12,
    reclaimedTimeFormatted = "7m 00s",
    resetTimeNotice = "Resets at midnight (00:00 local time)",
    isGlobalLimit = false
)

private val MockFacebookBlockedState = BlockingScreenState(
    appName = "Facebook Reels",
    dailyLimit = 50,
    consumedCount = 50,
    avoidedCountToday = 6,
    reclaimedTimeFormatted = "3m 30s",
    resetTimeNotice = "Resets at midnight (00:00 local time)",
    isGlobalLimit = false
)

private val MockGlobalBlockedState = BlockingScreenState(
    appName = "All Short Videos",
    dailyLimit = 150,
    consumedCount = 150,
    avoidedCountToday = 24,
    reclaimedTimeFormatted = "14m 00s",
    resetTimeNotice = "Resets at midnight (00:00 local time)",
    isGlobalLimit = true
)

@Preview(name = "Blocking Screen - Instagram Reels", showBackground = true, device = "id:pixel_7")
@Composable
fun InstagramBlockingScreenPreview() {
    ScrollGuardTheme {
        DailyLimitBlockingScreen(
            state = MockInstagramBlockedState,
            onBackToFeedClicked = {},
            onOpenDashboardClicked = {}
        )
    }
}

@Preview(name = "Blocking Screen - YouTube Shorts", showBackground = true, device = "id:pixel_7")
@Composable
fun YouTubeBlockingScreenPreview() {
    ScrollGuardTheme {
        DailyLimitBlockingScreen(
            state = MockYouTubeBlockedState,
            onBackToFeedClicked = {},
            onOpenDashboardClicked = {}
        )
    }
}

@Preview(name = "Blocking Screen - Facebook Reels", showBackground = true, device = "id:pixel_7")
@Composable
fun FacebookBlockingScreenPreview() {
    ScrollGuardTheme {
        DailyLimitBlockingScreen(
            state = MockFacebookBlockedState,
            onBackToFeedClicked = {},
            onOpenDashboardClicked = {}
        )
    }
}

@Preview(name = "Blocking Screen - Global Daily Cap", showBackground = true, device = "id:pixel_7")
@Composable
fun GlobalLimitBlockingScreenPreview() {
    ScrollGuardTheme {
        DailyLimitBlockingScreen(
            state = MockGlobalBlockedState,
            onBackToFeedClicked = {},
            onOpenDashboardClicked = {}
        )
    }
}

/**
 * Safeguard Test: Blocking Screen with Font Scale 1.5x.
 * Ensures the screen remains fully scrollable and actionable without button clipping.
 */
@Preview(
    name = "Blocking Screen - Font Scale 1.5x",
    fontScale = 1.5f,
    showBackground = true,
    device = "id:pixel_7"
)
@Composable
fun BlockingScreenAccessibilityFontScalePreview() {
    ScrollGuardTheme {
        DailyLimitBlockingScreen(
            state = MockInstagramBlockedState,
            onBackToFeedClicked = {},
            onOpenDashboardClicked = {}
        )
    }
}
