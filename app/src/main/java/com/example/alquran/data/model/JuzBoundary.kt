package com.example.alquran.data.model



/**
 * Quran Juz boundary metadata.
 *
 * Source: Tanzil Quran Metadata
 * https://tanzil.net/docs/quran_metadata
 *
 * Arabic Quran text is not modified by this file.
 */

data class JuzBoundary(
    val juzNumber: Int,
    val surahNumber: Int,
    val ayahNumber: Int
)

object JuzBoundaryData {

    val boundaries = listOf(

        JuzBoundary(1, 1, 1),
        JuzBoundary(2, 2, 142),
        JuzBoundary(3, 2, 253),
        JuzBoundary(4, 3, 93),
        JuzBoundary(5, 4, 24),

        JuzBoundary(6, 4, 148),
        JuzBoundary(7, 5, 82),
        JuzBoundary(8, 6, 111),
        JuzBoundary(9, 7, 88),
        JuzBoundary(10, 8, 41),

        JuzBoundary(11, 9, 93),
        JuzBoundary(12, 11, 6),
        JuzBoundary(13, 12, 53),
        JuzBoundary(14, 15, 1),
        JuzBoundary(15, 17, 1),

        JuzBoundary(16, 18, 75),
        JuzBoundary(17, 21, 1),
        JuzBoundary(18, 23, 1),
        JuzBoundary(19, 25, 21),
        JuzBoundary(20, 27, 56),

        JuzBoundary(21, 29, 46),
        JuzBoundary(22, 33, 31),
        JuzBoundary(23, 36, 28),
        JuzBoundary(24, 39, 32),
        JuzBoundary(25, 41, 47),

        JuzBoundary(26, 46, 1),
        JuzBoundary(27, 51, 31),
        JuzBoundary(28, 58, 1),
        JuzBoundary(29, 67, 1),
        JuzBoundary(30, 78, 1)
    )
}
