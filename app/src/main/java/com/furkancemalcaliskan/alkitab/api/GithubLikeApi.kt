package com.furkancemalcaliskan.alkitab.api

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Streaming

/** GitHub Raw access for relative paths in older inventory links. */
interface GithubLikeApi {
    @GET("{path}")
    @Streaming
    suspend fun getRawContent(
        @Path(value = "path", encoded = true) path: String,
    ): Response<ResponseBody>
}
