package com.example.alquran.data.database.entity




import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "ayahs",
    indices = [
        Index(value = ["juzNumber"]),
        Index(value = ["surahNumber", "ayahNumber"])
    ]
)
data class AyahEntity(

    @PrimaryKey
    val id: Int,

    val surahNumber: Int,

    val ayahNumber: Int,

    val juzNumber: Int,

    val arabicText: String,

    val banglaPronunciation: String,

    val banglaTranslation: String,

    val banglaSummary: String
)
