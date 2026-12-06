package ua.kpi.batterystorage.domain.logic

import ua.kpi.batterystorage.domain.model.AlarmType
import ua.kpi.batterystorage.domain.model.BatteryConfig
import ua.kpi.batterystorage.domain.model.BatteryReading
import ua.kpi.batterystorage.domain.model.Severity
import java.util.Locale

data class AlarmCandidate(
    val type: AlarmType,
    val severity: Severity,
    val message: String,
    val value: Double
)

/**
 * Завдання 5 (частина 1). Перевірка телеметрії на вихід за експлуатаційні межі.
 * Межі напруги задано для LFP-батареї: 0,875…1,14 від номінальної напруги.
 */
class AlarmEvaluator(private val config: BatteryConfig) {

    fun evaluate(r: BatteryReading): List<AlarmCandidate> = buildList {
        if (r.socPercent <= config.minSocPercent) {
            val severity = if (r.socPercent <= config.minSocPercent - 5) Severity.CRITICAL else Severity.WARNING
            add(AlarmCandidate(AlarmType.SOC_LOW, severity, "SoC ${fmt(r.socPercent)} % ≤ мінімуму ${fmt(config.minSocPercent)} %", r.socPercent))
        }
        if (r.socPercent >= config.maxSocPercent) {
            val severity = if (r.socPercent >= 99.0) Severity.CRITICAL else Severity.INFO
            add(AlarmCandidate(AlarmType.SOC_HIGH, severity, "SoC ${fmt(r.socPercent)} % ≥ межі ${fmt(config.maxSocPercent)} %", r.socPercent))
        }
        when {
            r.temperatureC >= config.maxTemperatureC ->
                add(AlarmCandidate(AlarmType.OVER_TEMPERATURE, Severity.CRITICAL, "Температура ${fmt(r.temperatureC)} °C ≥ ${fmt(config.maxTemperatureC)} °C", r.temperatureC))
            r.temperatureC >= config.maxTemperatureC - WARNING_TEMPERATURE_MARGIN ->
                add(AlarmCandidate(AlarmType.HIGH_TEMPERATURE, Severity.WARNING, "Температура ${fmt(r.temperatureC)} °C наближається до межі", r.temperatureC))
            r.temperatureC <= 0.0 ->
                add(AlarmCandidate(AlarmType.UNDER_TEMPERATURE, Severity.WARNING, "Температура ${fmt(r.temperatureC)} °C — заряджання LFP заборонене", r.temperatureC))
        }
        if (r.powerKw > config.maxChargeKw + POWER_TOLERANCE_KW) {
            add(AlarmCandidate(AlarmType.OVER_POWER, Severity.WARNING, "Заряд ${fmt(r.powerKw)} кВт > ${fmt(config.maxChargeKw)} кВт", r.powerKw))
        } else if (-r.powerKw > config.maxDischargeKw + POWER_TOLERANCE_KW) {
            add(AlarmCandidate(AlarmType.OVER_POWER, Severity.WARNING, "Розряд ${fmt(-r.powerKw)} кВт > ${fmt(config.maxDischargeKw)} кВт", r.powerKw))
        }
        val vMin = config.nominalVoltageV * 0.875
        val vMax = config.nominalVoltageV * 1.14
        if (r.voltageV < vMin || r.voltageV > vMax) {
            add(AlarmCandidate(AlarmType.VOLTAGE_OUT_OF_RANGE, Severity.CRITICAL, "Напруга ${fmt(r.voltageV)} В поза межами ${fmt(vMin)}–${fmt(vMax)} В", r.voltageV))
        }
    }

    companion object {
        const val WARNING_TEMPERATURE_MARGIN = 5.0
        const val POWER_TOLERANCE_KW = 0.1

        /** Захист від «дребезгу»: не створюємо повторну тривогу, поки попередню того ж типу не підтверджено. */
        fun filterNew(candidates: List<AlarmCandidate>, activeTypes: Set<AlarmType>): List<AlarmCandidate> =
            candidates.filter { it.type !in activeTypes }

        private fun fmt(v: Double) = String.format(Locale.US, "%.1f", v)
    }
}
