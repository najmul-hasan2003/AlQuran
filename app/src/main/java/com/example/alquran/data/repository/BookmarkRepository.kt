package com.example.alquran.data.repository

import com.example.alquran.data.database.dao.BookmarkDao
import com.example.alquran.data.database.entity.AyahEntity
import com.example.alquran.data.database.entity.BookmarkEntity
import kotlinx.coroutines.flow.Flow

class BookmarkRepository(
    private val bookmarkDao: BookmarkDao
) {

    suspend fun addBookmark(ayahId: Int) {

        bookmarkDao.addBookmark(
            BookmarkEntity(
                ayahId = ayahId
            )
        )
    }

    suspend fun removeBookmark(ayahId: Int) {

        bookmarkDao.removeBookmark(ayahId)
    }

    fun getAllBookmarks(): Flow<List<BookmarkEntity>> {

        return bookmarkDao.getAllBookmarks()
    }

    fun isBookmarked(ayahId: Int): Flow<Boolean> {

        return bookmarkDao.isBookmarked(ayahId)
    }

    fun getBookmarkedAyahs(): Flow<List<AyahEntity>> {

        return bookmarkDao.getBookmarkedAyahs()
    }
}