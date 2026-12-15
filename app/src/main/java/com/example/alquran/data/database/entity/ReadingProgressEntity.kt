package com.example.alquran.data.database.entity

import androidx.room.Entity

@Entity(
    tableName = "reading_progress",
    primaryKeys = ["scopeType", "scopeNumber"]
)
data class ReadingProgressEntity(
    val scopeType: String,
    val scopeNumber: Int,
    val lastAyahId: Int,
    val readAyahCount: Int,
    val totalAyahCount: Int,
    val updatedAt: Long = System.currentTimeMillis()
)