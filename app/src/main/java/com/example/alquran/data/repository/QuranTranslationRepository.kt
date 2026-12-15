package com.example.alquran.data.repository

import com.example.alquran.data.database.dao.AyahDao
import com.example.alquran.data.remote.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class QuranTranslationRepository(
    private val ayahDao: AyahDao
) {

    companion object {
        private const val TRANSLATION_KEY = "bengali_zakaria"
        private const val EXPECTED_AYAH_COUNT = 6236
        private const val EXPECTED_SURAH_COUNT = 114
        const val TRANSLATION_VERSION = "1.1.1"
    }

    /**
     * Downloads and saves Bengali translations.
     *
     * Arabic text and other Ayah fields remain unchanged.
     */
    suspend fun importAllTranslations(): Int =
        withContext(Dispatchers.IO) {

            // Verify that the Arabic Quran is already available.
            val totalAyahs = ayahDao.getAyahCount()

            if (totalAyahs != EXPECTED_AYAH_COUNT) {
                throw IllegalStateException(
                    "Arabic Quran database is incomplete. " +
                            "Expected 6236 ayahs, found $totalAyahs."
                )
            }

            // Import all 114 surahs.
            for (surahNumber in 1..EXPECTED_SURAH_COUNT) {

                val localAyahCount =
                    ayahDao.getAyahCountBySurah(surahNumber)

                if (localAyahCount <= 0) {
                    throw IllegalStateException(
                        "No Arabic ayahs found for surah $surahNumber."
                    )
                }

                // Download this surah's translation.
                val response =
                    RetrofitClient.apiService.getSurahTranslation(
                        translationKey = TRANSLATION_KEY,
                        surahNumber = surahNumber
                    )

                val translations = response.result

                // Verify the number of ayahs.
                if (translations.size != localAyahCount) {
                    throw IllegalStateException(
                        "Ayah count mismatch in surah $surahNumber. " +
                                "Local: $localAyahCount, " +
                                "API: ${translations.size}."
                    )
                }

                // Verify every ayah before saving it.
                translations.forEachIndexed { index, item ->

                    val apiSurahNumber =
                        item.surahNumber.toIntOrNull()
                            ?: throw IllegalStateException(
                                "Invalid surah number in API response."
                            )

                    val apiAyahNumber =
                        item.ayahNumber.toIntOrNull()
                            ?: throw IllegalStateException(
                                "Invalid ayah number in API response."
                            )

                    val expectedAyahNumber = index + 1

                    if (apiSurahNumber != surahNumber ||
                        apiAyahNumber != expectedAyahNumber
                    ) {
                        throw IllegalStateException(
                            "Ayah sequence mismatch at " +
                                    "$surahNumber:$expectedAyahNumber."
                        )
                    }

                    if (item.translation.isBlank()) {
                        throw IllegalStateException(
                            "Empty translation at " +
                                    "$surahNumber:$expectedAyahNumber."
                        )
                    }
                }

                // Save translations without changing Arabic text.
                translations.forEach { item ->

                    val updatedRows =
                        ayahDao.updateBanglaTranslation(
                            surahNumber = surahNumber,
                            ayahNumber = item.ayahNumber.toInt(),
                            translation = item.translation
                        )

                    if (updatedRows != 1) {
                        throw IllegalStateException(
                            "Could not save translation at " +
                                    "$surahNumber:${item.ayahNumber}."
                        )
                    }
                }
            }

            // Verify the final translation count.
            val finalTranslationCount =
                ayahDao.getBanglaTranslationCount()

            if (finalTranslationCount != EXPECTED_AYAH_COUNT) {
                throw IllegalStateException(
                    "Translation import verification failed. " +
                            "Expected 6236 translations, " +
                            "found $finalTranslationCount."
                )
            }

            finalTranslationCount
        }
}
