package com.furkancemalcaliskan.alkitab.api

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

object JsonHelper {
    @OptIn(ExperimentalSerializationApi::class)
    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
        explicitNulls = false
    }
}

fun JsonObject?.safeInt(key: String, default: Int): Int {
    if (this == null) return default

    try {
        return this[key]?.jsonPrimitive?.intOrNull ?: default
    } catch (e: Exception) {
        return default
    }
}

fun JsonObject?.safeString(key: String): String? {
    if (this == null) return null

    try {
        return this[key]?.jsonPrimitive?.contentOrNull
    } catch (e: Exception) {
        return null
    }
}

fun JsonObject?.safeString(key: String, default: String): String {
    if (this == null) return default

    try {
        return this[key]?.jsonPrimitive?.contentOrNull ?: default
    } catch (e: Exception) {
        return default
    }
}

fun JsonObject?.safeFloat(key: String): Float? {
    if (this == null) return null

    try {
        return this[key]?.jsonPrimitive?.contentOrNull?.toFloat()
    } catch (e: Exception) {
        return null
    }
}

fun JsonObject?.safeFloat(key: String, default: Float): Float {
    if (this == null) return default

    try {
        return this[key]?.jsonPrimitive?.contentOrNull?.toFloat() ?: default
    } catch (e: Exception) {
        return default
    }
}

fun JsonObject?.safeJsonObject(key: String): JsonObject? {
    if (this == null) return null

    try {
        return this[key]?.jsonObject
    } catch (e: Exception) {
        return null
    }
}

fun JsonObject?.safeJsonArray(key: String): JsonArray? {
    if (this == null) return null

    try {
        return this[key]?.jsonArray
    } catch (e: Exception) {
        return null
    }
}
