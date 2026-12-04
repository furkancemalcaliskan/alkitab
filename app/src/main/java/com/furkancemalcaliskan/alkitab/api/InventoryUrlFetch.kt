package com.furkancemalcaliskan.alkitab.api

import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.ResponseBody
import retrofit2.Response
import java.io.IOException

private val contentBase = ApiConfig.CONTENT_RAW_BASE_URL.toHttpUrl()

fun resolveInventoryUrl(url: String): String? {
    if (url.isBlank()) return null

    val resolved = url.toHttpUrlOrNull() ?: contentBase.resolve(url) ?: return null
    val normalizedUrl = resolved.toString()
    return normalizedUrl.takeIf {
        it.startsWith(ApiConfig.CONTENT_RAW_BASE_URL) ||
            it.startsWith(ApiConfig.CONTENT_RELEASES_BASE_URL)
    }
}

// Audio payloads have separate download clients and use the reciter's URLs.
suspend fun fetchInventoryStreamingResponse(url: String): Response<ResponseBody> {
    val contentUrl = resolveInventoryUrl(url)
        ?: throw IOException("Invalid Al-Kitab content URL")
    return RetrofitInstance.any.downloadStreaming(contentUrl)
}
