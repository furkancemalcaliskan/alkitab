package com.furkancemalcaliskan.alkitab.api.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ResourcesVersions(
    @SerialName("translations") val translationsVersion: Long,
    @SerialName("recitations") val recitationsVersion: Long,
    @SerialName("recitationTranslations") val recitationTranslationsVersion: Long,
    @SerialName("tafsirs") val tafsirsVersion: Long,
    @SerialName("wbw") val wbwVersion: Long,
    @SerialName("wbw_audio") val wbwAudioVersion: Long = 0L,
    @SerialName("templates") val templatesVersion: Long = 0L,
)
