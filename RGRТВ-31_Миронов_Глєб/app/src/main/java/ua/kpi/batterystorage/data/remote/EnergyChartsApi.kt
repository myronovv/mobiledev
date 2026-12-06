package ua.kpi.batterystorage.data.remote

import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

/**
 * REST API Energy-Charts (Fraunhofer ISE): ціни ринку «на добу наперед» для торгових зон Європи.
 * Приклад: GET https://api.energy-charts.info/price?bzn=PL&start=2026-12-06&end=2026-12-07
 * Відповідь: {"unix_seconds":[...], "price":[...], "unit":"EUR / MWh"}
 */
interface EnergyChartsApi {
    @GET("price")
    suspend fun dayAheadPrices(
        @Query("bzn") biddingZone: String,
        @Query("start") start: String,
        @Query("end") end: String
    ): PriceResponseDto

    companion object {
        const val BASE_URL = "https://api.energy-charts.info/"

        fun create(baseUrl: String = BASE_URL, logging: Boolean = false): EnergyChartsApi {
            val client = OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .apply {
                    if (logging) addInterceptor(HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BASIC))
                }
                .build()
            return Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(EnergyChartsApi::class.java)
        }
    }
}

data class PriceResponseDto(
    @SerializedName("unix_seconds") val unixSeconds: List<Long>?,
    @SerializedName("price") val price: List<Double?>?,
    @SerializedName("unit") val unit: String?
)
