package com.example.alquran.data.repository

import com.example.alquran.data.database.dao.LastReadDao
import com.example.alquran.data.database.entity.LastReadEntity
import kotlinx.coroutines.flow.Flow

class LastReadRepository(
    private val lastReadDao: LastReadDao
) {

    suspend fun saveLastRead(
        ayahId: Int,
        surahNumber: Int,
        ayahNumber: Int
    ) {
        lastReadDao.saveLastRead(
            LastReadEntity(
                ayahId = ayahId,
                surahNumber = surahNumber,
                ayahNumber = ayahNumber
            )
        )
    }

    fun getLastRead(): Flow<LastReadEntity?> {
        return lastReadDao.getLastRead()
    }

    suspend fun clearLastRead() {
        lastReadDao.clearLastRead()
    }
}
