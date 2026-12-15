package com.example.alquran.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.alquran.data.database.entity.AyahEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AyahDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAyahs(ayahs: List<AyahEntity>)

    @Query("SELECT COUNT(*) FROM ayahs")
    suspend fun getAyahCount(): Int

    @Query(
        """
        SELECT COUNT(*) FROM ayahs
        WHERE juzNumber < 1 OR juzNumber > 30
        """
    )
    suspend fun getAyahsWithInvalidJuzCount(): Int

    @Query("DELETE FROM ayahs")
    suspend fun deleteAllAyahs()

    @Query(
        """
        SELECT * FROM ayahs
        WHERE id = :ayahId
        LIMIT 1
        """
    )
    suspend fun getAyahById(ayahId: Int): AyahEntity?

    @Query(
        """
        SELECT COUNT(*) FROM ayahs
        WHERE surahNumber = :surahNumber
        """
    )
    suspend fun getAyahCountBySurah(
        surahNumber: Int
    ): Int

    @Query(
        """
        UPDATE ayahs
        SET banglaTranslation = :translation
        WHERE surahNumber = :surahNumber
        AND ayahNumber = :ayahNumber
        """
    )
    suspend fun updateBanglaTranslation(
        surahNumber: Int,
        ayahNumber: Int,
        translation: String
    ): Int

    @Query(
        """
        SELECT COUNT(*) FROM ayahs
        WHERE banglaTranslation != ''
        """
    )
    suspend fun getBanglaTranslationCount(): Int

    @Query(
        """
        UPDATE ayahs
        SET banglaSummary = :summary
        WHERE surahNumber = :surahNumber
        AND ayahNumber = :ayahNumber
        """
    )
    suspend fun updateBanglaSummary(
        surahNumber: Int,
        ayahNumber: Int,
        summary: String
    ): Int

    @Query(
        """
        SELECT COUNT(*) FROM ayahs
        WHERE banglaSummary != ''
        """
    )
    suspend fun getBanglaSummaryCount(): Int

    @Query(
        """
        SELECT * FROM ayahs
        WHERE juzNumber = :juzNumber
        ORDER BY id ASC
        """
    )
    fun getAyahsByJuz(
        juzNumber: Int
    ): Flow<List<AyahEntity>>

    @Query(
        """
        SELECT * FROM ayahs
        WHERE surahNumber = :surahNumber
        ORDER BY ayahNumber ASC
        """
    )
    fun getAyahsBySurah(
        surahNumber: Int
    ): Flow<List<AyahEntity>>

    @Query(
        """
        SELECT * FROM ayahs
        WHERE
        (
            (
                :category = 'all'
                AND (
                    arabicText LIKE '%' || :query || '%'
                    OR banglaPronunciation LIKE '%' || :query || '%'
                    OR banglaTranslation LIKE '%' || :query || '%'
                    OR banglaSummary LIKE '%' || :query || '%'
                )
            )
            OR
            (
                :category = 'arabic'
                AND arabicText LIKE '%' || :query || '%'
            )
            OR
            (
                :category = 'pronunciation'
                AND banglaPronunciation LIKE '%' || :query || '%'
            )
            OR
            (
                :category = 'translation'
                AND banglaTranslation LIKE '%' || :query || '%'
            )
            OR
            (
                :category = 'tafsir'
                AND banglaSummary LIKE '%' || :query || '%'
            )
        )
        AND (:juzNumber = 0 OR juzNumber = :juzNumber)
        AND (:surahNumber = 0 OR surahNumber = :surahNumber)
        ORDER BY id ASC
        """
    )
    fun searchAyahsAdvanced(
        query: String,
        category: String,
        juzNumber: Int,
        surahNumber: Int
    ): Flow<List<AyahEntity>>

    @Query(
        """
        SELECT * FROM ayahs
        WHERE arabicText LIKE '%' || :query || '%'
        OR banglaPronunciation LIKE '%' || :query || '%'
        OR banglaTranslation LIKE '%' || :query || '%'
        OR banglaSummary LIKE '%' || :query || '%'
        ORDER BY id ASC
        """
    )
    fun searchAyahs(
        query: String
    ): Flow<List<AyahEntity>>

    @Query("SELECT * FROM ayahs ORDER BY id ASC")
    fun getAllAyahs(): Flow<List<AyahEntity>>
}