package com.alkitab.core.mushaf

import com.alkitab.core.mushaf.atlas.MushafAtlas
import com.alkitab.core.quran.BundledQuranCorpus
import com.alkitab.core.quran.QuranCorpusQueries
import com.alkitab.core.quran.QuranScripts
import com.alkitab.core.quran.VerseReference
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BundledMushafTest {
    private val databasePath = File(checkNotNull(javaClass.getResource("/${QuranCorpusQueries.ASSET_PATH}")).toURI()).path
    private val mushaf = BundledMushaf(databasePath)

    @Test
    fun mapsTheWholeOfflineMushafAndPreservesSplitVerses() {
        assertEquals(604, mushaf.pageCount())
        assertEquals(1, mushaf.pageForVerse(VerseReference(1, 1)))
        assertEquals(2, mushaf.pageForVerse(VerseReference(2, 5)))
        assertEquals(604, mushaf.pageForVerse(VerseReference(114, 6)))
        assertEquals(0, mushaf.pageForVerse(VerseReference(114, 7)))
        assertNull(mushaf.readPage(605))

        val opening = assertNotNull(mushaf.readPage(1))
        assertEquals(VerseReference(1, 1), opening.firstVerse)
        assertEquals("الفاتحة", opening.lines.first().chapterName)
        assertEquals((1..8).toList(), opening.lines.map { it.number })
        val wordsByVerse = opening.lines.flatMap { it.words }.groupBy { it.reference }
        for ((verse, words) in wordsByVerse) {
            val corpus = BundledQuranCorpus(databasePath)
            assertEquals(corpus.verse(verse.chapterNo, verse.verseNo, QuranScripts.UTHMANI)?.words, words.map { it.text })
        }
        assertEquals(setOf(5, 6), opening.lines[4].words.map { it.reference.verseNo }.toSet())
        assertEquals(15, assertNotNull(mushaf.readPage(300)).lines.size)
        assertEquals(VerseReference(112, 1), assertNotNull(mushaf.readPage(604)).firstVerse)
    }

    @Test
    fun derivesOrderedVerseHitRegionsFromTheBundledAtlas() {
        val atlas = MushafAtlas(atlasFile("meta.json"), atlasFile("atlas.json"), atlasFile("layout.json"))

        for (pageNumber in listOf(1, 2, 300, 604)) {
            val page = assertNotNull(mushaf.readPage(pageNumber))
            for (line in page.lines.filter { it.kind == MushafLineKind.Ayah }) {
                for (width in listOf(304.0, 584.0)) {
                    val layout = atlas.layoutLine(line, width, width * .067)
                    assertTrue(layout.glyphs.any { it.width > 0 && it.height > 0 })
                    assertEquals(line.words.map { it.reference }.distinct(), layout.verseRegions.map { it.verse })
                    assertTrue(layout.verseRegions.all { it.x >= 0 && it.width > 0 && it.x + it.width <= width + .0001 })
                    assertTrue(layout.verseRegions.zipWithNext().all { (right, left) ->
                        right.x + .0001 >= left.x + left.width
                    })
                }
            }
        }
    }

    @Test
    fun exposesUnicodeScriptsOfflineAndKeepsDownloadsInTheirExistingFamilies() {
        val corpus = BundledQuranCorpus(databasePath)
        assertEquals(listOf(QuranScripts.UTHMANI, QuranScripts.DK_INDOPAK), QuranScripts.bundledTextScripts)
        assertEquals("بِسْمِ", corpus.verse(1, 1, QuranScripts.DK_INDOPAK)?.words?.first())
        assertEquals(QuranScripts.UTHMANI, QuranScripts.bundledTextScript(QuranScripts.KFQPC_V2))
        assertEquals("dk_indopak_v2", QuranScripts.atlasDownloadKey(QuranScripts.DK_INDOPAK))
        assertEquals(3, QuranScripts.mushafId(QuranScripts.DK_INDOPAK, "indopak_15"))
        assertEquals(4, QuranScripts.mushafId(QuranScripts.DK_INDOPAK, null))
        assertEquals(1, QuranScripts.mushafId(QuranScripts.KFQPC_V4, null))
    }

    private fun atlasFile(name: String): String =
        checkNotNull(javaClass.getResourceAsStream("/${QuranScripts.BUNDLED_ATLAS_PATH}/$name"))
            .bufferedReader().use { it.readText() }
}
