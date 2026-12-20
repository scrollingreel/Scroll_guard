package com.scrollguard.core.designsystem.buddy

import org.junit.Assert.assertEquals
import org.junit.Test

class ScrollBuddyMoodResolverTest {

    @Test
    fun resolvePercentBoundaries_matchExactSpecification() {
        assertEquals(ScrollBuddyMood.FRESH, ScrollBuddyMoodResolver.resolve(0, 100))
        assertEquals(ScrollBuddyMood.FRESH, ScrollBuddyMoodResolver.resolve(49, 100))
        assertEquals(ScrollBuddyMood.OKAY, ScrollBuddyMoodResolver.resolve(50, 100))
        assertEquals(ScrollBuddyMood.OKAY, ScrollBuddyMoodResolver.resolve(69, 100))
        assertEquals(ScrollBuddyMood.GETTING_TIRED, ScrollBuddyMoodResolver.resolve(70, 100))
        assertEquals(ScrollBuddyMood.GETTING_TIRED, ScrollBuddyMoodResolver.resolve(84, 100))
        assertEquals(ScrollBuddyMood.VERY_TIRED, ScrollBuddyMoodResolver.resolve(85, 100))
        assertEquals(ScrollBuddyMood.VERY_TIRED, ScrollBuddyMoodResolver.resolve(99, 100))
        assertEquals(ScrollBuddyMood.RESTING, ScrollBuddyMoodResolver.resolve(100, 100))
        assertEquals(ScrollBuddyMood.RESTING, ScrollBuddyMoodResolver.resolve(140, 100))
    }

    @Test
    fun resolveNormalizedProgress_handlesDefensiveEdgeCases() {
        assertEquals(ScrollBuddyMood.FRESH, ScrollBuddyMoodResolver.resolve(-0.5f))
        assertEquals(ScrollBuddyMood.FRESH, ScrollBuddyMoodResolver.resolve(Float.NaN))
        assertEquals(ScrollBuddyMood.FRESH, ScrollBuddyMoodResolver.resolve(currentCount = 50, effectiveLimit = 0))
        assertEquals(ScrollBuddyMood.FRESH, ScrollBuddyMoodResolver.resolve(currentCount = 50, effectiveLimit = -10))
        assertEquals(ScrollBuddyMood.FRESH, ScrollBuddyMoodResolver.resolve(currentCount = -5, effectiveLimit = 100))
        assertEquals(ScrollBuddyMood.RESTING, ScrollBuddyMoodResolver.resolve(Float.POSITIVE_INFINITY))
    }

    @Test
    fun moodExpressionsAndMessages_matchSpecification() {
        assertEquals("😄", ScrollBuddyMood.FRESH.emoji)
        assertEquals("Feeling fresh!", ScrollBuddyMood.FRESH.message)

        assertEquals("🙂", ScrollBuddyMood.OKAY.emoji)
        assertEquals("Having a good day!", ScrollBuddyMood.OKAY.message)

        assertEquals("😮‍💨", ScrollBuddyMood.GETTING_TIRED.emoji)
        assertEquals("Getting a little tired...", ScrollBuddyMood.GETTING_TIRED.message)

        assertEquals("😫", ScrollBuddyMood.VERY_TIRED.emoji)
        assertEquals("Almost at your limit!", ScrollBuddyMood.VERY_TIRED.message)

        assertEquals("😴", ScrollBuddyMood.RESTING.emoji)
        assertEquals("Time for a mindful break.", ScrollBuddyMood.RESTING.message)
    }
}
