package com.example.alquran.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.alquran.data.database.entity.AyahEntity
import com.example.alquran.data.database.entity.BookmarkCollectionEntity
import com.example.alquran.data.database.entity.BookmarkCollectionCrossRef
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkCollectionDao {

    // Create a collection
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun createCollection(
        collection: BookmarkCollectionEntity
    ): Long

    // Get all collections
    @Query(
        """
        SELECT * FROM bookmark_collections
        ORDER BY createdAt DESC
        """
    )
    fun getAllCollections(): Flow<List<BookmarkCollectionEntity>>

    // Get a collection by ID
    @Query(
        """
        SELECT * FROM bookmark_collections
        WHERE id = :collectionId
        LIMIT 1
        """
    )
    suspend fun getCollectionById(
        collectionId: Int
    ): BookmarkCollectionEntity?

    // Rename collection
    @Query(
        """
        UPDATE bookmark_collections
        SET name = :newName
        WHERE id = :collectionId
        """
    )
    suspend fun renameCollection(
        collectionId: Int,
        newName: String
    )

    // Delete collection
    @Query(
        """
        DELETE FROM bookmark_collections
        WHERE id = :collectionId
        """
    )
    suspend fun deleteCollection(
        collectionId: Int
    )

    // Add ayah to collection
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addAyahToCollection(
        crossRef: BookmarkCollectionCrossRef
    )

    // Remove ayah from collection
    @Query(
        """
        DELETE FROM bookmark_collection_cross_ref
        WHERE collectionId = :collectionId
        AND ayahId = :ayahId
        """
    )
    suspend fun removeAyahFromCollection(
        collectionId: Int,
        ayahId: Int
    )

    // Get ayahs in a collection
    @Transaction
    @Query(
        """
        SELECT ayahs.*
        FROM ayahs
        INNER JOIN bookmark_collection_cross_ref
        ON ayahs.id = bookmark_collection_cross_ref.ayahId
        WHERE bookmark_collection_cross_ref.collectionId = :collectionId
        ORDER BY bookmark_collection_cross_ref.addedAt DESC
        """
    )
    fun getCollectionAyahs(
        collectionId: Int
    ): Flow<List<AyahEntity>>

    // Check whether an ayah belongs to a collection
    @Query(
        """
        SELECT EXISTS(
            SELECT 1
            FROM bookmark_collection_cross_ref
            WHERE collectionId = :collectionId
            AND ayahId = :ayahId
        )
        """
    )
    suspend fun isAyahInCollection(
        collectionId: Int,
        ayahId: Int
    ): Boolean

    // Get collection count
    @Query(
        """
        SELECT COUNT(*)
        FROM bookmark_collection_cross_ref
        WHERE collectionId = :collectionId
        """
    )
    fun getCollectionAyahCount(
        collectionId: Int
    ): Flow<Int>
}
