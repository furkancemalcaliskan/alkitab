package com.alkitab.core.quran

object QuranCorpusQueries {
    const val ASSET_PATH = "db/alkitab.db"
    const val CHAPTERS = """
        SELECT surah_no, ayah_count, revelation_order, rukus_count, revelation_type
        FROM surahs
        ORDER BY surah_no
    """
    const val WORDS_FOR_VERSE = """
        SELECT aw.ayah_id, aw.script_id, aw.word_index, aw.text
        FROM ayah_words aw
        INNER JOIN ayahs a ON a.surah_no = :chapterNo AND a.ayah_no = :verseNo
        WHERE aw.ayah_id = a.ayah_id
          AND aw.script_id = (
              SELECT COALESCE(s.parent, s.script_id)
              FROM scripts s
              WHERE s.code = :scriptCode
              LIMIT 1
          )
        ORDER BY aw.word_index
    """
}
