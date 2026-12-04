package com.furkancemalcaliskan.alkitab.utils.tafsir

import com.furkancemalcaliskan.alkitab.api.models.tafsir.TafsirModel
import com.furkancemalcaliskan.alkitab.utils.app.AppUtils
import com.furkancemalcaliskan.alkitab.utils.reader.tafsir.TafsirManager
import com.furkancemalcaliskan.alkitab.utils.univ.FileUtils

object TafsirUtils {
    @JvmField
    val DIR_NAME: String =
        FileUtils.createPath(AppUtils.BASE_APP_DOWNLOADED_SAVED_DATA_DIR, "tafsirs")

    const val AVAILABLE_TAFSIRS_FILENAME = "available_tafsirs_v2.json"
    const val KEY_TAFSIR = "key.tafsir"

    fun getDefaultTafsirKey(): String? {
        return TafsirManager.getModels("en")?.firstOrNull()?.key
    }

    fun isUrdu(key: String): Boolean {
        val model = TafsirManager.getModel(key) ?: return false
        return model.langCode == "ur"
    }

    fun isArabic(key: String): Boolean {
        val model = TafsirManager.getModel(key) ?: return false
        return model.langCode == "ar"
    }

    fun tafsirVerseRangeInChapter(tafsir: TafsirModel, chapterNo: Int): IntRange? {
        val nums = tafsir.verses.mapNotNull { key ->
            val parts = key.split(":")
            if (parts.size < 2) return@mapNotNull null
            val surah = parts[0].toIntOrNull() ?: return@mapNotNull null
            val ayah = parts[1].toIntOrNull() ?: return@mapNotNull null
            if (surah == chapterNo) ayah else null
        }
        if (nums.isEmpty()) return null
        val sorted = nums.sorted()
        return sorted.first()..sorted.last()
    }
}
