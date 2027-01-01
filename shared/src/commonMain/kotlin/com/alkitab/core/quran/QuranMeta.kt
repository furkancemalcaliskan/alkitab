package com.alkitab.core.quran

object QuranMeta {
    private const val AYAH_ID_CHAPTER_MULTIPLIER = 1000

    val chapterRange get() = 1..114
    val juzRange get() = 1..30
    val hizbRange get() = 1..60

    fun isChapterValid(chapterNo: Int?) = chapterNo in chapterRange
    fun isJuzValid(juzNo: Int?) = juzNo in juzRange
    fun isHizbValid(hizbNo: Int?) = hizbNo in hizbRange

    fun getAyahId(chapterNo: Int, verseNo: Int): Int =
        chapterNo * AYAH_ID_CHAPTER_MULTIPLIER + verseNo

    fun getVerseNoFromAyahId(ayahId: Int): Pair<Int, Int> =
        (ayahId / AYAH_ID_CHAPTER_MULTIPLIER) to (ayahId % AYAH_ID_CHAPTER_MULTIPLIER)

    fun isOrderedVerseRange(fromVerse: Int, toVerse: Int): Boolean =
        fromVerse > 0 && fromVerse <= toVerse

    fun isVerseRangeValid(fromVerse: Int, toVerse: Int, ayahCount: Int): Boolean =
        isOrderedVerseRange(fromVerse, toVerse) && toVerse <= ayahCount
}
