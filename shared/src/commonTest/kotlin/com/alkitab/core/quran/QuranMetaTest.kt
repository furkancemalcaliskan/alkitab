package com.alkitab.core.quran

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class QuranMetaTest {
    @Test
    fun ayahIdsMatchTheBundledCorpus() {
        val fixtures = listOf(Triple(1, 1, 1001), Triple(2, 142, 2142), Triple(114, 6, 114006))

        for ((chapter, verse, ayahId) in fixtures) {
            assertEquals(ayahId, QuranMeta.getAyahId(chapter, verse))
            assertEquals(chapter to verse, QuranMeta.getVerseNoFromAyahId(ayahId))
        }
    }

    @Test
    fun verseRangesIncludeTheirEndpointsAndRequireTheChapterBounds() {
        assertTrue(QuranMeta.isVerseRangeValid(1, 7, 7))
        assertTrue(QuranMeta.isVerseRangeValid(286, 286, 286))
        assertFalse(QuranMeta.isVerseRangeValid(0, 1, 7))
        assertFalse(QuranMeta.isVerseRangeValid(7, 6, 7))
        assertFalse(QuranMeta.isVerseRangeValid(6, 8, 7))
        assertFalse(QuranMeta.isVerseRangeValid(1, 1, 0))
    }
}
