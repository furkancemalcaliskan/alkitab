package com.alkitab.core.mushaf

object MushafQueries {
    const val PAGE_COUNT = "SELECT no_of_pages FROM mushafs WHERE mushaf_id = :mushafId"
    const val PAGE_LINES = """
        SELECT * FROM mushaf_map
        WHERE mushaf_id = :mushafId AND page_number = :pageNumber
        ORDER BY line_number ASC
    """
    const val FIRST_PAGE_FOR_VERSE = """
        SELECT m.page_number FROM mushaf_map AS m
        WHERE m.mushaf_id = :mushafId
          AND :ayahId BETWEEN m.start_ayah_id AND m.end_ayah_id
        ORDER BY m.page_number
        LIMIT 1
    """
    internal const val PAGE_CONTENT = """
        SELECT m.line_number, m.line_type, m.is_centered, s.name, w.ayah_id, w.word_index, w.text
        FROM mushaf_map m
        LEFT JOIN surah_localizations s ON s.surah_no = m.surah_no AND s.lang_code = 'ar'
        LEFT JOIN ayah_words w ON w.ayah_id BETWEEN m.start_ayah_id AND m.end_ayah_id
          AND (w.ayah_id != m.start_ayah_id OR w.word_index >= m.start_word_index)
          AND (w.ayah_id != m.end_ayah_id OR w.word_index <= m.end_word_index)
          AND w.script_id = (SELECT COALESCE(parent, script_id) FROM scripts WHERE code = :scriptCode)
        WHERE m.mushaf_id = :mushafId AND m.page_number = :pageNumber
        ORDER BY m.line_number, w.ayah_id, w.word_index
    """
}
