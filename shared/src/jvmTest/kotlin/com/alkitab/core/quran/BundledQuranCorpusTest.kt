package com.alkitab.core.quran

import androidx.sqlite.SQLiteException
import com.alkitab.core.reader.ReaderSection
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class BundledQuranCorpusTest {
    private val database = File(checkNotNull(javaClass.getResource("/${QuranCorpusQueries.ASSET_PATH}")).toURI())

    @Test
    fun readsTheSameChapterMetadataOnRepeatedOpen() {
        val firstOpen = BundledQuranCorpus(database.path).chapters()
        assertEquals(114, firstOpen.size)
        assertEquals(6236, firstOpen.sumOf { it.verseCount })
        assertEquals(QuranCorpusChapter(1, 7, 5, 1, "meccan"), firstOpen.first())
        assertEquals(114, firstOpen.last().chapterNo)
        assertEquals(6, firstOpen.last().verseCount)
        assertEquals(firstOpen, BundledQuranCorpus(database.path).chapters())
    }

    @Test
    fun preservesWordOrderReferencesAndTheSelectedScript() {
        val corpus = BundledQuranCorpus(database.path)
        val opening = assertNotNull(corpus.verse(1, 1, "uthmani"))
        assertEquals(VerseReference(1, 1), opening.reference)
        assertEquals(listOf("بِسۡمِ", "ٱللَّهِ", "ٱلرَّحۡمَٰنِ", "ٱلرَّحِيمِ", "١"), opening.words)
        assertEquals("ٱللَّهُ", assertNotNull(corpus.verse(2, 255, "uthmani")).words.first())
        assertEquals(VerseReference(114, 6), assertNotNull(corpus.verse(114, 6, "uthmani")).reference)
        val parentScript = assertNotNull(corpus.verse(2, 255, "kfqpc_v2"))
        assertEquals(parentScript, corpus.verse(2, 255, "kfqpc_v4_tajweed"))
        assertNull(corpus.verse(1, 8, "uthmani"))
        assertNull(corpus.verse(1, 1, "missing"))
    }

    @Test
    fun missingOrInvalidFilesDoNotCreateAReplacementDatabase() {
        val directory = createTempDirectory("alkitab-corpus-test").toFile()
        try {
            val file = directory.resolve("alkitab.db")
            assertFailsWith<SQLiteException> { BundledQuranCorpus(file.path).chapters() }
            assertFalse(file.exists())

            file.writeText("incomplete asset")
            assertFailsWith<SQLiteException> { BundledQuranCorpus(file.path).chapters() }
            assertEquals("incomplete asset", file.readText())

            database.copyTo(file, overwrite = true)
            assertEquals(114, BundledQuranCorpus(file.path).chapters().size)
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun readsChapterAndDivisionBoundariesWithoutMissingOrDuplicatingVerses() {
        val corpus = BundledQuranCorpus(database.path)
        val chapter = corpus.readSection(ReaderSection.Chapter(2), "uthmani")
        assertEquals(286, chapter.verses.size)
        assertEquals(corpus.verse(2, 255, "uthmani"), chapter.verses[254])
        assertEquals((1..286).toList(), chapter.verses.map { it.reference.verseNo })

        val juz = corpus.readSection(ReaderSection.Juz(1), "uthmani")
        assertEquals(148, juz.verses.size)
        assertEquals(VerseReference(1, 1), juz.verses.first().reference)
        assertEquals(VerseReference(2, 141), juz.verses.last().reference)
        assertEquals(VerseReference(2, 10), juz.resolvePosition(VerseReference(2, 10))?.verse)
        assertEquals(VerseReference(1, 1), juz.resolvePosition(VerseReference(2, 142))?.verse)

        val hizb = corpus.readSection(ReaderSection.Hizb(60), "uthmani")
        assertEquals(VerseReference(87, 1), hizb.verses.first().reference)
        assertEquals(VerseReference(114, 6), hizb.verses.last().reference)
        assertEquals(hizb.verses.size, hizb.verses.distinctBy { it.reference }.size)
    }

    @Test
    fun readsBundledChapterTitlesUsingTheAppLanguageAndEnglishFallback() {
        val corpus = BundledQuranCorpus(database.path)
        assertEquals(QuranChapterTitle(1, 7, "Fâtiha", "الفاتحة"), corpus.chapterTitles("tr-TR").first())
        assertEquals("Al-Fatihah", corpus.chapterTitles("pt").first().name)
        assertEquals(114, corpus.chapterTitles("ar").size)
    }
}
