package com.example.alquran.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.alquran.data.database.entity.LastReadEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LastReadDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveLastRead(lastRead: LastReadEntity)

    @Query("SELECT * FROM last_read WHERE id = 1 LIMIT 1")
    fun getLastRead(): Flow<LastReadEntity?>

    @Query("DELETE FROM last_read")
    suspend fun clearLastRead()
}
