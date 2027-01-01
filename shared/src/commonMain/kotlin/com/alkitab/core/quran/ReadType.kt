package com.alkitab.core.quran

enum class ReadType(val value: String) {
    Chapter("chapter"),
    Juz("juz"),
    Hizb("hizb");

    fun adjacentNumber(number: Int, direction: Int): Int? {
        require(direction == -1 || direction == 1)
        val range = when (this) {
            Chapter -> QuranMeta.chapterRange
            Juz -> QuranMeta.juzRange
            Hizb -> QuranMeta.hizbRange
        }
        return (number + direction).takeIf { it in range }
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
