package com.example.alquran.data.repository

import com.example.alquran.data.database.dao.AyahDao
import com.example.alquran.data.remote.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class QuranTafsirRepository(
    private val ayahDao: AyahDao
) {

    companion object {
        private const val TAFSIR_KEY = "bengali_mokhtasar"
        private const val EXPECTED_AYAH_COUNT = 6236
        private const val EXPECTED_SURAH_COUNT = 114

        const val TAFSIR_VERSION = "1.0.0"
    }

    suspend fun importAllTafsir(): Int =
        withContext(Dispatchers.IO) {

            val totalAyahs = ayahDao.getAyahCount()

            if (totalAyahs != EXPECTED_AYAH_COUNT) {
                throw IllegalStateException(
                    "কুরআনের আয়াতের সংখ্যা সঠিক নয়।"
                )
            }

            for (surahNumber in 1..EXPECTED_SURAH_COUNT) {

                val localAyahCount =
                    ayahDao.getAyahCountBySurah(surahNumber)

                if (localAyahCount <= 0) {
                    throw IllegalStateException(
                        "সূরা $surahNumber-এর আয়াত পাওয়া যায়নি।"
                    )
                }

                val response =
                    RetrofitClient.apiService.getSurahTafsir(
                        tafsirKey = TAFSIR_KEY,
                        surahNumber = surahNumber
                    )

                val tafsirList = response.result

                if (tafsirList.size != localAyahCount) {
                    throw IllegalStateException(
                        "সূরা $surahNumber-এর তাফসিরের সংখ্যা মেলেনি।"
                    )
                }

                // প্রথমে সম্পূর্ণ সূরার তথ্য যাচাই।
                tafsirList.forEachIndexed { index, item ->

                    val apiSurah =
                        item.surahNumber.toIntOrNull()

                    val apiAyah =
                        item.ayahNumber.toIntOrNull()

                    val expectedAyah = index + 1

                    if (apiSurah != surahNumber ||
                        apiAyah != expectedAyah
                    ) {
                        throw IllegalStateException(
                            "সূরা $surahNumber-এর আয়াত নম্বরে অসংগতি পাওয়া গেছে।"
                        )
                    }

                    if (item.tafsir.isBlank()) {
                        throw IllegalStateException(
                            "সূরা $surahNumber-এর আয়াত $expectedAyah-এর তাফসির খালি।"
                        )
                    }
                }

                // যাচাই সফল হলে Database-এ সংরক্ষণ।
                tafsirList.forEach { item ->

                    val updatedRows =
                        ayahDao.updateBanglaSummary(
                            surahNumber = surahNumber,
                            ayahNumber = item.ayahNumber.toInt(),
                            summary = item.tafsir
                        )

                    if (updatedRows != 1) {
                        throw IllegalStateException(
                            "সূরা $surahNumber-এর আয়াত আপডেট করা যায়নি।"
                        )
                    }
                }
            }

            val finalCount =
                ayahDao.getBanglaSummaryCount()

            if (finalCount != EXPECTED_AYAH_COUNT) {
                throw IllegalStateException(
                    "সব আয়াতের তাফসির সংরক্ষণ সম্পূর্ণ হয়নি।"
                )
            }

            finalCount
        }
}
