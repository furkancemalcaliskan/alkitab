package com.alkitab.android.utils.reader

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer

class OpenTypeGlyphCoverageTest {
    @Test
    fun arabicFontCoversQuranCharactersButUiFontDoesNot() {
        val quranCharacters = setOf(0x0628, 0x0651, 0x0670, 0x0671, 0x06E1, 0x06ED, 0x0667)

        assertTrue(OpenTypeGlyphCoverage.covers(readBundledFont("uthmanic_hafs"), quranCharacters))
        assertTrue(OpenTypeGlyphCoverage.covers(readBundledFont("scheherazadenew_regular"), quranCharacters))
        assertFalse(OpenTypeGlyphCoverage.covers(readBundledFont("google_sans_ui_regular"), quranCharacters))
    }

    @Test
    fun format12RequiresAValidGlyphIndexAndCompleteTables() {
        val font = ByteBuffer.allocate(90).apply {
            putInt(0x4F54544F) // OTTO
            putShort(2)
            position(12)
            putInt(0x636D6170).putInt(0).putInt(44).putInt(40) // cmap
            putInt(0x6D617870).putInt(0).putInt(84).putInt(6) // maxp

            putShort(0).putShort(1) // cmap header
            putShort(3).putShort(10).putInt(12) // Unicode full repertoire
            putShort(12).putShort(0).putInt(28).putInt(0).putInt(1) // format 12
            putInt(0x1EE00).putInt(0x1EE01).putInt(1)
            putInt(0x00005000).putShort(2) // two glyphs, including the missing glyph
        }.array()

        assertTrue(OpenTypeGlyphCoverage.covers(font, setOf(0x1EE00)))
        assertFalse(OpenTypeGlyphCoverage.covers(font, setOf(0x1EE01)))
        assertFalse(OpenTypeGlyphCoverage.covers(font.copyOf(89), setOf(0x1EE00)))
        assertFalse(OpenTypeGlyphCoverage.covers("not a font".toByteArray(), setOf(0x0628)))
    }

    private fun readBundledFont(name: String): ByteArray {
        val file = "src/main/res/font/$name.ttf"
        return listOf(File(file), File("app", file)).first { it.isFile }.readBytes()
    }
}
