package com.alkitab.core.quran

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class QuranNavigationTest {
    @Test
    fun adjacentDivisionsStopAtTheFirstAndLastUnit() {
        for ((type, last) in listOf(ReadType.Chapter to 114, ReadType.Juz to 30, ReadType.Hizb to 60)) {
            assertNull(type.adjacentNumber(1, -1))
            assertEquals(2, type.adjacentNumber(1, 1))
            assertEquals(last - 1, type.adjacentNumber(last, -1))
            assertNull(type.adjacentNumber(last, 1))
        }
    }

    @Test
    fun persistedReaderTypesKeepTheirValuesAndFallbacks() {
        assertEquals("chapter", ReadType.Chapter.value)
        assertEquals(ReadType.Juz, ReadType.fromValue("juz"))
        assertEquals(ReadType.Hizb, ReadType.fromValue("hizb"))
        assertEquals(ReadType.Chapter, ReadType.fromValue(null))
        assertEquals(ReadType.Juz, ReadType.fromLegacyInt(0x5))
        assertEquals(ReadType.Chapter, ReadType.fromLegacyInt(0))
    }

    @Test
    fun firstJuzRangesAreInclusiveAndOrderedByChapter() {
        val verses = listOf(VerseReference(2, 141), VerseReference(1, 7), VerseReference(2, 1), VerseReference(1, 1))
        assertEquals(listOf(1 to (1..7), 2 to (1..141)), QuranNavigation.chapterRanges(verses))
        assertTrue(QuranNavigation.chapterRanges(emptyList()).isEmpty())
    }

    @Test
    fun hizbIndexKeepsChapterOrderAndRangeEndpoints() {
        val finalChapter = DivisionVerseRange(60, 114, 1, 6)
        val opening = DivisionVerseRange(1, 1, 1, 7)
        val firstPartOfBaqara = DivisionVerseRange(1, 2, 1, 74)
        val secondPartOfBaqara = DivisionVerseRange(2, 2, 75, 141)

        val index = QuranNavigation.divisionIndex(listOf(finalChapter, firstPartOfBaqara, secondPartOfBaqara, opening))

        assertEquals(listOf(1, 2, 60), index.keys.toList())
        assertEquals(listOf(opening, firstPartOfBaqara), index[1])
        assertEquals(listOf(secondPartOfBaqara), index[2])
        assertEquals(listOf(finalChapter), index[60])
    }

    @Test
    fun pagesUseTheirLayoutCountAndIncludeAllDistinctHizbs() {
        assertTrue(QuranNavigation.isPageValid(604, 604))
        assertFalse(QuranNavigation.isPageValid(605, 604))
        assertTrue(QuranNavigation.isPageValid(847, 847))
        assertFalse(QuranNavigation.isPageValid(0, 847))
        assertFalse(QuranNavigation.isPageValid(1, 0))
        assertEquals(1, QuranNavigation.clampPage(0, 604))
        assertEquals(847, QuranNavigation.clampPage(848, 847))
        assertEquals(
            mapOf(1 to listOf(1), 11 to listOf(1, 2)),
            QuranNavigation.hizbsByPage(listOf(11 to 2, 1 to 1, 11 to 1, 11 to 2)),
        )
    }
}
