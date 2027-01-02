package com.alkitab.core.resources

import com.alkitab.core.preferences.AppLanguages

data class InstalledReadingPair(val translationId: String, val tafsirId: String)

object ReadingResourceSelection {
    fun readyPair(translationId: String?, tafsirId: String?): InstalledReadingPair? =
        if (translationId.isNullOrBlank() || tafsirId.isNullOrBlank()) null
        else InstalledReadingPair(translationId, tafsirId)

    fun forLanguage(resources: List<ContentResource>, kind: ResourceKind, languageTag: String): ContentResource? {
        val codes = AppLanguages.resourceLanguageCodes(languageTag, AppLanguages.supported.map { it.tag })
        return ResourceCatalog.firstForLanguages(resources.filter { it.kind == kind }.groupBy { it.languageTag }, codes) {
            kind != ResourceKind.WordByWord || it.hasTranslation
        }
    }

    /** Earlier app builds saved identifiers and display names, with no language field in the receipt. */
    fun legacyLanguageTag(kind: ResourceKind, id: String): String = when (kind) {
        ResourceKind.WordByWord -> id.removePrefix("wbw_").substringBefore('_')
        else -> id.substringBefore('_').substringBefore('-')
    }
}
