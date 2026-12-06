package com.koleksiyoncu.app.data.remote.dto

/*
 * Web API'lerinden dönen JSON yanıtlarının Kotlin karşılıkları.
 * Gson, JSON alan adlarını buradaki özellik adlarıyla eşleştirir.
 */

// ---------- 1. API: Frankfurter (Avrupa Merkez Bankası döviz kurları) ----------
// Örnek: GET https://api.frankfurter.dev/v1/latest?base=TRY&symbols=USD,EUR
// {"amount":1.0,"base":"TRY","date":"2026-12-04","rates":{"EUR":0.0181,"USD":0.0196}}
data class LatestRatesDto(
    val amount: Double?,
    val base: String?,
    val date: String?,
    val rates: Map<String, Double>?
)

// Örnek: GET https://api.frankfurter.dev/v1/2026-11-01..?base=USD&symbols=TRY
// {"base":"USD","start_date":"...","end_date":"...","rates":{"2026-11-03":{"TRY":50.6}, ...}}
data class TimeSeriesDto(
    val base: String?,
    val rates: Map<String, Map<String, Double>>?
)

// ---------- 2. API: Wikipedia REST API (Türkçe ansiklopedi özeti) ----------
// Örnek: GET https://tr.wikipedia.org/api/rest_v1/page/summary/Almanya
// Ülke sayfaları için "thumbnail" genellikle o ülkenin bayrağıdır.
data class WikiSummaryDto(
    val title: String?,
    val description: String?,
    val extract: String?,
    val thumbnail: WikiImageDto?,
    val content_urls: WikiContentUrlsDto?
)

data class WikiImageDto(val source: String?, val width: Int?, val height: Int?)
data class WikiContentUrlsDto(val mobile: WikiPageUrlDto?)
data class WikiPageUrlDto(val page: String?)
