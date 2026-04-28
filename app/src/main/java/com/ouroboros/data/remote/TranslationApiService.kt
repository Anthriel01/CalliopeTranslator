package com.ouroboros.data.remote

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Google Translate resmi olmayan Web API aracı.
 * Banlanma riskini azaltmak için Chrome eklentisi taklidi yapar.
 */
interface TranslationApiService {

    @GET("translate_a/single")
    suspend fun translate(
        @Query("q") text: String,
        @Query("sl") sourceLang: String = "en",
        @Query("tl") targetLang: String = "tr",
        @Query("client") client: String = "dict-chrome-ex", // "gtx" yerine eklenti istemcisi kullanımı
        @Query("dt") dt: String = "t"
    ): List<Any>

    companion object {
        private const val BASE_URL = "https://translate.googleapis.com/"

        fun create(): TranslationApiService {
            val client = OkHttpClient.Builder()
                .addInterceptor { chain ->
                    val request = chain.request().newBuilder()
                        // Gerçek bir Chrome eklentisi gibi davran
                        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                        .header("Referer", "https://translate.google.com/")
                        .build()
                    chain.proceed(request)
                }
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(TranslationApiService::class.java)
        }
    }
}
