package com.example.alquran.data.repository

import com.example.alquran.data.database.dao.BookmarkCollectionDao
import com.example.alquran.data.database.entity.AyahEntity
import com.example.alquran.data.database.entity.BookmarkCollectionEntity
import com.example.alquran.data.database.entity.BookmarkCollectionCrossRef
import kotlinx.coroutines.flow.Flow

class BookmarkCollectionRepository(
    private val bookmarkCollectionDao: BookmarkCollectionDao
) {

    // Create collection
    suspend fun createCollection(name: String): Long {

        val cleanName = name.trim()

        require(cleanName.isNotBlank()) {
            "Collection name cannot be empty"
        }

        return bookmarkCollectionDao.createCollection(
            BookmarkCollectionEntity(
                name = cleanName
            )
        )
    }

    // Get all collections
    fun getAllCollections(): Flow<List<BookmarkCollectionEntity>> {
        return bookmarkCollectionDao.getAllCollections()
    }

    // Get collection by ID
    suspend fun getCollectionById(
        collectionId: Int
    ): BookmarkCollectionEntity? {

        return bookmarkCollectionDao.getCollectionById(
            collectionId
        )
    }

    // Rename collection
    suspend fun renameCollection(
        collectionId: Int,
        newName: String
    ) {

        val cleanName = newName.trim()

        require(cleanName.isNotBlank()) {
            "Collection name cannot be empty"
        }

        bookmarkCollectionDao.renameCollection(
            collectionId = collectionId,
            newName = cleanName
        )
    }

    // Delete collection
    suspend fun deleteCollection(collectionId: Int) {

        bookmarkCollectionDao.deleteCollection(collectionId)
    }

    // Add ayah to collection
    suspend fun addAyahToCollection(
        collectionId: Int,
        ayahId: Int
    ) {

        bookmarkCollectionDao.addAyahToCollection(
            BookmarkCollectionCrossRef(
                collectionId = collectionId,
                ayahId = ayahId
            )
        )
    }

    // Remove ayah from collection
    suspend fun removeAyahFromCollection(
        collectionId: Int,
        ayahId: Int
    ) {

        bookmarkCollectionDao.removeAyahFromCollection(
            collectionId = collectionId,
            ayahId = ayahId
        )
    }

    // Get ayahs from collection
    fun getCollectionAyahs(
        collectionId: Int
    ): Flow<List<AyahEntity>> {

        return bookmarkCollectionDao.getCollectionAyahs(
            collectionId
        )
    }

    // Check ayah in collection
    suspend fun isAyahInCollection(
        collectionId: Int,
        ayahId: Int
    ): Boolean {

        return bookmarkCollectionDao.isAyahInCollection(
            collectionId = collectionId,
            ayahId = ayahId
        )
    }

    // Get ayah count
    fun getCollectionAyahCount(
        collectionId: Int
    ): Flow<Int> {

        return bookmarkCollectionDao.getCollectionAyahCount(
            collectionId
        )
    }
}
