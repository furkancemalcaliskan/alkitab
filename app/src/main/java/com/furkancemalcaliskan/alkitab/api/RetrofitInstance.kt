package com.furkancemalcaliskan.alkitab.api

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.furkancemalcaliskan.alkitab.BuildConfig
import com.furkancemalcaliskan.alkitab.utils.Logger
import kotlinx.serialization.ExperimentalSerializationApi
import okhttp3.ConnectionSpec
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit

@OptIn(ExperimentalSerializationApi::class)
object RetrofitInstance {
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectionSpecs(
            listOf(
                ConnectionSpec.MODERN_TLS,
                ConnectionSpec.COMPATIBLE_TLS,
                ConnectionSpec.CLEARTEXT
            )
        )
        .addInterceptor { chain ->
            Logger.print(chain.request().url)

            val newRequest = chain.request().newBuilder()
                .addHeader("X-Al-Kitab-Version", BuildConfig.VERSION_CODE.toString())
                .build()

            return@addInterceptor chain.proceed(newRequest)
        }
        .cache(null)
        .build()

    val github: GithubApi by lazy {
        Retrofit.Builder()
            .baseUrl(ApiConfig.CONTENT_RAW_BASE_URL)
            .addConverterFactory(
                JsonHelper.json.asConverterFactory("application/json".toMediaType())
            )
            .client(client)
            .build()
            .create(GithubApi::class.java)
    }

    val any: AnyApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://example.com")
            .addConverterFactory(
                JsonHelper.json.asConverterFactory("application/json".toMediaType())
            )
            .client(client)
            .build()
            .create(AnyApi::class.java)
    }
}
