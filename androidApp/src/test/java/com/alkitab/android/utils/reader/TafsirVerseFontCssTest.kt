package com.alkitab.android.utils.reader

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TafsirVerseFontCssTest {
    @Test
    fun sepiaTajweedKeepsLightPageFontAndOverridesOnlyNeutralInk() {
        val css = quranWebViewArabicFontFaceCss(
            scriptCode = QuranScriptUtils.SCRIPT_KFQPC_V4,
            fontPageNos = setOf(2),
            isDark = false,
            verseColor = Color(0xFF19120A),
        )

        assertTrue(css.contains("quran-arabic/page_2?theme=light"))
        assertTrue(css.contains("font-family: page_2; base-palette: 0; override-colors: 0 #19120A, 13 #19120A;"))
        assertTrue(css.contains(".verse-ref-card .arabic { font-palette: --reader-verse-ink; }"))
    }

    @Test
    fun darkTajweedUsesSeparateFontUrlAndReaderInk() {
        val css = quranWebViewArabicFontFaceCss(
            scriptCode = QuranScriptUtils.SCRIPT_KFQPC_V4,
            fontPageNos = setOf(2),
            isDark = true,
            verseColor = Color(0xFFC1C8CF),
        )

        assertTrue(css.contains("quran-arabic/page_2?theme=dark"))
        assertTrue(css.contains("override-colors: 0 #C1C8CF, 13 #C1C8CF;"))
    }

    @Test
    fun plainKingFahdFontHasNoTajweedPaletteOverride() {
        val css = quranWebViewArabicFontFaceCss(
            scriptCode = QuranScriptUtils.SCRIPT_KFQPC_V2,
            fontPageNos = setOf(2),
            isDark = false,
            verseColor = Color(0xFF19120A),
        )

        assertTrue(css.contains("quran-arabic/page_2?theme=light"))
        assertFalse(css.contains("font-palette"))
    }
}
