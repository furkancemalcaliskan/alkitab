package com.alkitab.core.mushaf

import com.alkitab.core.quran.QuranMeta
import com.alkitab.core.quran.VerseReference

enum class MushafLineKind { Title, Bismillah, Ayah }

data class MushafWord(val ayahId: Int, val wordIndex: Int, val text: String) {
    val reference: VerseReference
        get() = QuranMeta.getVerseNoFromAyahId(ayahId).let { (chapter, verse) -> VerseReference(chapter, verse) }
}

data class MushafLine(
    val number: Int,
    val kind: MushafLineKind,
    val centered: Boolean,
    val chapterName: String?,
    val words: List<MushafWord>,
)

data class MushafPage(val number: Int, val lines: List<MushafLine>) {
    val firstVerse: VerseReference? get() = lines.firstNotNullOfOrNull { it.words.firstOrNull()?.reference }
}
