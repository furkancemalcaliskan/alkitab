package com.alkitab.core.resources

import com.alkitab.core.preferences.AppLanguages
import com.alkitab.core.quran.VerseReference
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ReadingResourcesTest {
    @Test
    fun aSystemLanguageUsesMatchingInstalledSourcesAndMissingLanguagesHaveNoMatch() {
        val translation = resource(ResourceKind.Translation, "in_quran-complex", "in")
        val other = resource(ResourceKind.Translation, "en_example", "en")
        val effective = AppLanguages.effectiveTag("default", listOf("id-ID", "en"))
        assertEquals(translation, ReadingResourceSelection.forLanguage(listOf(other, translation), ResourceKind.Translation, effective))
        assertNull(ReadingResourceSelection.forLanguage(listOf(other), ResourceKind.Translation, effective))
        assertEquals("id", ReadingResourceSelection.legacyLanguageTag(ResourceKind.WordByWord, "wbw_id"))
    }

    @Test
    fun aPartialAutomaticDownloadDoesNotProduceASelection() {
        assertNull(ReadingResourceSelection.readyPair("tr_rowwad", null))
        assertNull(ReadingResourceSelection.readyPair(null, "tr_tafsir-al-sadi"))
        assertEquals(
            InstalledReadingPair("tr_rowwad", "tr_tafsir-al-sadi"),
            ReadingResourceSelection.readyPair("tr_rowwad", "tr_tafsir-al-sadi"),
        )
    }

    @Test
    fun readsTranslationAndFootnotesWithoutChangingRawText() {
        val book = ReadingResources.translation(translationFixture())
        val verse = assertNotNull(book.verse(VerseReference(1, 1)))
        assertEquals("A &amp; B<fn index=\"1\"/>", verse.rawText)
        assertEquals("A & B [1]", verse.text)
        assertEquals("Note — text", verse.footnotes.single().text)
        assertEquals(1, verse.footnotes.single().number)
        assertNull(book.verse(VerseReference(1, 999)))
    }

    @Test
    fun preservesTheReferencesOfGroupedTafsirAndLooksUpWordIndices() {
        val other = (2..10).joinToString(",") { chapter ->
            """{"key":"tafsir","verse_key":"$chapter:1","verses":["$chapter:1"],"text":"Other"}"""
        }
        val source = """
            {"version":"1","timestamp":"","surahs":[1,10],"tafsirs":[
              {"key":"tafsir","verse_key":"1:1","verses":["1:1","1:2","1:3"],"text":"<p>First</p><p>Second</p>"},
              $other
            ]}
        """.trimIndent()
        val group = assertNotNull(ReadingResources.tafsir(source, "tafsir", VerseReference(1, 2)))
        assertEquals((1..3).map { VerseReference(1, it) }, group.references)
        assertEquals("First\nSecond", group.text)
        assertNull(ReadingResources.tafsir(source, "tafsir", VerseReference(1, 4)))

        val wbw = WordByWordPayload(1, mapOf(1001 to mapOf(2 to listOf("meaning","form"), 0 to listOf(null,null))))
        val words = ReadingResources.meanings(wbw, VerseReference(1, 1))
        assertEquals(listOf(ReadingWordMeaning(2, "meaning", "form")), words)
        assertEquals(emptyList(), ReadingResources.meanings(wbw, VerseReference(1, 2)))
    }

    private fun resource(kind: ResourceKind, id: String, language: String) =
        ContentResource(kind, id, language, language, id, "", "1", "")

    private fun translationFixture(): String {
        val chapters = (1..114).joinToString(",") { chapter ->
            val verses = (1..if (chapter <= 80) 55 else 54).joinToString(",") { number ->
                if (chapter == 1 && number == 1) {
                    """{"index":1,"translation":"A &amp; B<fn index=\"1\"/>","footnotes":[{"index":1,"text":"Note &mdash; text"}]}"""
                } else """{"index":$number,"translation":"Test verse"}"""
            }
            """{"index":$chapter,"ayas":[$verses]}"""
        }
        return """{"suras":[$chapters]}"""
    }
}
