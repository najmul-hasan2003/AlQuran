package com.example.alquran.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "last_read")
data class LastReadEntity(

    @PrimaryKey
    val id: Int = 1,

    val ayahId: Int,

    val surahNumber: Int,

    val ayahNumber: Int,

    val updatedAt: Long = System.currentTimeMillis()
)
