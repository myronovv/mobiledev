package ua.kpi.batterystorage.domain.logic

import ua.kpi.batterystorage.domain.model.BatteryConfig

enum class HealthStatus(val title: String) { GOOD("Добрий"), FAIR("Задовільний"), POOR("Потребує заміни") }

data class HealthReport(
    val sohPercent: Double,
    val equivalentCycles: Double,
    val remainingCycles: Double,
    val status: HealthStatus
)

/**
 * Завдання 5 (частина 2). Оцінка стану здоров'я батареї (SoH, State of Health).
 *
 * Лінійна модель циклічної деградації: за [BatteryConfig.cycleLife] еквівалентних повних циклів
 * ємність знижується до 80 % (стандартний критерій кінця ресурсу).
 *   SoH = 100 − 20 · N_екв / N_ресурс − k_T · частка_часу_T>35°C
 * Робота при підвищеній температурі прискорює старіння — враховуємо штрафом до [MAX_THERMAL_PENALTY] %.
 */
object HealthEstimator {

    const val END_OF_LIFE_SOH = 80.0
    const val MAX_THERMAL_PENALTY = 2.0

    fun estimate(monitoredCycles: Double, highTemperatureSharePercent: Double, config: BatteryConfig): HealthReport {
        require(monitoredCycles >= 0) { "Кількість циклів не може бути від'ємною" }
        val cycles = config.cyclesBeforeMonitoring + monitoredCycles
        val cycleFade = (100.0 - END_OF_LIFE_SOH) * cycles / config.cycleLife
        val thermal = MAX_THERMAL_PENALTY * highTemperatureSharePercent.coerceIn(0.0, 100.0) / 100.0
        val soh = (100.0 - cycleFade - thermal).coerceIn(0.0, 100.0)
        val remaining = ((soh - END_OF_LIFE_SOH) / (100.0 - END_OF_LIFE_SOH) * config.cycleLife).coerceAtLeast(0.0)
        val status = when {
            soh >= 90.0 -> HealthStatus.GOOD
            soh >= END_OF_LIFE_SOH -> HealthStatus.FAIR
            else -> HealthStatus.POOR
        }
        return HealthReport(soh, cycles, remaining, status)
    }
}
