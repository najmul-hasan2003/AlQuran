package com.example.alquran.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.alquran.data.database.entity.AyahEntity
import com.example.alquran.data.database.entity.BookmarkEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE ayahId = :ayahId")
    suspend fun removeBookmark(ayahId: Int)

    @Query("SELECT * FROM bookmarks ORDER BY savedAt DESC")
    fun getAllBookmarks(): Flow<List<BookmarkEntity>>

    @Query(
        """
        SELECT EXISTS(
            SELECT 1 FROM bookmarks
            WHERE ayahId = :ayahId
        )
        """
    )
    fun isBookmarked(ayahId: Int): Flow<Boolean>

    @Query(
        """
        SELECT ayahs.*
        FROM ayahs
        INNER JOIN bookmarks
        ON ayahs.id = bookmarks.ayahId
        ORDER BY bookmarks.savedAt DESC
        """
    )
    fun getBookmarkedAyahs(): Flow<List<AyahEntity>>
}