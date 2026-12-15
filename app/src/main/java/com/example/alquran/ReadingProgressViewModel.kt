package com.example.alquran

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.alquran.data.database.QuranDatabase
import com.example.alquran.data.database.entity.ReadingProgressEntity
import com.example.alquran.data.repository.ReadingProgressRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class ReadingProgressViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val database = QuranDatabase.getDatabase(
        application.applicationContext
    )

    private val repository = ReadingProgressRepository(
        database.readingProgressDao()
    )

    fun saveProgress(
        scopeType: String,
        scopeNumber: Int,
        lastAyahId: Int,
        readAyahCount: Int,
        totalAyahCount: Int
    ) {
        viewModelScope.launch {
            repository.saveProgress(
                scopeType,
                scopeNumber,
                lastAyahId,
                readAyahCount,
                totalAyahCount
            )
        }
    }

    fun getProgress(
        scopeType: String,
        scopeNumber: Int
    ): Flow<ReadingProgressEntity?> {
        return repository.getProgress(
            scopeType,
            scopeNumber
        )
    }

    fun getAllProgress(): Flow<List<ReadingProgressEntity>> {
        return repository.getAllProgress()
    }

    fun deleteProgress(
        scopeType: String,
        scopeNumber: Int
    ) {
        viewModelScope.launch {
            repository.deleteProgress(
                scopeType,
                scopeNumber
            )
        }
    }

    fun clearAllProgress() {
        viewModelScope.launch {
            repository.clearAllProgress()
        }
    }

    companion object {
        const val SCOPE_JUZ = "JUZ"
        const val SCOPE_SURAH = "SURAH"
    }
}