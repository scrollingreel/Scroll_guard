package com.scrollguard.core.designsystem.buddy

import androidx.compose.runtime.Immutable

/**
 * Progressive wellbeing moods for the ScrollBuddy companion mascot.
 *
 * Moods are derived purely from committed daily quota progress against the
 * effective limit — never from timers, speculation, or independent counters.
 */
@Immutable
enum class ScrollBuddyMood(
    val emoji: String,
    val moodLabel: String,
    val message: String,
    val badgeLabel: String
) {
    FRESH(
        emoji = "😄",
        moodLabel = "Fresh",
        message = "Feeling fresh!",
        badgeLabel = "Fresh & focused"
    ),
    OKAY(
        emoji = "🙂",
        moodLabel = "Okay",
        message = "Having a good day!",
        badgeLabel = "Nice & steady"
    ),
    GETTING_TIRED(
        emoji = "😮‍💨",
        moodLabel = "Getting tired",
        message = "Getting a little tired...",
        badgeLabel = "Pacing down"
    ),
    VERY_TIRED(
        emoji = "😫",
        moodLabel = "Very tired",
        message = "Almost at your limit!",
        badgeLabel = "Nearly full"
    ),
    RESTING(
        emoji = "😴",
        moodLabel = "Resting",
        message = "Time for a mindful break.",
        badgeLabel = "Resting now"
    )
}
