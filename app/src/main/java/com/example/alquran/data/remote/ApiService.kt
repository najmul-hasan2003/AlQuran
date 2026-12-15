package com.example.alquran.data.remote

import com.example.alquran.data.remote.model.QuranEncResponse
import com.example.alquran.data.remote.model.QuranTafsirResponse
import retrofit2.http.GET
import retrofit2.http.Path

interface ApiService {

    // Bengali Quran Translation
    @GET("translation/sura/{translationKey}/{surahNumber}")
    suspend fun getSurahTranslation(
        @Path("translationKey") translationKey: String,
        @Path("surahNumber") surahNumber: Int
    ): QuranEncResponse

    // Bengali Al-Mukhtasar Tafsir
    @GET("translation/sura/{tafsirKey}/{surahNumber}")
    suspend fun getSurahTafsir(
        @Path("tafsirKey") tafsirKey: String,
        @Path("surahNumber") surahNumber: Int
    ): QuranTafsirResponse
}
