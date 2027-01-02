package com.alkitab.android.api.models.tafsir

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import java.time.Instant


typealias TafsirModel = com.alkitab.core.resources.TafsirBlock

@Serializable
data class TafsirResponseModel(
    val version: String,
    val timestamp: String,
    val surahs: List<Int>,
    val tafsirs: List<TafsirModel>,
) {
    @Transient
    val timestamp1: Long = try {
        Instant.parse(timestamp).toEpochMilli()
    } catch (e: Exception) {
        -1L
    }
}
