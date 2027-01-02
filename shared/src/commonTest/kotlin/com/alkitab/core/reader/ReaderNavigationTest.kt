package com.alkitab.core.reader

import com.alkitab.core.quran.ReadType
import com.alkitab.core.quran.VerseReference
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ReaderNavigationTest {
    @Test
    fun keepsSectionTypeAndBoundariesWhenMovingForwardOrBackward() {
        assertEquals(ReaderSection.Chapter(2), ReaderSection.Chapter(1).adjacent(1))
        assertEquals(ReaderSection.Juz(1), ReaderSection.Juz(2).adjacent(-1))
        assertEquals(ReaderSection.Hizb(60), ReaderSection.Hizb(59).adjacent(1))
        assertNull(ReaderSection.Chapter(1).adjacent(-1))
        assertNull(ReaderSection.Juz(30).adjacent(1))
        assertNull(ReaderNavigation.section(ReadType.Hizb, 61))
    }

    @Test
    fun restoresSavedPositionAndRejectsMalformedSections() {
        val reading = ReaderPosition(ReaderSection.Juz(2), VerseReference(2, 145))
        assertEquals(reading, ReaderNavigation.restorePosition(reading.encode()))
        assertNull(ReaderNavigation.restorePosition("chapter:115:115:1"))
        assertNull(ReaderNavigation.restorePosition("page:2:1:2"))
        assertNull(ReaderNavigation.restorePosition("hizb:2:1"))
        assertNull(ReaderNavigation.restorePosition("juz:1:2:verse"))
    }

    @Test
    fun preservesAndroidHistoryDefaultsAndKeepsCrossChapterAnchors() {
        val chapter = ReaderSection.Chapter(1)
        val anchor = VerseReference(2, 8)
        assertEquals(VerseReference(1, 1), ReaderPosition(chapter, null).historyReference)
        assertEquals(anchor, ReaderPosition(chapter, anchor).historyReference)
        assertNull(ReaderPosition(ReaderSection.Hizb(1), null).historyReference)
    }
}
