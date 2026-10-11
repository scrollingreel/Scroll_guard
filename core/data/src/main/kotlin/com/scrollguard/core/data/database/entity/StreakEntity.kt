package com.scrollguard.core.data.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity storing the user's ongoing and best digital wellbeing streaks.
 * Single-row table with constant primary key id = 1.
 */
@Entity(tableName = "streaks")
data class StreakEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: Int = SINGLE_ROW_ID,

    @ColumnInfo(name = "currentStreakDays")
    val currentStreakDays: Int = 0,

    @ColumnInfo(name = "bestStreakDays")
    val bestStreakDays: Int = 0,

    @ColumnInfo(name = "lastActiveDateKey")
    val lastActiveDateKey: String? = null
) {
    companion object {
        const val SINGLE_ROW_ID = 1
    }
}
