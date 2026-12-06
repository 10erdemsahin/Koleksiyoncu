package com.koleksiyoncu.app.data.remote

import com.koleksiyoncu.app.data.remote.dto.LatestRatesDto
import com.koleksiyoncu.app.data.remote.dto.TimeSeriesDto
import com.koleksiyoncu.app.data.remote.dto.WikiSummaryDto
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

/**
 * 1. Web API: Frankfurter — ücretsiz, anahtar gerektirmeyen döviz kuru servisi.
 * Kullanıldığı ekranlar: Döviz Kurları ekranı ve Ürün Detay ekranı (fiyatın USD/EUR karşılığı).
 */
interface CurrencyApi {
    @GET("latest")
    suspend fun latest(
        @Query("base") base: String,
        @Query("symbols") symbols: String
    ): LatestRatesDto

    /** Belirli bir tarihten bugüne kadar olan günlük kurlar (grafik için). */
    @GET("{start}..")
    suspend fun timeSeries(
        @Path("start") startDate: String,
        @Query("base") base: String,
        @Query("symbols") symbols: String
    ): TimeSeriesDto
}

/**
 * 2. Web API: Wikipedia REST API — Türkçe ansiklopedi özetleri.
 * Kullanıldığı ekran: Ürün Detay ekranı ("Menşe Ülke" kartı: bayrak + kısa bilgi).
 */
interface WikipediaApi {
    @GET("api/rest_v1/page/summary/{title}")
    suspend fun summary(@Path("title") title: String): WikiSummaryDto
}

/** Retrofit istemcilerini tek bir yerde oluşturan nesne (singleton). */
object ApiClient {

    private val okHttp: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            // Wikipedia, istemcinin kendini tanıtan bir User-Agent göndermesini ister.
            .addInterceptor { chain ->
                chain.proceed(
                    chain.request().newBuilder()
                        .header("User-Agent", "KoleksiyoncuApp/1.0 (Android)")
                        .build()
                )
            }
            .addInterceptor(HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            })
            .build()
    }

    private fun retrofit(baseUrl: String): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(okHttp)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val currencyApi: CurrencyApi by lazy {
        retrofit("https://api.frankfurter.dev/v1/").create(CurrencyApi::class.java)
    }

    val wikipediaApi: WikipediaApi by lazy {
        retrofit("https://tr.wikipedia.org/").create(WikipediaApi::class.java)
    }
}
