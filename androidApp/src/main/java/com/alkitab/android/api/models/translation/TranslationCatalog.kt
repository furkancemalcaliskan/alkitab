package com.alkitab.android.api.models.translation

import com.alkitab.core.resources.ResourceCatalog

internal fun parseTranslationCatalog(data: String): Map<String, List<TranslationBookInfoModel>> =
    ResourceCatalog.translations(data).mapValues { (_, entries) ->
        entries.map { entry ->
            TranslationBookInfoModel(entry.id).apply {
                langCode = entry.languageTag
                bookName = entry.book
                authorName = entry.author
                displayName = entry.displayName
                langName = entry.languageName
                version = entry.version
                lastUpdated = entry.version
                downloadPath = entry.location
            }
        }
    }
