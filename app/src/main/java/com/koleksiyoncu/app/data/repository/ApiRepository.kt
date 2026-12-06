package com.koleksiyoncu.app.data.repository

import com.koleksiyoncu.app.data.remote.ApiClient
import com.koleksiyoncu.app.data.remote.CurrencyApi
import com.koleksiyoncu.app.data.remote.WikipediaApi
import com.koleksiyoncu.app.data.remote.dto.WikiSummaryDto
import com.koleksiyoncu.app.util.AppException
import retrofit2.HttpException
import java.time.LocalDate

/** Döviz kurları sonucu: base = TRY iken "1 TL kaç USD" bilgisi */
data class RatesResult(val date: String, val tryToForeign: Map<String, Double>) {
    /** 1 birim yabancı paranın TL karşılığı (ör. 1 USD = 51,02 TL) */
    fun foreignToTry(code: String): Double? = tryToForeign[code]?.takeIf { it > 0 }?.let { 1.0 / it }
}

data class RatePoint(val date: String, val value: Double)

/** İki Web API'sine erişimi tek bir yerde toplayan depo sınıfı */
class ApiRepository(
    private val currencyApi: CurrencyApi = ApiClient.currencyApi,
    private val wikipediaApi: WikipediaApi = ApiClient.wikipediaApi
) {
    companion object {
        val CURRENCIES = listOf("USD", "EUR", "GBP", "CHF", "JPY", "CAD", "AUD")

        // Kurlar gün içinde değişmediği için son sonuç bellekte tutulur (gereksiz istek atılmaz).
        @Volatile private var cachedRates: RatesResult? = null
        private val wikiCache = mutableMapOf<String, WikiSummaryDto>()
    }

    suspend fun latestRates(forceRefresh: Boolean = false): RatesResult {
        if (!forceRefresh) cachedRates?.let { return it }
        val dto = currencyApi.latest(base = "TRY", symbols = CURRENCIES.joinToString(","))
        val result = RatesResult(dto.date.orEmpty(), dto.rates.orEmpty())
        cachedRates = result
        return result
    }

    /** Son [days] gündeki [code]/TRY kurunu döndürür (grafik için). */
    suspend fun history(code: String, days: Long = 30): List<RatePoint> {
        val start = LocalDate.now().minusDays(days).toString()   // yyyy-MM-dd
        val dto = currencyApi.timeSeries(start, base = code, symbols = "TRY")
        return dto.rates.orEmpty()
            .mapNotNull { (date, map) -> map["TRY"]?.let { RatePoint(date, it) } }
            .sortedBy { it.date }
    }

    /** Ülkenin Türkçe Wikipedia özeti (bayrak resmi + kısa açıklama). */
    suspend fun countrySummary(countryName: String): WikiSummaryDto {
        val title = countryName.trim().replace(' ', '_')
        if (title.isEmpty()) throw AppException("Ülke bilgisi girilmemiş.")
        wikiCache[title]?.let { return it }
        return try {
            wikipediaApi.summary(title).also { wikiCache[title] = it }
        } catch (e: HttpException) {
            if (e.code() == 404) throw AppException("\"$countryName\" için ansiklopedi kaydı bulunamadı.")
            throw e
        }
    }
}
