/*
 * Created by Faisal Khan on (c) 16/8/2021.
 */
package com.furkancemalcaliskan.alkitab.api.models.recitation

import com.furkancemalcaliskan.alkitab.compose.utils.appFallbackLanguageCodes
import kotlinx.serialization.Serializable

@Serializable
data class RecitationInfoModel(
    val style: String?,
    val styleTranslations: Map<String, String> = mapOf(),
) : RecitationInfoBaseModel() {
    fun getStyleName(): String? {
        return appFallbackLanguageCodes()
            .firstNotNullOfOrNull { styleTranslations[it] }
            ?: this.reciter
    }
}
