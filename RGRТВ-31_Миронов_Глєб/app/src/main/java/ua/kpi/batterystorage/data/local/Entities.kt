package ua.kpi.batterystorage.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import ua.kpi.batterystorage.domain.model.Alarm
import ua.kpi.batterystorage.domain.model.AlarmType
import ua.kpi.batterystorage.domain.model.BatteryConfig
import ua.kpi.batterystorage.domain.model.BatteryReading
import ua.kpi.batterystorage.domain.model.HourPrice
import ua.kpi.batterystorage.domain.model.Severity

/** Таблиця журналу телеметрії. Індекс за часом пришвидшує вибірки за період. */
@Entity(tableName = "battery_readings", indices = [Index("timestamp")])
data class BatteryReadingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val socPercent: Double,
    val powerKw: Double,
    val voltageV: Double,
    val currentA: Double,
    val temperatureC: Double
) {
    fun toDomain() = BatteryReading(timestamp, socPercent, powerKw, voltageV, currentA, temperatureC)

    companion object {
        fun from(r: BatteryReading) = BatteryReadingEntity(
            timestamp = r.timestamp, socPercent = r.socPercent, powerKw = r.powerKw,
            voltageV = r.voltageV, currentA = r.currentA, temperatureC = r.temperatureC
        )
    }
}

/** Таблиця тривог (подій виходу параметрів за межі). */
@Entity(tableName = "alarms", indices = [Index("timestamp"), Index("acknowledged")])
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val type: AlarmType,
    val severity: Severity,
    val message: String,
    val value: Double,
    val acknowledged: Boolean = false
) {
    fun toDomain() = Alarm(id, timestamp, type, severity, message, value, acknowledged)

    companion object {
        fun from(a: Alarm) = AlarmEntity(a.id, a.timestamp, a.type, a.severity, a.message, a.value, a.acknowledged)
    }
}

/** Конфігурація накопичувача — завжди один рядок з id = 1. */
@Entity(tableName = "battery_config")
data class BatteryConfigEntity(
    @PrimaryKey val id: Int = SINGLE_ID,
    val name: String,
    val capacityKwh: Double,
    val nominalVoltageV: Double,
    val maxChargeKw: Double,
    val maxDischargeKw: Double,
    val roundTripEfficiencyPercent: Double,
    val minSocPercent: Double,
    val maxSocPercent: Double,
    val maxTemperatureC: Double,
    val cycleLife: Int,
    val cyclesBeforeMonitoring: Double,
    val degradationCostEurPerKwh: Double
) {
    fun toDomain() = BatteryConfig(
        name, capacityKwh, nominalVoltageV, maxChargeKw, maxDischargeKw, roundTripEfficiencyPercent,
        minSocPercent, maxSocPercent, maxTemperatureC, cycleLife, cyclesBeforeMonitoring, degradationCostEurPerKwh
    )

    companion object {
        const val SINGLE_ID = 1
        fun from(c: BatteryConfig) = BatteryConfigEntity(
            SINGLE_ID, c.name, c.capacityKwh, c.nominalVoltageV, c.maxChargeKw, c.maxDischargeKw,
            c.roundTripEfficiencyPercent, c.minSocPercent, c.maxSocPercent, c.maxTemperatureC,
            c.cycleLife, c.cyclesBeforeMonitoring, c.degradationCostEurPerKwh
        )
    }
}

/** Кеш цін ринку: складений ключ (зона торгівлі, початок години). */
@Entity(tableName = "tariff_prices", primaryKeys = ["zone", "startEpochMs"])
data class TariffPriceEntity(
    val zone: String,
    val startEpochMs: Long,
    val priceEurMwh: Double,
    val fetchedAt: Long
) {
    fun toDomain() = HourPrice(startEpochMs, priceEurMwh)
}
