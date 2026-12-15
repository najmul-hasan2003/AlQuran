package com.example.alquran.data.remote.model

import com.google.gson.annotations.SerializedName

data class QuranEncResponse(
    @SerializedName("result")
    val result: List<QuranEncAyah>
)

data class QuranEncAyah(
    @SerializedName("id")
    val id: String,

    @SerializedName("sura")
    val surahNumber: String,

    @SerializedName("aya")
    val ayahNumber: String,

    @SerializedName("translation")
    val translation: String,

    @SerializedName("footnotes")
    val footnotes: String?
)
