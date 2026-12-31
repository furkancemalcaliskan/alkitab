package com.alkitab.android.api.models.translation

import com.alkitab.android.api.JsonHelper
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

internal fun parseTranslationCatalog(data: String): Map<String, List<TranslationBookInfoModel>> {
    val catalog = JsonHelper.json.parseToJsonElement(data).jsonObject
    return catalog["translations"]?.jsonObject?.mapValues { (language, entries) ->
        entries.jsonObject.map { (slug, value) ->
            val info = value.jsonObject
            TranslationBookInfoModel(slug).apply {
                langCode = language
                bookName = info["book"]?.jsonPrimitive?.contentOrNull.orEmpty()
                authorName = info["author"]?.jsonPrimitive?.contentOrNull.orEmpty()
                displayName = info["displayName"]?.jsonPrimitive?.contentOrNull.orEmpty()
                langName = info["langName"]?.jsonPrimitive?.contentOrNull.orEmpty()
                version = info["version"]?.jsonPrimitive?.longOrNull ?: 1L
                lastUpdated = version
                downloadPath = info["downloadPath"]?.jsonPrimitive?.contentOrNull.orEmpty()
            }
        }
    }.orEmpty()
}
