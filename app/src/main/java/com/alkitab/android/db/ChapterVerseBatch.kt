package com.alkitab.android.db

import com.alkitab.android.db.entities.quran.AyahEntity
import com.alkitab.android.db.entities.quran.AyahWordEntity
import com.alkitab.android.db.relations.SurahWithLocalizations

data class ChapterVerseBatch(
    val surah: SurahWithLocalizations,
    val ayahByVerseNo: Map<Int, AyahEntity>,
    val wordsByVerseNo: Map<Int, List<AyahWordEntity>>,
    val pageByVerseNo: Map<Int, Int>,
)
