package com.furkancemalcaliskan.alkitab.db

import com.furkancemalcaliskan.alkitab.db.entities.quran.AyahEntity
import com.furkancemalcaliskan.alkitab.db.entities.quran.AyahWordEntity
import com.furkancemalcaliskan.alkitab.db.relations.SurahWithLocalizations

data class ChapterVerseBatch(
    val surah: SurahWithLocalizations,
    val ayahByVerseNo: Map<Int, AyahEntity>,
    val wordsByVerseNo: Map<Int, List<AyahWordEntity>>,
    val pageByVerseNo: Map<Int, Int>,
)
