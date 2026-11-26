package com.scrollguard.core.domain.model

/**
 * Immutable domain model representing a digital wellbeing achievement milestone.
 *
 * @property id Unique stable identifier for the milestone.
 * @property title Human-readable achievement title.
 * @property description Descriptive explanation of the habit requirement.
 * @property isUnlocked Whether the milestone condition has been satisfied.
 * @property progress Completion progress ratio normalized from 0.0f to 1.0f.
 * @property progressText Human-readable progress indicator (e.g. "3 / 7 days", "Achieved").
 * @property iconKey Symbolic key for UI badge rendering.
 */
data class WellbeingMilestone(
    val id: String,
    val title: String,
    val description: String,
    val isUnlocked: Boolean,
    val progress: Float,
    val progressText: String,
    val iconKey: String
) {
    companion object {
        const val ID_FIRST_SHIELD = "first_shield"
        const val ID_THREE_DAY_STREAK = "three_day_streak"
        const val ID_WEEK_WARRIOR = "week_warrior"
        const val ID_MONTH_MASTER = "month_master"
        const val ID_CENTURY_SAVIOR = "century_savior"
        const val ID_TIME_GUARDIAN = "time_guardian"
    }
}
