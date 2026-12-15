package com.example.alquran.data.database.entity


import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bookmarks")
data class BookmarkEntity(

    @PrimaryKey
    val ayahId: Int,

    val savedAt: Long = System.currentTimeMillis()
)
