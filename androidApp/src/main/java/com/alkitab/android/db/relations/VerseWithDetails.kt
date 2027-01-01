package com.alkitab.android.db.relations

import com.alkitab.android.components.quran.subcomponents.Translation
import com.alkitab.android.db.entities.quran.AyahEntity
import com.alkitab.android.db.entities.quran.AyahWordEntity
import com.alkitab.android.db.interfaces.SurahMethods

data class VerseWithDetails(
    val words: List<AyahWordEntity>,
    val pageNo: Int,
    val verse: AyahEntity,
    val chapter: SurahWithLocalizations
) : SurahMethods by chapter {
    val id get() = verse.ayahId
    val chapterNo get() = verse.surahNo
    val verseNo get() = verse.ayahNo

    var translations: List<Translation> = ArrayList()
    var includeChapterNameInSerial = false

    fun getTranslationCount() = translations.size

    override fun toString(): String {
        return "VERSE ($id) -  $chapterNo:$verseNo"
    }
}
