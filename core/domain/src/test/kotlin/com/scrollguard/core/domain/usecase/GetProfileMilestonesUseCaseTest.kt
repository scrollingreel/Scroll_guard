package com.scrollguard.core.domain.usecase

import com.scrollguard.core.domain.model.StreakRecord
import com.scrollguard.core.domain.model.WellbeingMilestone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class GetProfileMilestonesUseCaseTest {

    private lateinit var useCase: GetProfileMilestonesUseCase

    @Before
    fun setUp() {
        useCase = GetProfileMilestonesUseCase()
    }

    @Test
    fun zeroMetrics_allMilestonesLockedWithZeroProgress() {
        val streak = StreakRecord(currentStreakDays = 0, bestStreakDays = 0)
        val milestones = useCase(streak = streak, totalAvoidedVideos = 0)

        assertEquals(6, milestones.size)
        milestones.forEach { milestone ->
            assertFalse("Expected ${milestone.title} to be locked", milestone.isUnlocked)
            assertEquals(0.0f, milestone.progress, 0.001f)
        }
    }

    @Test
    fun singleAvoidedVideo_unlocksFirstShieldOnly() {
        val streak = StreakRecord(currentStreakDays = 0, bestStreakDays = 0)
        val milestones = useCase(streak = streak, totalAvoidedVideos = 1)

        val firstShield = milestones.first { it.id == WellbeingMilestone.ID_FIRST_SHIELD }
        assertTrue(firstShield.isUnlocked)
        assertEquals(1.0f, firstShield.progress, 0.001f)
        assertEquals("Achieved", firstShield.progressText)

        // Other milestones remain locked
        val threeDay = milestones.first { it.id == WellbeingMilestone.ID_THREE_DAY_STREAK }
        assertFalse(threeDay.isUnlocked)
        val century = milestones.first { it.id == WellbeingMilestone.ID_CENTURY_SAVIOR }
        assertFalse(century.isUnlocked)
    }

    @Test
    fun streaksUnlockAtExactThresholds_evaluatesBestOrCurrentStreak() {
        // Test 3 days
        val streak3 = StreakRecord(currentStreakDays = 3, bestStreakDays = 1)
        val milestones3 = useCase(streak = streak3, totalAvoidedVideos = 0)
        assertTrue(milestones3.first { it.id == WellbeingMilestone.ID_THREE_DAY_STREAK }.isUnlocked)
        assertFalse(milestones3.first { it.id == WellbeingMilestone.ID_WEEK_WARRIOR }.isUnlocked)

        // Test 7 days on bestStreakDays
        val streak7 = StreakRecord(currentStreakDays = 2, bestStreakDays = 7)
        val milestones7 = useCase(streak = streak7, totalAvoidedVideos = 0)
        assertTrue(milestones7.first { it.id == WellbeingMilestone.ID_THREE_DAY_STREAK }.isUnlocked)
        assertTrue(milestones7.first { it.id == WellbeingMilestone.ID_WEEK_WARRIOR }.isUnlocked)
        assertFalse(milestones7.first { it.id == WellbeingMilestone.ID_MONTH_MASTER }.isUnlocked)

        // Test 30 days
        val streak30 = StreakRecord(currentStreakDays = 30, bestStreakDays = 30)
        val milestones30 = useCase(streak = streak30, totalAvoidedVideos = 0)
        assertTrue(milestones30.first { it.id == WellbeingMilestone.ID_MONTH_MASTER }.isUnlocked)
    }

    @Test
    fun volumeMilestones_unlockAtCenturyAndTenHours() {
        // 100 avoided videos unlocks Century Savior
        val milestones100 = useCase(streak = StreakRecord(), totalAvoidedVideos = 100)
        val centurySavior = milestones100.first { it.id == WellbeingMilestone.ID_CENTURY_SAVIOR }
        assertTrue(centurySavior.isUnlocked)
        assertEquals(1.0f, centurySavior.progress, 0.001f)
        assertEquals("Achieved", centurySavior.progressText)

        // 10 hours = 36,000 seconds. At 35 seconds/video: 1029 videos = 36,015 seconds >= 36,000 seconds
        val milestones1029 = useCase(streak = StreakRecord(), totalAvoidedVideos = 1029)
        val timeGuardian = milestones1029.first { it.id == WellbeingMilestone.ID_TIME_GUARDIAN }
        assertTrue(timeGuardian.isUnlocked)
        assertEquals(1.0f, timeGuardian.progress, 0.001f)
        assertEquals("Achieved", timeGuardian.progressText)
    }

    @Test
    fun intermediateProgress_calculatesAccuratePercentages() {
        val streak = StreakRecord(currentStreakDays = 1, bestStreakDays = 2) // max = 2
        val milestones = useCase(streak = streak, totalAvoidedVideos = 50)

        val threeDay = milestones.first { it.id == WellbeingMilestone.ID_THREE_DAY_STREAK }
        assertEquals(2.0f / 3.0f, threeDay.progress, 0.001f)
        assertEquals("2 / 3 days", threeDay.progressText)

        val century = milestones.first { it.id == WellbeingMilestone.ID_CENTURY_SAVIOR }
        assertEquals(0.5f, century.progress, 0.001f)
        assertEquals("50 / 100 avoided", century.progressText)
    }

    @Test
    fun negativeInputs_handledSafelyWithoutCrashing() {
        val streak = StreakRecord(currentStreakDays = -5, bestStreakDays = -1)
        val milestones = useCase(streak = streak, totalAvoidedVideos = -10)

        assertEquals(6, milestones.size)
        milestones.forEach { milestone ->
            assertFalse(milestone.isUnlocked)
            assertEquals(0.0f, milestone.progress, 0.001f)
        }
    }
}
