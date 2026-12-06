package ua.kpi.batterystorage.data.repository

import kotlinx.coroutines.CancellationException
import ua.kpi.batterystorage.data.local.TariffDao
import ua.kpi.batterystorage.data.local.TariffPriceEntity
import ua.kpi.batterystorage.data.remote.EnergyChartsApi
import ua.kpi.batterystorage.data.remote.PriceResponseDto
import ua.kpi.batterystorage.domain.model.HourPrice
import ua.kpi.batterystorage.domain.model.PriceSeries
import ua.kpi.batterystorage.domain.model.PriceSource
import ua.kpi.batterystorage.domain.repository.TariffRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Стратегія «мережа → кеш → типовий профіль»:
 *  1) запит до Energy-Charts; 15-хвилинні ціни усереднюються до погодинних; результат кешується в Room;
 *  2) за помилки мережі — читаємо кеш за потрібний період;
 *  3) якщо кешу немає — повертаємо типовий добовий профіль, щоб застосунок працював офлайн.
 */
class TariffRepositoryImpl(
    private val api: EnergyChartsApi,
    private val dao: TariffDao,
    private val clock: () -> Long = System::currentTimeMillis
) : TariffRepository {

    override suspend fun loadPrices(zone: String, fromMs: Long, hours: Int, forceRefresh: Boolean): PriceSeries {
        val start = floorToHour(fromMs)
        val end = start + hours * HOUR_MS

        if (!forceRefresh) {
            val cached = dao.range(zone, start, end)
            if (cached.size >= hours) return PriceSeries(zone, cached.map { it.toDomain() }, PriceSource.CACHE)
        }

        val networkError: String = try {
            val dto = api.dayAheadPrices(zone, isoDate(start), isoDate(end))
            val prices = aggregateHourly(dto).filter { it.startEpochMs in start until end }
            if (prices.isNotEmpty()) {
                val now = clock()
                dao.upsertAll(prices.map { TariffPriceEntity(zone, it.startEpochMs, it.priceEurMwh, now) })
                val note = if (prices.size < hours) "Опубліковано ціни лише на ${prices.size} год" else null
                return PriceSeries(zone, prices, PriceSource.NETWORK, note)
            }
            "Сервер не повернув цін для зони $zone"
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            "Немає зв'язку з сервером цін (${e.javaClass.simpleName})"
        }

        val cached = dao.range(zone, start, end)
        if (cached.isNotEmpty()) {
            return PriceSeries(zone, cached.map { it.toDomain() }, PriceSource.CACHE, networkError)
        }
        return PriceSeries(zone, defaultProfile(start, hours), PriceSource.DEFAULT_PROFILE, networkError)
    }

    companion object {
        const val HOUR_MS = 3_600_000L

        /** Типовий добовий профіль цін (€/МВт·год): нічний мінімум, ранковий і вечірній піки, денний провал СЕС. */
        val TYPICAL_PROFILE = doubleArrayOf(
            85.0, 78.0, 74.0, 72.0, 73.0, 80.0, 98.0, 120.0, 125.0, 110.0, 92.0, 80.0,
            72.0, 68.0, 70.0, 82.0, 100.0, 135.0, 160.0, 150.0, 130.0, 115.0, 100.0, 92.0
        )

        fun floorToHour(ms: Long): Long = ms - Math.floorMod(ms, HOUR_MS)

        /** Усереднення цін (у т.ч. 15-хвилинних) у погодинні значення; пропущені значення ігноруються. */
        fun aggregateHourly(dto: PriceResponseDto): List<HourPrice> {
            val times = dto.unixSeconds.orEmpty()
            val values = dto.price.orEmpty()
            return times.indices
                .filter { it < values.size && values[it] != null }
                .groupBy { floorToHour(times[it] * 1000) }
                .map { (hour, idx) -> HourPrice(hour, idx.map { values[it]!! }.average()) }
                .sortedBy { it.startEpochMs }
        }

        fun defaultProfile(startMs: Long, hours: Int, timeZone: TimeZone = TimeZone.getDefault()): List<HourPrice> =
            (0 until hours).map { h ->
                val t = startMs + h * HOUR_MS
                val hourOfDay = (((t + timeZone.getOffset(t)) / HOUR_MS) % 24).toInt()
                HourPrice(t, TYPICAL_PROFILE[hourOfDay])
            }

        private fun isoDate(ms: Long): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date(ms))
    }
}
