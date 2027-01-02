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

    const val CHAPTER_TITLES = """
        SELECT s.surah_no, s.ayah_count, COALESCE(NULLIF(local.name, ''), NULLIF(en.name, ''), ar.name),
               ar.name
        FROM surahs s
        LEFT JOIN surah_localizations local ON local.surah_no = s.surah_no AND local.lang_code = :language
        LEFT JOIN surah_localizations en ON en.surah_no = s.surah_no AND en.lang_code = 'en'
        LEFT JOIN surah_localizations ar ON ar.surah_no = s.surah_no AND ar.lang_code = 'ar'
        ORDER BY s.surah_no
    """
    const val DIVISION_RANGES = """
        SELECT type, unit_no, surah_no, start_ayah, end_ayah FROM navigation_ranges
        WHERE type = :type AND unit_no = :unitNo
        ORDER BY surah_no
    """
    const val CHAPTER_VERSE_COUNT = "SELECT ayah_count FROM surahs WHERE surah_no = :chapterNo"
    const val WORDS_FOR_RANGE = """
        SELECT a.ayah_no, aw.text
        FROM ayahs a
        JOIN ayah_words aw ON aw.ayah_id = a.ayah_id
        WHERE a.surah_no = :chapterNo AND a.ayah_no BETWEEN :firstVerse AND :lastVerse
          AND aw.script_id = (
              SELECT COALESCE(s.parent, s.script_id)
              FROM scripts s
              WHERE s.code = :scriptCode
              LIMIT 1
          )
        ORDER BY a.ayah_no, aw.word_index
    """
}
