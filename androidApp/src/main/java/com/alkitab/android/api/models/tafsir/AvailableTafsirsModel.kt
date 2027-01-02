package com.alkitab.android.api.models.tafsir

import com.alkitab.core.resources.ResourceCatalog
import kotlinx.serialization.Serializable

@Serializable
data class AvailableTafsirsModel(
    val version: String,
    val tafsirs: Map<String, List<TafsirInfoModel>>
) {
    companion object {
        fun fromCatalog(document: String): AvailableTafsirsModel {
            val catalog = ResourceCatalog.tafsirs(document)
            return AvailableTafsirsModel(catalog.version, catalog.tafsirs.mapValues { (_, entries) ->
                entries.map { TafsirInfoModel(it.key, it.name, it.author, it.langCode, it.langName) }
            })
        }
    }
}
