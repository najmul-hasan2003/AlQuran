package com.example.alquran.data.repository

import com.example.alquran.data.database.dao.ReadingProgressDao
import com.example.alquran.data.database.entity.ReadingProgressEntity
import kotlinx.coroutines.flow.Flow

class ReadingProgressRepository(
    private val readingProgressDao: ReadingProgressDao
) {

    suspend fun saveProgress(
        scopeType: String,
        scopeNumber: Int,
        lastAyahId: Int,
        readAyahCount: Int,
        totalAyahCount: Int
    ) {
        readingProgressDao.saveProgress(
            ReadingProgressEntity(
                scopeType = scopeType,
                scopeNumber = scopeNumber,
                lastAyahId = lastAyahId,
                readAyahCount = readAyahCount,
                totalAyahCount = totalAyahCount
            )
        )
    }

    fun getProgress(
        scopeType: String,
        scopeNumber: Int
    ): Flow<ReadingProgressEntity?> {
        return readingProgressDao.getProgress(
            scopeType,
            scopeNumber
        )
    }

    fun getAllProgress(): Flow<List<ReadingProgressEntity>> {
        return readingProgressDao.getAllProgress()
    }

    suspend fun deleteProgress(
        scopeType: String,
        scopeNumber: Int
    ) {
        readingProgressDao.deleteProgress(
            scopeType,
            scopeNumber
        )
    }

    suspend fun clearAllProgress() {
        readingProgressDao.clearAllProgress()
    }
}