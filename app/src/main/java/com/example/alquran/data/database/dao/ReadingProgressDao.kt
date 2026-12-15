package com.example.alquran.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.alquran.data.database.entity.ReadingProgressEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReadingProgressDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveProgress(progress: ReadingProgressEntity)

    @Query(
        """
        SELECT * FROM reading_progress
        WHERE scopeType = :scopeType
        AND scopeNumber = :scopeNumber
        LIMIT 1
        """
    )
    fun getProgress(
        scopeType: String,
        scopeNumber: Int
    ): Flow<ReadingProgressEntity?>

    @Query("SELECT * FROM reading_progress ORDER BY updatedAt DESC")
    fun getAllProgress(): Flow<List<ReadingProgressEntity>>

    @Query(
        """
        DELETE FROM reading_progress
        WHERE scopeType = :scopeType
        AND scopeNumber = :scopeNumber
        """
    )
    suspend fun deleteProgress(
        scopeType: String,
        scopeNumber: Int
    )

    @Query("DELETE FROM reading_progress")
    suspend fun clearAllProgress()
}