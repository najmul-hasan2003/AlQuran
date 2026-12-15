package com.example.alquran.data.repository

import android.content.Context
import android.util.Xml
import com.example.alquran.data.database.dao.AyahDao
import com.example.alquran.data.database.entity.AyahEntity
import com.example.alquran.data.model.JuzBoundary
import com.example.alquran.data.model.JuzBoundaryData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser

class QuranRepository(
    private val context: Context,
    private val ayahDao: AyahDao
) {

    companion object {
        private const val QURAN_XML_FILE = "tanzil_quran.xml"
        private const val EXPECTED_SURAH_COUNT = 114
        private const val EXPECTED_AYAH_COUNT = 6236
        private const val EXPECTED_JUZ_COUNT = 30
    }

    private val initializationMutex = Mutex()

    suspend fun initializeOfflineData() {
        initializationMutex.withLock {
            withContext(Dispatchers.IO) {

                validateJuzBoundaries()

                val existingCount = ayahDao.getAyahCount()

                if (existingCount == EXPECTED_AYAH_COUNT) {

                    val invalidJuzCount =
                        ayahDao.getAyahsWithInvalidJuzCount()

                    if (invalidJuzCount != 0) {
                        throw IllegalStateException(
                            "Quran database contains invalid Juz numbers. " +
                                    "Existing data has been preserved."
                        )
                    }

                    return@withContext
                }

                if (existingCount > 0) {
                    throw IllegalStateException(
                        "Incomplete Quran database: " +
                                "$existingCount of $EXPECTED_AYAH_COUNT ayahs found. " +
                                "Existing data has been preserved."
                    )
                }

                val ayahs = readQuranFromXml()

                if (ayahs.size != EXPECTED_AYAH_COUNT) {
                    throw IllegalStateException(
                        "Expected $EXPECTED_AYAH_COUNT ayahs, " +
                                "but found ${ayahs.size}."
                    )
                }

                ayahDao.insertAyahs(ayahs)

                val finalCount = ayahDao.getAyahCount()

                if (finalCount != EXPECTED_AYAH_COUNT) {
                    throw IllegalStateException(
                        "Quran import verification failed. " +
                                "Expected $EXPECTED_AYAH_COUNT ayahs, " +
                                "but found $finalCount."
                    )
                }

                val invalidCount =
                    ayahDao.getAyahsWithInvalidJuzCount()

                if (invalidCount != 0) {
                    throw IllegalStateException(
                        "Some ayahs have invalid Juz numbers."
                    )
                }
            }
        }
    }

    suspend fun updateBanglaTranslation(
        surahNumber: Int,
        ayahNumber: Int,
        translation: String
    ): Boolean {
        if (surahNumber !in 1..EXPECTED_SURAH_COUNT) {
            return false
        }

        if (ayahNumber < 1 || translation.isBlank()) {
            return false
        }

        return withContext(Dispatchers.IO) {
            ayahDao.updateBanglaTranslation(
                surahNumber = surahNumber,
                ayahNumber = ayahNumber,
                translation = translation.trim()
            ) > 0
        }
    }

    suspend fun getBanglaTranslationCount(): Int {
        return withContext(Dispatchers.IO) {
            ayahDao.getBanglaTranslationCount()
        }
    }

    private fun readQuranFromXml(): List<AyahEntity> {

        val result = mutableListOf<AyahEntity>()

        var currentSurah = 0
        var expectedSurah = 1
        var expectedAyah = 1
        var totalSurahs = 0
        var currentJuzIndex = 0

        val boundaries = JuzBoundaryData.boundaries

        context.assets.open(QURAN_XML_FILE).use { input ->

            val parser = Xml.newPullParser()

            parser.setFeature(
                XmlPullParser.FEATURE_PROCESS_NAMESPACES,
                false
            )

            parser.setInput(input, "UTF-8")

            var eventType = parser.eventType

            while (eventType != XmlPullParser.END_DOCUMENT) {

                if (eventType == XmlPullParser.START_TAG) {

                    when (parser.name) {

                        "sura" -> {

                            val surahNumber =
                                parser.getAttributeValue(
                                    null,
                                    "index"
                                )?.toIntOrNull()
                                    ?: throw IllegalStateException(
                                        "Invalid surah index."
                                    )

                            if (surahNumber != expectedSurah) {
                                throw IllegalStateException(
                                    "Unexpected surah: $surahNumber"
                                )
                            }

                            currentSurah = surahNumber
                            expectedSurah++
                            expectedAyah = 1
                            totalSurahs++
                        }

                        "aya" -> {

                            if (currentSurah == 0) {
                                throw IllegalStateException(
                                    "Ayah found outside surah."
                                )
                            }

                            val ayahNumber =
                                parser.getAttributeValue(
                                    null,
                                    "index"
                                )?.toIntOrNull()
                                    ?: throw IllegalStateException(
                                        "Invalid ayah index."
                                    )

                            val arabicText =
                                parser.getAttributeValue(
                                    null,
                                    "text"
                                ) ?: throw IllegalStateException(
                                    "Arabic text missing at " +
                                            "$currentSurah:$ayahNumber"
                                )

                            if (ayahNumber != expectedAyah) {
                                throw IllegalStateException(
                                    "Unexpected ayah sequence at " +
                                            "$currentSurah:$ayahNumber"
                                )
                            }

                            if (arabicText.isBlank()) {
                                throw IllegalStateException(
                                    "Empty Arabic text at " +
                                            "$currentSurah:$ayahNumber"
                                )
                            }

                            while (
                                currentJuzIndex + 1 < boundaries.size &&
                                isAtOrAfterBoundary(
                                    currentSurah,
                                    ayahNumber,
                                    boundaries[currentJuzIndex + 1]
                                )
                            ) {
                                currentJuzIndex++
                            }

                            val juzNumber =
                                boundaries[currentJuzIndex].juzNumber

                            val id = result.size + 1

                            result.add(
                                AyahEntity(
                                    id = id,
                                    surahNumber = currentSurah,
                                    ayahNumber = ayahNumber,
                                    juzNumber = juzNumber,
                                    arabicText = arabicText,
                                    banglaPronunciation = "",
                                    banglaTranslation = "",
                                    banglaSummary = ""
                                )
                            )

                            expectedAyah++
                        }
                    }
                }

                if (
                    eventType == XmlPullParser.END_TAG &&
                    parser.name == "sura"
                ) {
                    currentSurah = 0
                }

                eventType = parser.next()
            }
        }

        if (totalSurahs != EXPECTED_SURAH_COUNT) {
            throw IllegalStateException(
                "Expected 114 surahs, found $totalSurahs."
            )
        }

        if (result.size != EXPECTED_AYAH_COUNT) {
            throw IllegalStateException(
                "Expected 6236 ayahs, found ${result.size}."
            )
        }

        if (
            result.first().surahNumber != 1 ||
            result.first().ayahNumber != 1
        ) {
            throw IllegalStateException(
                "First ayah verification failed."
            )
        }

        if (
            result.last().surahNumber != 114 ||
            result.last().ayahNumber != 6
        ) {
            throw IllegalStateException(
                "Last ayah verification failed."
            )
        }

        boundaries.forEach { boundary ->

            val matchingAyah = result.find {
                it.surahNumber == boundary.surahNumber &&
                        it.ayahNumber == boundary.ayahNumber
            }

            if (matchingAyah == null) {
                throw IllegalStateException(
                    "Juz ${boundary.juzNumber} boundary ayah missing."
                )
            }

            if (matchingAyah.juzNumber != boundary.juzNumber) {
                throw IllegalStateException(
                    "Juz ${boundary.juzNumber} assignment failed."
                )
            }
        }

        return result
    }

    private fun isAtOrAfterBoundary(
        surahNumber: Int,
        ayahNumber: Int,
        boundary: JuzBoundary
    ): Boolean {

        return surahNumber > boundary.surahNumber ||
                (
                        surahNumber == boundary.surahNumber &&
                                ayahNumber >= boundary.ayahNumber
                        )
    }

    private fun validateJuzBoundaries() {

        val boundaries = JuzBoundaryData.boundaries

        if (boundaries.size != EXPECTED_JUZ_COUNT) {
            throw IllegalStateException(
                "Expected exactly 30 Juz boundaries."
            )
        }

        if (
            boundaries.first().surahNumber != 1 ||
            boundaries.first().ayahNumber != 1
        ) {
            throw IllegalStateException(
                "Juz 1 must begin at 1:1."
            )
        }

        boundaries.forEachIndexed { index, boundary ->

            if (boundary.juzNumber != index + 1) {
                throw IllegalStateException(
                    "Invalid Juz sequence."
                )
            }

            if (index > 0) {

                val previous = boundaries[index - 1]

                val isIncreasing =
                    boundary.surahNumber > previous.surahNumber ||
                            (
                                    boundary.surahNumber == previous.surahNumber &&
                                            boundary.ayahNumber > previous.ayahNumber
                                    )

                if (!isIncreasing) {
                    throw IllegalStateException(
                        "Juz boundaries are not in ascending order."
                    )
                }
            }
        }
    }

    fun getAyahsByJuz(
        juzNumber: Int
    ): Flow<List<AyahEntity>> {
        return ayahDao.getAyahsByJuz(juzNumber)
    }

    fun getAyahsBySurah(
        surahNumber: Int
    ): Flow<List<AyahEntity>> {
        return ayahDao.getAyahsBySurah(surahNumber)
    }

    fun searchAyahs(
        query: String
    ): Flow<List<AyahEntity>> {
        return ayahDao.searchAyahs(query.trim())
    }

    fun searchAyahsAdvanced(
        query: String,
        category: String,
        juzNumber: Int,
        surahNumber: Int
    ): Flow<List<AyahEntity>> {
        return ayahDao.searchAyahsAdvanced(
            query = query.trim(),
            category = category,
            juzNumber = juzNumber,
            surahNumber = surahNumber
        )
    }

    fun getAllAyahs(): Flow<List<AyahEntity>> {
        return ayahDao.getAllAyahs()
    }

    suspend fun getAyahById(
        ayahId: Int
    ): AyahEntity? {
        return ayahDao.getAyahById(ayahId)
    }
}