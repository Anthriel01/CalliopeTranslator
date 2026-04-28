package com.ouroboros.data.remote

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST

/**
 * DeepL API (Free) Servis Arayüzü.
 * Dünyanın en kaliteli çeviri motoruna erişim sağlar.
 */
data class DeepLRequest(
    val text: List<String>,
    val target_lang: String = "TR"
)

data class DeepLTranslation(
    val detected_source_language: String,
    val text: String
)

data class DeepLResponse(
    val translations: List<DeepLTranslation>
)

interface DeepLApiService {

    @POST("v2/translate")
    suspend fun translate(
        @Body request: DeepLRequest
    ): DeepLResponse

    companion object {
        private const val BASE_URL = "https://api-free.deepl.com/"
        private const val API_KEY = "e481824d-ded4-4cd5-8f2d-75ba743330ff:fx"

        fun create(): DeepLApiService {
            val client = OkHttpClient.Builder()
                .addInterceptor { chain ->
                    val request = chain.request().newBuilder()
                        .header("Authorization", "DeepL-Auth-Key $API_KEY")
                        .header("Content-Type", "application/json")
                        .build()
                    chain.proceed(request)
                }
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(DeepLApiService::class.java)
        }
    }
}
