package com.alkitab.core.reader

import com.alkitab.core.quran.QuranCorpusVerse
import com.alkitab.core.quran.VerseReference

data class ReaderSectionContent(val section: ReaderSection, val verses: List<QuranCorpusVerse>) {
    fun resolvePosition(preferredVerse: VerseReference?): ReaderPosition? {
        val first = verses.firstOrNull() ?: return null
        val verse = preferredVerse?.takeIf { reference -> verses.any { it.reference == reference } }
        return ReaderPosition(section, verse ?: first.reference)
    }
}
