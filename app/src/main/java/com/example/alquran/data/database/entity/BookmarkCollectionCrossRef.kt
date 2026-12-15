package com.example.alquran.data.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "bookmark_collection_cross_ref",
    primaryKeys = ["collectionId", "ayahId"],
    foreignKeys = [
        ForeignKey(
            entity = BookmarkCollectionEntity::class,
            parentColumns = ["id"],
            childColumns = ["collectionId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = AyahEntity::class,
            parentColumns = ["id"],
            childColumns = ["ayahId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("collectionId"),
        Index("ayahId")
    ]
)
data class BookmarkCollectionCrossRef(

    val collectionId: Int,

    val ayahId: Int,

    val addedAt: Long = System.currentTimeMillis()
)