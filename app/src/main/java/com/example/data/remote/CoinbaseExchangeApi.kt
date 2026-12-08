package com.example.data.remote

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Public Coinbase Exchange market data API (no API key required).
 * Each candle item is [time_epoch_seconds, low, high, open, close, volume].
 */
interface CoinbaseExchangeApi {
    @GET("products/{productId}/candles")
    suspend fun getCandles(
        @Path("productId") productId: String,
        @Query("granularity") granularity: Int = 3600
    ): List<List<Double>>

    companion object {
        const val BASE_URL = "https://api.exchange.coinbase.com/"
    }
}
