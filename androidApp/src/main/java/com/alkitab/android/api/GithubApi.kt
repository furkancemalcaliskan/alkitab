package com.alkitab.android.api

import com.alkitab.android.api.models.AppUpdate
import com.alkitab.android.api.models.ResourcesVersions
import com.alkitab.android.api.models.wbw.AvailableWbwInfoModel
import com.alkitab.core.resources.ContentSource
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Path
import retrofit2.http.Streaming

interface GithubApi {
    @GET("inventory/versions/app_updates.json")
    suspend fun getAppUpdates(): List<AppUpdate>

    @GET("inventory/versions/resources_versions.json")
    suspend fun getResourcesVersions(): ResourcesVersions

    @GET(ContentSource.TRANSLATIONS_CATALOG)
    suspend fun getAvailableTranslations(): ResponseBody

    @GET(ContentSource.TAFSIR_CATALOG)
    @Headers("Cache-Control: no-cache")
    suspend fun getAvailableTafsirs(): ResponseBody

    @GET("tafsirs/{key}/{range}.json")
    @Streaming
    suspend fun getTafsirsByChapter(
        @Path("key") key: String,
        @Path("range") range: String,
    ): ResponseBody

    @GET("inventory/recitations/available_recitations_info_v2.json")
    suspend fun getAvailableRecitations(): ResponseBody

    @GET(ContentSource.WBW_CATALOG)
    suspend fun getAvailableWbwInfo(): AvailableWbwInfoModel

    @GET("inventory/templates/available_templates.json.gz")
    @Streaming
    suspend fun getAvailableTemplates(): Response<ResponseBody>
}
