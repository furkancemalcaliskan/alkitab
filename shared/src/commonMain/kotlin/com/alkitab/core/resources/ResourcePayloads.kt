package com.alkitab.core.resources

import com.alkitab.core.quran.QuranMeta
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.contentOrNull

@Serializable
data class TafsirBlock(
    val key: String,
    @SerialName("verse_key") val verseKey: String,
    val verses: List<String>,
    val text: String,
)

@Serializable
data class TafsirBatch(
    val version: String,
    val timestamp: String,
    val surahs: List<Int>,
    val tafsirs: List<TafsirBlock>,
)

@Serializable
data class WordByWordPayload(
    val version: Int,
    val verses: Map<Int, Map<Int, List<String?>>>,
)

object ResourcePayloads {
    private const val AYAH_COUNT = 6236

    fun validateTranslation(document: String) {
        readTranslation(document, collect = false)
    }

    fun translationBook(document: String): ReadingTranslationBook =
        ReadingTranslationBook(readTranslation(document, collect = true))

    private fun readTranslation(document: String, collect: Boolean): List<ReadingTranslation> {
        val root = resourceJson.decodeFromString<JsonObject>(document)
        val chapters = root["suras"] as? JsonArray ?: throw IllegalArgumentException("Missing translation chapters")
        require(chapters.size == QuranMeta.chapterRange.count()) { "Incomplete translation chapters" }

        val chapterNumbers = mutableSetOf<Int>()
        var verseCount = 0
        val entries = if (collect) ArrayList<ReadingTranslation>(AYAH_COUNT) else null
        for (element in chapters) {
            val chapter = element as? JsonObject ?: throw IllegalArgumentException("Invalid translation chapter")
            val chapterNo = (chapter["index"] as? JsonPrimitive)?.intOrNull
            require(chapterNo != null && chapterNo in QuranMeta.chapterRange && chapterNumbers.add(chapterNo))
            val verses = chapter["ayas"] as? JsonArray ?: throw IllegalArgumentException("Missing translation verses")
            val verseNumbers = mutableSetOf<Int>()
            for (item in verses) {
                val verse = item as? JsonObject ?: throw IllegalArgumentException("Invalid translation verse")
                val number = (verse["index"] as? JsonPrimitive)?.intOrNull
                require(number != null && number in 1..verses.size && verseNumbers.add(number))
                val translated = verse["translation"] as? JsonPrimitive
                require(translated?.isString == true)
                if (entries != null) {
                    val notes = (verse["footnotes"] as? JsonArray).orEmpty().mapNotNull { note ->
                        val fields = note as? JsonObject ?: return@mapNotNull null
                        val index = (fields["index"] as? JsonPrimitive)?.intOrNull
                        if (index == null || index <= 0) return@mapNotNull null
                        val text = (fields["text"] as? JsonPrimitive)?.contentOrNull.orEmpty()
                        ReadingFootnote(index, text)
                    }
                    entries += ReadingTranslation(QuranMeta.getAyahId(chapterNo, number), translated.content, notes)
                }
            }
            require(verses.isNotEmpty())
            verseCount += verses.size
        }
        require(verseCount == AYAH_COUNT) { "Incomplete translation verses" }
        return entries.orEmpty()
    }

    fun wordByWord(document: String, minimumVersion: Int): WordByWordPayload =
        validateWordByWord(resourceJson.decodeFromString(document), minimumVersion)

    fun validateWordByWord(payload: WordByWordPayload, minimumVersion: Int): WordByWordPayload {
        require(payload.version >= minimumVersion && payload.verses.size == AYAH_COUNT) {
            "Incomplete or outdated word-by-word payload"
        }
        require(payload.verses.all { (id, words) ->
            val (chapter, verse) = QuranMeta.getVerseNoFromAyahId(id)
            QuranMeta.isChapterValid(chapter) && verse > 0 && words.isNotEmpty() && words.keys.all { it >= 0 }
        })
        return payload
    }

    fun tafsirBatch(document: String, id: String, range: TafsirBatchRange): TafsirBatch =
        validateTafsirBatch(resourceJson.decodeFromString(document), id, range)

    fun validateTafsirBatch(batch: TafsirBatch, id: String, range: TafsirBatchRange): TafsirBatch {
        require(batch.surahs == listOf(range.first, range.last) && batch.tafsirs.isNotEmpty()) {
            "Incomplete tafsir batch ${range.id}"
        }
        val chapters = range.first..range.last
        val covered = mutableSetOf<Int>()
        for (block in batch.tafsirs) {
            val chapter = block.verseKey.substringBefore(':').toIntOrNull()
            require(block.key == id && chapter != null && chapter in chapters)
            require(isVerseInChapter(block.verseKey, chapter) && block.verses.isNotEmpty())
            require(block.verses.all { isVerseInChapter(it, chapter) })
            covered += chapter
        }
        require(covered.size == chapters.count()) { "Incomplete tafsir chapters" }
        return batch
    }

    private fun isVerseInChapter(reference: String, chapter: Int): Boolean {
        val separator = reference.indexOf(':')
        if (separator <= 0) return false
        return reference.take(separator).toIntOrNull() == chapter &&
            (reference.drop(separator + 1).toIntOrNull() ?: 0) > 0
    }
}

/** An attempt may publish only after every expected part is validated in catalog order. */
class ResourceInstallPlan(private val resource: ContentResource) {
    val parts: List<ResourcePart> = resource.parts()
    var validatedParts: Int = 0
        private set
    private var cancelled = false
    private var tafsirVersion: String? = null

    val canPublish: Boolean get() = !cancelled && parts.isNotEmpty() && validatedParts == parts.size

    fun cancel() {
        cancelled = true
    }

    @Throws(IllegalArgumentException::class)
    fun validateNext(part: ResourcePart, document: String) {
        require(!cancelled && parts.getOrNull(validatedParts) == part)
        when (resource.kind) {
            ResourceKind.Translation -> ResourcePayloads.validateTranslation(document)
            ResourceKind.Tafsir -> {
                val batch = ResourcePayloads.tafsirBatch(document, resource.id, requireNotNull(part.range))
                require(tafsirVersion == null || tafsirVersion == batch.version) { "Tafsir changed during download" }
                tafsirVersion = batch.version
            }
            ResourceKind.WordByWord -> ResourcePayloads.wordByWord(document, resource.revision.toIntOrNull() ?: 1)
        }
        validatedParts++
    }
}
