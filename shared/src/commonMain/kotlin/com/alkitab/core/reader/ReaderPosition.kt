package com.alkitab.core.reader

import com.alkitab.core.quran.VerseReference

/** Reading section and the verse at the user's current position. */
data class ReaderPosition(val section: ReaderSection, val verse: VerseReference?) {
    val historyReference: VerseReference?
        get() = verse ?: (section as? ReaderSection.Chapter)?.let { VerseReference(it.chapterNo, 1) }

    fun encode(): String =
        listOf(section.type.value, section.number, verse?.chapterNo ?: 0, verse?.verseNo ?: 0).joinToString(":")
}
