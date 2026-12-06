package ua.kpi.batterystorage.data

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import ua.kpi.batterystorage.data.local.AppDatabase
import ua.kpi.batterystorage.data.remote.EnergyChartsApi
import ua.kpi.batterystorage.data.remote.PriceResponseDto
import ua.kpi.batterystorage.data.repository.TariffRepositoryImpl
import ua.kpi.batterystorage.domain.model.PriceSource
import ua.kpi.batterystorage.testutil.SampleData

/**
 * Інтеграційний тест Retrofit + Room: MockWebServer імітує Energy-Charts API,
 * перевіряємо розбір JSON, усереднення 15-хв цін, кешування і офлайн-режим.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class TariffRepositoryTest {

    private lateinit var server: MockWebServer
    private lateinit var db: AppDatabase
    private lateinit var repo: TariffRepositoryImpl
    private val start = SampleData.DAY_START

    @Before
    fun setUp() {
        server = MockWebServer().apply { start() }
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries().build()
        repo = TariffRepositoryImpl(EnergyChartsApi.create(server.url("/").toString()), db.tariffDao()) { start }
    }

    @After
    fun tearDown() {
        server.shutdown()
        db.close()
    }

    /** JSON у форматі Energy-Charts: 96 значень із кроком 15 хв, ціна години h = 100 + h. */
    private fun quarterHourJson(): String {
        val times = (0 until 96).map { (start / 1000) + it * 900 }
        val prices = (0 until 96).map { 100.0 + it / 4 + (it % 4 - 1.5) } // середнє за годину = 100 + h
        return """{"unix_seconds":${times},"price":${prices},"unit":"EUR / MWh","deprecated":false}"""
    }

    @Test
    fun network_success_aggregatesToHourlyAndCaches() = runTest {
        server.enqueue(MockResponse().setBody(quarterHourJson()))
        val series = repo.loadPrices("PL", start, 24, forceRefresh = true)

        assertEquals(PriceSource.NETWORK, series.source)
        assertEquals(24, series.prices.size)
        assertEquals(100.0, series.prices[0].priceEurMwh, 1e-9)
        assertEquals(123.0, series.prices[23].priceEurMwh, 1e-9)
        val request = server.takeRequest()
        assertEquals("/price?bzn=PL&start=2026-12-05&end=2026-12-06", request.path)

        // Повторний виклик без forceRefresh береться з кешу без звернення до мережі.
        val cached = repo.loadPrices("PL", start, 24, forceRefresh = false)
        assertEquals(PriceSource.CACHE, cached.source)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun server_error_fallsBackToCache() = runTest {
        server.enqueue(MockResponse().setBody(quarterHourJson()))
        repo.loadPrices("HU", start, 24, forceRefresh = true)
        server.enqueue(MockResponse().setResponseCode(429).setBody("Too Many Requests"))

        val series = repo.loadPrices("HU", start, 24, forceRefresh = true)
        assertEquals(PriceSource.CACHE, series.source)
        assertEquals(24, series.prices.size)
        assertNotNull(series.message)
    }

    @Test
    fun no_network_and_no_cache_usesTypicalProfile() = runTest {
        server.enqueue(MockResponse().setResponseCode(500))
        val series = repo.loadPrices("RO", start, 24, forceRefresh = true)
        assertEquals(PriceSource.DEFAULT_PROFILE, series.source)
        assertEquals(24, series.prices.size)
        assertTrue(series.message!!.contains("HttpException"))
    }

    @Test
    fun malformed_json_isHandledAsNetworkError() = runTest {
        server.enqueue(MockResponse().setBody("not a json"))
        val series = repo.loadPrices("SK", start, 24, forceRefresh = true)
        assertEquals(PriceSource.DEFAULT_PROFILE, series.source)
    }

    @Test
    fun aggregateHourly_skipsNullValues() {
        val dto = PriceResponseDto(listOf(0L, 900L, 1800L, 3600L), listOf(10.0, null, 30.0, 50.0), "EUR / MWh")
        val hourly = TariffRepositoryImpl.aggregateHourly(dto)
        assertEquals(listOf(20.0, 50.0), hourly.map { it.priceEurMwh })
        assertEquals(listOf(0L, 3_600_000L), hourly.map { it.startEpochMs })
    }
}
