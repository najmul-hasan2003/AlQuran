package com.example.alquran.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.alquran.data.database.entity.DailyGoalEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyGoalDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveDailyGoal(goal: DailyGoalEntity)

    @Query(
        """
        SELECT * FROM daily_goals
        WHERE date = :date
        LIMIT 1
        """
    )
    fun getDailyGoal(date: String): Flow<DailyGoalEntity?>

    @Query(
        """
        SELECT * FROM daily_goals
        ORDER BY date DESC
        """
    )
    fun getAllDailyGoals(): Flow<List<DailyGoalEntity>>

    @Query(
        """
        UPDATE daily_goals
        SET targetAyahCount = :targetCount,
            updatedAt = :updatedAt
        WHERE date = :date
        """
    )
    suspend fun updateTarget(
        date: String,
        targetCount: Int,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query(
        """
        UPDATE daily_goals
        SET completedAyahCount = :completedCount,
            updatedAt = :updatedAt
        WHERE date = :date
        """
    )
    suspend fun updateCompletedCount(
        date: String,
        completedCount: Int,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM daily_goals WHERE date = :date")
    suspend fun deleteDailyGoal(date: String)
}