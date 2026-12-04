package com.furkancemalcaliskan.alkitab.compose.utils.preferences

import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import com.furkancemalcaliskan.alkitab.compose.utils.preferences.DataStoreManager
import com.furkancemalcaliskan.alkitab.compose.utils.preferences.PrefKey
import com.furkancemalcaliskan.alkitab.components.reader.ChapterVersePair

object VersePreferences {
    val KEY_VOTD_DATE = PrefKey(longPreferencesKey("votd_timestamp"), -1)
    val KEY_VOTD_CHAPTER_NO = PrefKey(intPreferencesKey("votd_chapter_no"), -1)
    val KEY_VOTD_VERSE_NO = PrefKey(intPreferencesKey("votd_verse_no"), -1)
    fun getVotd(): ChapterVersePair? {
        val chapterNo = DataStoreManager.read(KEY_VOTD_CHAPTER_NO)
        val verseNo = DataStoreManager.read(KEY_VOTD_VERSE_NO)

        return if (chapterNo != -1 && verseNo != -1) ChapterVersePair(chapterNo, verseNo) else null
    }

    fun getVotdTimestamp(): Long {
        return DataStoreManager.read(KEY_VOTD_DATE)
    }

    suspend fun saveVotd(
        chapterNo: Int,
        verseNo: Int,
        timestamp: Long
    ) {
        DataStoreManager.edit {
            this[KEY_VOTD_CHAPTER_NO.key] = chapterNo
            this[KEY_VOTD_VERSE_NO.key] = verseNo
            this[KEY_VOTD_DATE.key] = timestamp
        }
    }

    suspend fun removeVotd() {
        DataStoreManager.removeAll(
            KEY_VOTD_CHAPTER_NO.key,
            KEY_VOTD_VERSE_NO.key,
            KEY_VOTD_DATE.key,
        )
    }

}
