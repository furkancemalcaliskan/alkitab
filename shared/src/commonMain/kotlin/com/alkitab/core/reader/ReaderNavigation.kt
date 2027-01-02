package com.alkitab.core.reader

import com.alkitab.core.quran.QuranMeta
import com.alkitab.core.quran.ReadType
import com.alkitab.core.quran.VerseReference

object ReaderNavigation {
    fun section(type: ReadType, number: Int): ReaderSection? {
        if (number !in type.numberRange) return null
        return when (type) {
            ReadType.Chapter -> ReaderSection.Chapter(number)
            ReadType.Juz -> ReaderSection.Juz(number)
            ReadType.Hizb -> ReaderSection.Hizb(number)
        }
    }

    fun restorePosition(encoded: String): ReaderPosition? {
        val fields = encoded.split(':')
        if (fields.size != 4) return null
        val type = ReadType.entries.firstOrNull { it.value == fields[0] } ?: return null
        val section = section(type, fields[1].toIntOrNull() ?: return null) ?: return null
        val chapterNo = fields[2].toIntOrNull() ?: return null
        val verseNo = fields[3].toIntOrNull() ?: return null
        val verse = if (QuranMeta.isChapterValid(chapterNo) && verseNo > 0) {
            VerseReference(chapterNo, verseNo)
        } else {
            null
        }
        return ReaderPosition(section, verse)
    }
}
