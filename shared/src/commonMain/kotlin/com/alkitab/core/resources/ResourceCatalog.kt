package com.alkitab.core.resources

import com.alkitab.core.preferences.AppLanguages
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull

enum class ResourceKind(val key: String, val catalogPath: String) {
    Translation("translation", ContentSource.TRANSLATIONS_CATALOG),
    Tafsir("tafsir", ContentSource.TAFSIR_CATALOG),
    WordByWord("wbw", ContentSource.WBW_CATALOG),
}

data class ResourcePart(val name: String, val url: String, val range: TafsirBatchRange? = null)

data class ContentResource(
    val kind: ResourceKind,
    val id: String,
    val languageTag: String,
    val languageName: String,
    val title: String,
    val author: String,
    val revision: String,
    val location: String,
    val hasTranslation: Boolean = true,
) {
    val key: String get() = "${kind.key}:$id"

    fun parts(): List<ResourcePart> {
        if (!ContentSource.safeId(id)) return emptyList()
        return when (kind) {
            ResourceKind.Tafsir -> ContentSource.tafsirBatches().map { range ->
                val name = "${range.id}.json"
                ResourcePart(name, "${ContentSource.RAW_BASE}tafsirs/$id/$name", range)
            }
            else -> ContentSource.packageUrl(location)?.let { listOf(ResourcePart("content.json", it)) }.orEmpty()
        }
    }
}

data class TranslationCatalogEntry(
    val id: String,
    val languageTag: String,
    val book: String,
    val author: String,
    val displayName: String,
    val languageName: String,
    val location: String,
    val version: Long,
) {
    fun resource() = ContentResource(
        ResourceKind.Translation, id, languageTag, languageName, displayName.ifBlank { book.ifBlank { id } },
        author, version.toString(), location,
    )
}

@Serializable
data class TafsirCatalogEntry(
    val key: String,
    val name: String,
    val author: String,
    @SerialName("lang_code") val langCode: String,
    @SerialName("lang_name") val langName: String,
)

@Serializable
data class TafsirCatalog(val version: String, val tafsirs: Map<String, List<TafsirCatalogEntry>>)

@Serializable
data class WordByWordCatalog(val version: Int?, val wbw: List<WordByWordCatalogEntry>)

@Serializable
data class WordByWordCatalogEntry(
    val id: String,
    @SerialName("lang_code") val langCode: String,
    @SerialName("lang_name") val langName: String,
    @SerialName("has_translation") val hasTranslation: Boolean,
    @SerialName("has_transliteration") val hasTransliteration: Boolean,
    val url: String,
    val version: Int,
)

internal val resourceJson = Json { ignoreUnknownKeys = true; coerceInputValues = true }

object ResourceCatalog {
    val kinds: List<ResourceKind> get() = ResourceKind.entries

    @Throws(IllegalArgumentException::class)
    fun parse(kind: ResourceKind, document: String): List<ContentResource> = when (kind) {
        ResourceKind.Translation -> translations(document).values.flatten().map(TranslationCatalogEntry::resource)
        ResourceKind.Tafsir -> tafsirs(document).let { catalog ->
            catalog.tafsirs.values.flatten().map {
                ContentResource(kind, it.key, it.langCode, it.langName, it.name, it.author, catalog.version, "")
            }
        }
        ResourceKind.WordByWord -> wordByWord(document).wbw.map {
            ContentResource(kind, it.id, it.langCode, it.langName, it.langName, "", it.version.toString(), it.url, it.hasTranslation)
        }
    }.filter { it.parts().isNotEmpty() }

    fun translations(document: String): Map<String, List<TranslationCatalogEntry>> {
        val root = resourceJson.decodeFromString<JsonObject>(document)
        val entries = root["translations"] as? JsonObject ?: return emptyMap()
        return entries.mapValues { (language, books) ->
            require(books is JsonObject)
            books.map { (id, fields) ->
                require(fields is JsonObject)
                TranslationCatalogEntry(
                    id, language, fields.text("book"), fields.text("author"), fields.text("displayName"),
                    fields.text("langName"), fields.text("downloadPath"),
                    (fields["version"] as? JsonPrimitive)?.longOrNull ?: 1L,
                )
            }
        }
    }

    fun tafsirs(document: String): TafsirCatalog = resourceJson.decodeFromString(document)

    fun wordByWord(document: String): WordByWordCatalog = resourceJson.decodeFromString(document)

    fun suggested(
        resources: List<ContentResource>,
        kind: ResourceKind,
        effectiveLanguage: String,
    ): ContentResource? {
        val supported = AppLanguages.supported.map { it.tag }
        val codes = AppLanguages.resourceLanguageCodes(effectiveLanguage, supported)
        return firstForLanguages(resources.filter { it.kind == kind }.groupBy { it.languageTag }, codes) {
            it.hasTranslation && it.parts().isNotEmpty()
        }
    }

    fun <T> firstForLanguages(
        groups: Map<String, List<T>>,
        languageCodes: List<String>,
        eligible: (T) -> Boolean,
    ): T? = languageCodes.firstNotNullOfOrNull { language ->
        groups.entries.firstNotNullOfOrNull { (tag, entries) ->
            if (canonicalTag(tag) == canonicalTag(language)) entries.firstOrNull(eligible) else null
        }
    }

    private fun canonicalTag(tag: String): String =
        AppLanguages.normalizeTag(tag).lowercase().let {
            if (it == "in" || it.startsWith("in-")) "id" + it.removePrefix("in") else it
        }

    private fun JsonObject.text(key: String): String = (get(key) as? JsonPrimitive)?.contentOrNull.orEmpty()
}
