package com.alkitab.core.quran

enum class ReadType(val value: String) {
    Chapter("chapter"),
    Juz("juz"),
    Hizb("hizb");

    val numberRange: IntRange
        get() = when (this) {
            Chapter -> QuranMeta.chapterRange
            Juz -> QuranMeta.juzRange
            Hizb -> QuranMeta.hizbRange
        }

    val lastNumber: Int get() = numberRange.last

    fun adjacentNumber(number: Int, direction: Int): Int? {
        require(direction == -1 || direction == 1)
        return (number + direction).takeIf { it in numberRange }
    }

    companion object {
        fun fromValue(value: String?): ReadType =
            entries.find { it.value == value } ?: Chapter

        fun fromLegacyInt(type: Int): ReadType = when (type) {
            0x5 -> Juz
            else -> Chapter
        }
    }
}
