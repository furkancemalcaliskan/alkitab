package com.furkancemalcaliskan.alkitab.utils.reader

import androidx.compose.material3.lightColorScheme
import com.furkancemalcaliskan.alkitab.components.quran.subcomponents.Translation
import org.junit.Assert.assertEquals
import org.junit.Test

class SpotlightTranslationTest {
    @Test
    fun translationWithoutLinksDecodesEscapedApostrophes() {
        assertEquals("O Rahmân'dır, Rahîm'dir.", spotlightText("O Rahmân&apos;dır, Rahîm&apos;dir."))
    }

    @Test
    fun malformedMarkupPreservesLiteralAmpersandsAndDecodesEntitiesOnce() {
        assertEquals("A & B's &apos; !", spotlightText("A & B&apos;s &amp;apos; &#x21;"))
    }

    private fun spotlightText(raw: String): String {
        val translation = Translation().apply { text = raw }
        return buildTranslationAnnotatedString(translation, lightColorScheme(), actions = null).text
    }
}
