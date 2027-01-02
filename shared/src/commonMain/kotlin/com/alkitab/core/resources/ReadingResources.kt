package com.alkitab.core.resources

import com.alkitab.core.quran.QuranMeta
import com.alkitab.core.quran.VerseReference

data class ReadingFootnote(val number: Int, val rawText: String) {
    val text: String get() = ReadingMarkup.plainText(rawText)
}

data class ReadingTranslation(
    val ayahId: Int,
    val rawText: String,
    val footnotes: List<ReadingFootnote>,
) {
    val text: String get() = ReadingMarkup.plainText(rawText)
}

class ReadingTranslationBook(val verses: List<ReadingTranslation>) {
    private val byAyahId = verses.associateBy { it.ayahId }

    fun verse(reference: VerseReference): ReadingTranslation? =
        byAyahId[QuranMeta.getAyahId(reference.chapterNo, reference.verseNo)]
}

data class ReadingWordMeaning(val wordIndex: Int, val translation: String?, val transliteration: String?)

fun WordByWordPayload.meaningsAt(reference: VerseReference): List<ReadingWordMeaning> =
    verses[QuranMeta.getAyahId(reference.chapterNo, reference.verseNo)].orEmpty()
        .entries.sortedBy { it.key }.mapNotNull { (index, fields) ->
            val translation = fields.getOrNull(0)?.takeIf { it.isNotBlank() }
            val transliteration = fields.getOrNull(1)?.takeIf { it.isNotBlank() }
            if (translation == null && transliteration == null) null
            else ReadingWordMeaning(index, translation, transliteration)
        }

data class ReadingTafsir(val text: String, val references: List<VerseReference>)

object ReadingResources {
    @Throws(IllegalArgumentException::class)
    fun translation(document: String): ReadingTranslationBook = ResourcePayloads.translationBook(document)

    @Throws(IllegalArgumentException::class)
    fun wordByWord(document: String): WordByWordPayload = ResourcePayloads.wordByWord(document, 1)

    fun meanings(book: WordByWordPayload, reference: VerseReference): List<ReadingWordMeaning> =
        book.meaningsAt(reference)

    @Throws(IllegalArgumentException::class)
    fun tafsir(document: String, id: String, reference: VerseReference): ReadingTafsir? {
        val batch = ResourcePayloads.tafsirBatch(document, id, ContentSource.tafsirBatch(reference.chapterNo))
        val key = "${reference.chapterNo}:${reference.verseNo}"
        val block = batch.tafsirs.firstOrNull { it.verseKey == key }
            ?: batch.tafsirs.firstOrNull { key in it.verses }
            ?: return null
        val references = (block.verses + block.verseKey)
            .map { VerseReference(reference.chapterNo, it.substringAfter(':').toInt()) }
            .distinct().sortedBy { it.verseNo }
        return ReadingTafsir(ReadingMarkup.plainText(block.text), references)
    }
}

internal object ReadingMarkup {
    private val footnoteOpen = Regex("""<fn\s+index\s*=\s*["']?(\d+)["']?[^>]*>""", RegexOption.IGNORE_CASE)
    private val paragraphBreak = Regex("""</(?:p|div|h[1-6]|li|blockquote)\s*>|<br\s*/?>""", RegexOption.IGNORE_CASE)
    private val tags = Regex("""</?[A-Za-z][^>]*>""")
    private val entity = Regex("""&(#x[0-9A-Fa-f]+|#\d+|[A-Za-z]+);""")
    private val excessiveBreaks = Regex("""\n[ \t]*\n(?:[ \t]*\n)+""")

    fun plainText(html: String): String = html
        .replace(footnoteOpen) { " [${it.groupValues[1]}] " }
        .replace(paragraphBreak, "\n")
        .replace(tags, "")
        .replace(entity) { match -> unescape(match.groupValues[1]) ?: match.value }
        .replace(excessiveBreaks, "\n\n")
        .trim()

    private fun unescape(entity: String): String? {
        if (entity.startsWith('#')) {
            val numeric = if (entity.startsWith("#x")) entity.drop(2).toIntOrNull(16) else entity.drop(1).toIntOrNull()
            if (numeric == null || numeric !in 1..0x10FFFF || numeric in 0xD800..0xDFFF) return null
            if (numeric <= 0xFFFF) return numeric.toChar().toString()
            val surrogate = numeric - 0x10000
            return charArrayOf((0xD800 + (surrogate shr 10)).toChar(), (0xDC00 + (surrogate and 0x3FF)).toChar())
                .concatToString()
        }
        return when (entity) {
            "amp" -> "&"
            "lt" -> "<"
            "gt" -> ">"
            "quot" -> "\""
            "apos" -> "'"
            "nbsp" -> "\u00A0"
            "ndash" -> "–"
            "mdash" -> "—"
            "lsquo" -> "‘"
            "rsquo" -> "’"
            "ldquo" -> "“"
            "rdquo" -> "”"
            "hellip" -> "…"
            "lrm" -> "\u200E"
            "rlm" -> "\u200F"
            "zwj" -> "\u200D"
            "zwnj" -> "\u200C"
            else -> null
        }
    }
}
