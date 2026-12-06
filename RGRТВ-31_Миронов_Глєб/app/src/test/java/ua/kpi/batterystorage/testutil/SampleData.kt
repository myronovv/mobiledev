package ua.kpi.batterystorage.testutil

import ua.kpi.batterystorage.domain.logic.BatterySimulator
import ua.kpi.batterystorage.domain.model.BatteryConfig
import ua.kpi.batterystorage.domain.model.BatteryReading
import ua.kpi.batterystorage.domain.model.ControlMode
import ua.kpi.batterystorage.domain.model.HourPrice
import ua.kpi.batterystorage.data.repository.TariffRepositoryImpl
import java.util.TimeZone
import kotlin.random.Random

/** Детерміновані тестові дані (фіксоване зерно генератора й часовий пояс Києва). */
object SampleData {
    val KYIV: TimeZone = TimeZone.getTimeZone("Europe/Kyiv")

    /** 06.12.2026 00:00 за Києвом. */
    const val DAY_START = 1796508000000L

    fun reading(t: Long, soc: Double, p: Double, temp: Double = 25.0) =
        BatteryReading(t, soc, p, 52.0, p * 1000 / 52.0, temp)

    /** Добова історія з симулятора в автоматичному режимі, крок 5 хв. */
    fun simulatedDay(config: BatteryConfig = BatteryConfig(), hours: Int = 24, start: Long = DAY_START): List<BatteryReading> {
        val sim = BatterySimulator(config, 55.0, 25.0, Random(42), KYIV)
        return (1..hours * 12).map { k -> sim.step(start + k * 300_000L, 300.0, ControlMode.AUTO, 0.0) }
    }

    /** Ціни типового профілю на добу. */
    fun typicalPrices(start: Long = DAY_START): List<HourPrice> = TariffRepositoryImpl.defaultProfile(start, 24, KYIV)
}
