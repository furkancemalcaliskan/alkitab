package com.furkancemalcaliskan.alkitab.db.relations

import com.furkancemalcaliskan.alkitab.components.quran.subcomponents.Translation
import com.furkancemalcaliskan.alkitab.db.entities.quran.AyahEntity
import com.furkancemalcaliskan.alkitab.db.entities.quran.AyahWordEntity
import com.furkancemalcaliskan.alkitab.db.interfaces.SurahMethods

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
