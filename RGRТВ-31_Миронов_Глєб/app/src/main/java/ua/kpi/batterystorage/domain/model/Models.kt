package ua.kpi.batterystorage.domain.model

/**
 * Доменні моделі системи накопичення енергії (BESS — Battery Energy Storage System).
 * Не залежать від Android, Room чи Retrofit, тому легко тестуються звичайним JUnit.
 */

/** Режим керування, який задає оператор. */
enum class ControlMode(val title: String) {
    AUTO("Авто"),
    CHARGE("Заряд"),
    DISCHARGE("Розряд"),
    IDLE("Стоп")
}

/** Фактичний стан роботи накопичувача, визначений за знаком потужності. */
enum class OperatingState(val title: String) {
    CHARGING("Заряджання"),
    DISCHARGING("Розряджання"),
    IDLE("Очікування")
}

/**
 * Один вимір телеметрії BMS.
 * Знак потужності: > 0 — заряджання (споживання з мережі), < 0 — розряджання (віддача).
 */
data class BatteryReading(
    val timestamp: Long,
    val socPercent: Double,
    val powerKw: Double,
    val voltageV: Double,
    val currentA: Double,
    val temperatureC: Double
) {
    val state: OperatingState
        get() = when {
            powerKw > IDLE_THRESHOLD_KW -> OperatingState.CHARGING
            powerKw < -IDLE_THRESHOLD_KW -> OperatingState.DISCHARGING
            else -> OperatingState.IDLE
        }

    companion object {
        const val IDLE_THRESHOLD_KW = 0.05
    }
}

/** Паспортні характеристики та експлуатаційні обмеження накопичувача. */
data class BatteryConfig(
    val name: String = "BESS-01",
    val capacityKwh: Double = 20.0,
    val nominalVoltageV: Double = 51.2,
    val maxChargeKw: Double = 5.0,
    val maxDischargeKw: Double = 5.0,
    val roundTripEfficiencyPercent: Double = 92.0,
    val minSocPercent: Double = 10.0,
    val maxSocPercent: Double = 95.0,
    val maxTemperatureC: Double = 45.0,
    val cycleLife: Int = 6000,
    val cyclesBeforeMonitoring: Double = 350.0,
    val degradationCostEurPerKwh: Double = 0.02
) {
    /** ККД в одному напрямку (заряд або розряд) — корінь із ККД повного циклу. */
    val oneWayEfficiency: Double get() = kotlin.math.sqrt(roundTripEfficiencyPercent / 100.0)

    /** Перевірка узгодженості параметрів; повертає список помилок (порожній — все гаразд). */
    fun validate(): List<String> = buildList {
        if (name.isBlank()) add("Назва не може бути порожньою")
        if (capacityKwh <= 0) add("Ємність має бути більшою за 0")
        if (nominalVoltageV <= 0) add("Номінальна напруга має бути більшою за 0")
        if (maxChargeKw <= 0) add("Потужність заряду має бути більшою за 0")
        if (maxDischargeKw <= 0) add("Потужність розряду має бути більшою за 0")
        if (roundTripEfficiencyPercent !in 50.0..100.0) add("ККД циклу має бути в межах 50–100 %")
        if (minSocPercent !in 0.0..100.0 || maxSocPercent !in 0.0..100.0) add("Межі SoC мають бути в межах 0–100 %")
        if (minSocPercent >= maxSocPercent) add("Мінімальний SoC має бути меншим за максимальний")
        if (cycleLife <= 0) add("Ресурс циклів має бути більшим за 0")
        if (cyclesBeforeMonitoring < 0) add("Кількість циклів не може бути від'ємною")
        if (degradationCostEurPerKwh < 0) add("Вартість деградації не може бути від'ємною")
    }
}

enum class Severity(val title: String) { INFO("Інфо"), WARNING("Попередження"), CRITICAL("Аварія") }

enum class AlarmType(val title: String) {
    SOC_LOW("Глибокий розряд"),
    SOC_HIGH("Верхня межа заряду"),
    HIGH_TEMPERATURE("Підвищена температура"),
    OVER_TEMPERATURE("Перегрів"),
    UNDER_TEMPERATURE("Низька температура"),
    OVER_POWER("Перевищення потужності"),
    VOLTAGE_OUT_OF_RANGE("Напруга поза межами")
}

data class Alarm(
    val id: Long = 0,
    val timestamp: Long,
    val type: AlarmType,
    val severity: Severity,
    val message: String,
    val value: Double,
    val acknowledged: Boolean = false
)

/** Ціна електроенергії на ринку «на добу наперед» для однієї години. */
data class HourPrice(val startEpochMs: Long, val priceEurMwh: Double)

enum class PriceSource(val title: String) {
    NETWORK("Energy-Charts API"),
    CACHE("Кеш (офлайн)"),
    DEFAULT_PROFILE("Типовий профіль (офлайн)")
}

data class PriceSeries(
    val zone: String,
    val prices: List<HourPrice>,
    val source: PriceSource,
    val message: String? = null
)
