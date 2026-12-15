package com.example.alquran.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bookmark_collections")
data class BookmarkCollectionEntity(

    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val name: String,

    val createdAt: Long = System.currentTimeMillis()
)