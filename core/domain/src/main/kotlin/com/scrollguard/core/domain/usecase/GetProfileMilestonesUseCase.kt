package com.scrollguard.core.domain.usecase

import com.scrollguard.core.domain.model.ReclaimedTimeMetrics
import com.scrollguard.core.domain.model.StreakRecord
import com.scrollguard.core.domain.model.WellbeingMilestone
import javax.inject.Inject

/**
 * Evaluates user digital wellbeing achievements based on authoritative Room streaks
 * and cumulative avoided short-video statistics.
 *
 * All unlocking conditions are deterministic and derived exclusively from verified
 * on-device metrics without data fabrication.
 */
class GetProfileMilestonesUseCase @Inject constructor() {

    operator fun invoke(
        streak: StreakRecord,
        totalAvoidedVideos: Int
    ): List<WellbeingMilestone> {
        val safeAvoided = totalAvoidedVideos.coerceAtLeast(0)
        val maxStreak = maxOf(streak.currentStreakDays, streak.bestStreakDays).coerceAtLeast(0)
        val secondsSaved = safeAvoided.toLong() * ReclaimedTimeMetrics.AVERAGE_SECONDS_PER_VIDEO
        val targetSeconds = 10L * 3600L // 10 hours = 36,000 seconds

        // 1. First Shield: Blocked at least 1 short-video binge
        val firstShieldUnlocked = safeAvoided >= 1
        val firstShieldProgress = if (firstShieldUnlocked) 1.0f else safeAvoided.toFloat()

        // 2. 3-Day Discipline: Honored limits for 3 consecutive days
        val threeDayUnlocked = maxStreak >= 3
        val threeDayProgress = if (threeDayUnlocked) 1.0f else (maxStreak.toFloat() / 3.0f).coerceIn(0.0f, 1.0f)

        // 3. Week Warrior: Honored limits for 7 consecutive days
        val weekWarriorUnlocked = maxStreak >= 7
        val weekWarriorProgress = if (weekWarriorUnlocked) 1.0f else (maxStreak.toFloat() / 7.0f).coerceIn(0.0f, 1.0f)

        // 4. Month Master: Honored limits for 30 consecutive days
        val monthMasterUnlocked = maxStreak >= 30
        val monthMasterProgress = if (monthMasterUnlocked) 1.0f else (maxStreak.toFloat() / 30.0f).coerceIn(0.0f, 1.0f)

        // 5. Century Savior: 100 total short videos avoided
        val centurySaviorUnlocked = safeAvoided >= 100
        val centurySaviorProgress = if (centurySaviorUnlocked) 1.0f else (safeAvoided.toFloat() / 100.0f).coerceIn(0.0f, 1.0f)

        // 6. Time Guardian: Reclaimed 10 hours of life (36,000 seconds)
        val timeGuardianUnlocked = secondsSaved >= targetSeconds
        val timeGuardianProgress = if (timeGuardianUnlocked) 1.0f else (secondsSaved.toFloat() / targetSeconds.toFloat()).coerceIn(0.0f, 1.0f)

        return listOf(
            WellbeingMilestone(
                id = WellbeingMilestone.ID_FIRST_SHIELD,
                title = "First Shield",
                description = "Blocked first short-form binge attempt",
                isUnlocked = firstShieldUnlocked,
                progress = firstShieldProgress,
                progressText = if (firstShieldUnlocked) "Achieved" else "$safeAvoided / 1 avoided",
                iconKey = "shield"
            ),
            WellbeingMilestone(
                id = WellbeingMilestone.ID_THREE_DAY_STREAK,
                title = "3-Day Discipline",
                description = "3 consecutive days honoring daily limits",
                isUnlocked = threeDayUnlocked,
                progress = threeDayProgress,
                progressText = if (threeDayUnlocked) "Achieved" else "$maxStreak / 3 days",
                iconKey = "flame"
            ),
            WellbeingMilestone(
                id = WellbeingMilestone.ID_WEEK_WARRIOR,
                title = "Week Warrior",
                description = "7 consecutive days honoring daily limits",
                isUnlocked = weekWarriorUnlocked,
                progress = weekWarriorProgress,
                progressText = if (weekWarriorUnlocked) "Achieved" else "$maxStreak / 7 days",
                iconKey = "award"
            ),
            WellbeingMilestone(
                id = WellbeingMilestone.ID_MONTH_MASTER,
                title = "Month Master",
                description = "30 consecutive days honoring daily limits",
                isUnlocked = monthMasterUnlocked,
                progress = monthMasterProgress,
                progressText = if (monthMasterUnlocked) "Achieved" else "$maxStreak / 30 days",
                iconKey = "crown"
            ),
            WellbeingMilestone(
                id = WellbeingMilestone.ID_CENTURY_SAVIOR,
                title = "Century Savior",
                description = "100 total short videos avoided",
                isUnlocked = centurySaviorUnlocked,
                progress = centurySaviorProgress,
                progressText = if (centurySaviorUnlocked) "Achieved" else "$safeAvoided / 100 avoided",
                iconKey = "star"
            ),
            WellbeingMilestone(
                id = WellbeingMilestone.ID_TIME_GUARDIAN,
                title = "Time Guardian",
                description = "Reclaimed 10 hours of intentional life",
                isUnlocked = timeGuardianUnlocked,
                progress = timeGuardianProgress,
                progressText = if (timeGuardianUnlocked) "Achieved" else "${secondsSaved / 3600}h / 10h",
                iconKey = "clock"
            )
        )
    }
}
