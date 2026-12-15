package com.example.alquran.data.remote.model

import com.google.gson.annotations.SerializedName

data class QuranTafsirResponse(

    @SerializedName("result")
    val result: List<QuranTafsirAyah>
)

data class QuranTafsirAyah(

    @SerializedName("id")
    val id: String,

    @SerializedName("sura")
    val surahNumber: String,

    @SerializedName("aya")
    val ayahNumber: String,

    @SerializedName("translation")
    val tafsir: String,

    @SerializedName("footnotes")
    val footnotes: String?
)
