package com.furkancemalcaliskan.alkitab.api

import com.furkancemalcaliskan.alkitab.api.models.AppUpdate
import com.furkancemalcaliskan.alkitab.api.models.ResourcesVersions
import com.furkancemalcaliskan.alkitab.api.models.wbw.AvailableWbwInfoModel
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

    @GET("inventory/translations/available_translations_info.json")
    suspend fun getAvailableTranslations(): ResponseBody

    @GET("tafsirs/available_tafsirs.json")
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

    @GET("inventory/recitations/available_recitation_translations_info_v2.json")
    suspend fun getAvailableRecitationTranslations(): ResponseBody

    @GET("inventory/wbw/available_wbw_info_v2.json")
    suspend fun getAvailableWbwInfo(): AvailableWbwInfoModel

    @GET("inventory/templates/available_templates.json.gz")
    @Streaming
    suspend fun getAvailableTemplates(): Response<ResponseBody>
}
