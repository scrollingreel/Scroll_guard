package com.scrollguard.android.ui.onboarding

/**
 * Specification for the 4 educational onboarding slides.
 */
enum class OnboardingPage(
    val title: String,
    val subtitle: String,
    val description: String,
    val iconKey: String
) {
    WELCOME(
        title = "Reclaim Your Attention",
        subtitle = "Digital wellbeing for the short-form era",
        description = "ScrollGuard is your offline companion for mindful digital habits. Instead of locking your entire phone or blocking messaging feeds, ScrollGuard helps you set intentional limits on algorithm-driven short video loops.",
        iconKey = "shield"
    ),
    SUPPORTED_APPS(
        title = "Built for Reels & Shorts",
        subtitle = "Instagram Reels • YouTube Shorts • Facebook Reels",
        description = "ScrollGuard identifies short-video viewing sessions when you enter dedicated Reels or Shorts screens. Normal photo feeds, direct messages, stories, and search stay unobstructed. Detection heuristics prefer under-counting over false positives.",
        iconKey = "video"
    ),
    LIMITS_AND_COUNTER(
        title = "Mindful Boundaries & Floating Counter",
        subtitle = "Real-time feedback without gesture interference",
        description = "An unobtrusive floating counter displays your watched count vs daily limit. All touches and gestures pass through seamlessly to the underlying app. When your daily limit is reached, a calm intervention screen helps you break the scrolling trance.",
        iconKey = "gauge"
    ),
    ACCESSIBILITY_DISCLOSURE(
        title = "100% Offline & Transparent",
        subtitle = "Zero internet permissions • Strictly on-device",
        description = "ScrollGuard uses Android's AccessibilityService solely to identify player layout structures of supported apps. We never read text, messages, captions, comments, or URLs. No data ever leaves your device. Activation is completely voluntary.",
        iconKey = "lock"
    );

    val isLastPage: Boolean get() = this == ACCESSIBILITY_DISCLOSURE

    companion object {
        val TOTAL_PAGES: Int = entries.size
    }
}
