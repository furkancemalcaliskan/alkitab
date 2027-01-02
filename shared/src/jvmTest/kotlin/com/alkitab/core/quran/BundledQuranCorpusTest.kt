package com.alkitab.core.quran

import androidx.sqlite.SQLiteException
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
}
