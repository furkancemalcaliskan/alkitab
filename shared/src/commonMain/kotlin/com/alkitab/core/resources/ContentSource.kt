package com.alkitab.core.resources

import com.alkitab.core.quran.QuranMeta

object ContentSource {
    const val REPOSITORY = "furkancemalcaliskan/alkitab-content"
    const val RAW_BASE = "https://raw.githubusercontent.com/$REPOSITORY/main/"
    const val RELEASE_BASE = "https://github.com/$REPOSITORY/releases/download/"
    const val TRANSLATIONS_CATALOG = "inventory/translations/available_translations_info.json"
    const val TAFSIR_CATALOG = "tafsirs/available_tafsirs.json"
    const val WBW_CATALOG = "inventory/wbw/available_wbw_info_v2.json"
    const val TAFSIR_BATCH_SIZE = 10

    private val safeSegment = Regex("[A-Za-z0-9_@~.()+-]+")

    fun catalogUrl(kind: ResourceKind): String = RAW_BASE + kind.catalogPath

    fun safeId(id: String): Boolean = id.isNotEmpty() && id.length <= 180 &&
        id != "." && id != ".." && safeSegment.matches(id)

    fun packageUrl(location: String): String? {
        val base = if (location.startsWith(RELEASE_BASE)) RELEASE_BASE else RAW_BASE
        val path = location.removePrefix(base)
        if (!path.split('/').all(::safeId)) return null
        return base + path
    }

    fun tafsirBatches(): List<TafsirBatchRange> =
        (QuranMeta.chapterRange.first..QuranMeta.chapterRange.last step TAFSIR_BATCH_SIZE)
            .map(::tafsirBatch)

    fun tafsirBatch(chapter: Int): TafsirBatchRange {
        require(chapter in QuranMeta.chapterRange)
        val first = (chapter - 1) / TAFSIR_BATCH_SIZE * TAFSIR_BATCH_SIZE + 1
        return TafsirBatchRange(first, (first + TAFSIR_BATCH_SIZE - 1).coerceAtMost(QuranMeta.chapterRange.last))
    }
}

data class TafsirBatchRange(val first: Int, val last: Int) {
    val id: String get() = "$first-$last"
}
