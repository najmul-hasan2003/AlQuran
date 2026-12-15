package com.example.alquran.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_goals")
data class DailyGoalEntity(
    @PrimaryKey
    val date: String,
    val targetAyahCount: Int,
    val completedAyahCount: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)