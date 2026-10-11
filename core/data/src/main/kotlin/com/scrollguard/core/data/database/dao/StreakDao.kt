package com.scrollguard.core.data.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.scrollguard.core.data.database.entity.StreakEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data access object for the `streaks` table.
 */
@Dao
interface StreakDao {

    /**
     * Observes the active streak entity (id = 1).
     */
    @Query("SELECT * FROM streaks WHERE id = ${StreakEntity.SINGLE_ROW_ID}")
    fun observeStreak(): Flow<StreakEntity?>

    /**
     * Retrieves the active streak entity once.
     */
    @Query("SELECT * FROM streaks WHERE id = ${StreakEntity.SINGLE_ROW_ID}")
    suspend fun getStreak(): StreakEntity?

    /**
     * Upserts the active streak entity.
     */
    @Upsert
    suspend fun upsertStreak(streak: StreakEntity)

    /**
     * Deletes all streak records.
     */
    @Query("DELETE FROM streaks")
    suspend fun clearAllStreaks()
}
