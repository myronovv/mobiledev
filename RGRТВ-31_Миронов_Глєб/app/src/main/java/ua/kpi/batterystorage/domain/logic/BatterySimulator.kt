package ua.kpi.batterystorage.domain.logic

import ua.kpi.batterystorage.domain.model.BatteryConfig
import ua.kpi.batterystorage.domain.model.BatteryReading
import ua.kpi.batterystorage.domain.model.ControlMode
import java.util.TimeZone
import kotlin.random.Random

/**
 * Модель LFP-батареї (16 послідовних комірок), що замінює реальний BMS під час навчальної розробки.
 * У промисловій системі ці дані надходили б по Modbus TCP / MQTT; інтерфейс TelemetryController
 * дозволяє замінити симулятор реальним джерелом без змін у UI.
 *
 * Фізична модель на кроці dt:
 *  - енергія:      ΔE = P·dt·η (заряд) або P·dt/η (розряд);  SoC обмежено межами [SoC_min; SoC_max];
 *  - напруга:      U = 16·OCV(SoC) + I·R_вн;  OCV — кусково-лінійна крива LFP;
 *  - струм:        I = P·1000 / U_ocv;
 *  - температура:  T' = T + (k_н·I²·R − k_о·(T − T_нав))·dt_хв  — нагрів джоулевими втратами та охолодження.
 */
class BatterySimulator(
    private val config: BatteryConfig,
    initialSocPercent: Double,
    initialTemperatureC: Double = AMBIENT_C,
    private val random: Random = Random.Default,
    private val timeZone: TimeZone = TimeZone.getDefault()
) {
    var socPercent: Double = initialSocPercent.coerceIn(0.0, 100.0)
        private set
    var temperatureC: Double = initialTemperatureC
        private set

    fun step(timestamp: Long, stepSeconds: Double, mode: ControlMode, setpointKw: Double): BatteryReading {
        val requested = when (mode) {
            ControlMode.AUTO -> autoProfileKw(hourOfDay(timestamp)).let { if (it != 0.0) it + random.nextDouble(-0.3, 0.3) else 0.0 }
            ControlMode.CHARGE -> setpointKw
            ControlMode.DISCHARGE -> -setpointKw
            ControlMode.IDLE -> 0.0
        }
        // BMS не дозволяє вийти за межі SoC: зупиняє заряд на SoC_max та розряд на SoC_min.
        val power = when {
            requested > 0 && socPercent >= config.maxSocPercent -> 0.0
            requested < 0 && socPercent <= config.minSocPercent -> 0.0
            else -> requested
        }
        val hours = stepSeconds / 3600.0
        val eta = config.oneWayEfficiency
        val deltaEnergy = if (power >= 0) power * hours * eta else power * hours / eta
        var newSoc = socPercent + deltaEnergy / config.capacityKwh * 100.0
        if (power > 0) newSoc = newSoc.coerceAtMost(config.maxSocPercent.coerceAtLeast(socPercent))
        if (power < 0) newSoc = newSoc.coerceAtLeast(config.minSocPercent.coerceAtMost(socPercent))
        socPercent = newSoc.coerceIn(0.0, 100.0)

        val ocv = packOpenCircuitVoltage(socPercent)
        val current = power * 1000.0 / ocv
        val voltage = ocv + current * INTERNAL_RESISTANCE_OHM + random.nextDouble(-0.05, 0.05)
        val heat = HEAT_COEFFICIENT * current * current * INTERNAL_RESISTANCE_OHM
        val cooling = COOLING_COEFFICIENT * (temperatureC - AMBIENT_C)
        temperatureC += (heat - cooling) * stepSeconds / 60.0

        return BatteryReading(
            timestamp = timestamp,
            socPercent = socPercent,
            powerKw = power,
            voltageV = voltage,
            currentA = current,
            temperatureC = temperatureC
        )
    }

    /** Добовий профіль автоматичного режиму: заряд вночі та вдень (надлишок СЕС), розряд у пікові години. */
    fun autoProfileKw(hour: Int): Double = when (hour) {
        in 0..5, 23 -> 3.0
        in 7..9 -> -2.5
        in 11..15 -> 1.5
        in 17..21 -> -3.5
        else -> 0.0
    }.coerceIn(-config.maxDischargeKw, config.maxChargeKw)

    private fun hourOfDay(timestamp: Long): Int =
        (((timestamp + timeZone.getOffset(timestamp)) / 3_600_000L) % 24).toInt()

    companion object {
        const val AMBIENT_C = 25.0
        const val CELLS_IN_SERIES = 16
        const val INTERNAL_RESISTANCE_OHM = 0.02
        const val HEAT_COEFFICIENT = 0.0025
        const val COOLING_COEFFICIENT = 0.05

        private val OCV_SOC = doubleArrayOf(0.0, 10.0, 20.0, 50.0, 80.0, 90.0, 100.0)
        private val OCV_CELL = doubleArrayOf(2.90, 3.20, 3.25, 3.29, 3.33, 3.35, 3.50)

        /** Напруга розімкненого кола батареї з 16 LFP-комірок (лінійна інтерполяція по таблиці). */
        fun packOpenCircuitVoltage(soc: Double): Double {
            val s = soc.coerceIn(0.0, 100.0)
            var k = 0
            while (k < OCV_SOC.size - 2 && s > OCV_SOC[k + 1]) k++
            val t = (s - OCV_SOC[k]) / (OCV_SOC[k + 1] - OCV_SOC[k])
            return CELLS_IN_SERIES * (OCV_CELL[k] + t * (OCV_CELL[k + 1] - OCV_CELL[k]))
        }
    }
}
