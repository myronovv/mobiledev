package ua.kpi.batterystorage.domain.logic

/**
 * Завдання 2. Розрахунок енергетичних параметрів накопичувача.
 *
 * Формули:
 *  E_збер = C · SoC / 100                          — енергія, накопичена в батареї
 *  E_дост = C · (SoC − SoC_min) / 100 · η / 100    — енергія, яку можна віддати навантаженню
 *  t_авт  = E_дост / P_нав                         — час автономної роботи
 *  E_доз  = C · (SoC_max − SoC) / 100              — енергія до верхньої межі заряду
 *  t_зар  = E_доз / (P_зар · η / 100)              — час заряджання
 *  C-rate = P / C                                  — відносний струм заряду/розряду
 */
data class BatteryCalcInput(
    val capacityKwh: Double,
    val socPercent: Double,
    val loadKw: Double,
    val efficiencyPercent: Double,
    val chargePowerKw: Double,
    val minSocPercent: Double = 0.0,
    val maxSocPercent: Double = 100.0
)

data class BatteryCalcResult(
    val storedEnergyKwh: Double,
    val availableEnergyKwh: Double,
    val autonomyHours: Double,
    val energyToFullKwh: Double,
    val timeToFullHours: Double,
    val dischargeCRate: Double,
    val chargeCRate: Double
)

enum class CalcField { CAPACITY, SOC, LOAD, EFFICIENCY, CHARGE_POWER, MIN_SOC }

object BatteryCalculator {

    fun calculate(input: BatteryCalcInput): BatteryCalcResult {
        val errors = validate(input)
        require(errors.isEmpty()) { errors.values.joinToString() }

        val eff = input.efficiencyPercent / 100.0
        val stored = input.capacityKwh * input.socPercent / 100.0
        val usableSoc = (input.socPercent - input.minSocPercent).coerceAtLeast(0.0)
        val available = input.capacityKwh * usableSoc / 100.0 * eff
        val toFullSoc = (input.maxSocPercent - input.socPercent).coerceAtLeast(0.0)
        val energyToFull = input.capacityKwh * toFullSoc / 100.0

        return BatteryCalcResult(
            storedEnergyKwh = stored,
            availableEnergyKwh = available,
            autonomyHours = available / input.loadKw,
            energyToFullKwh = energyToFull,
            timeToFullHours = energyToFull / (input.chargePowerKw * eff),
            dischargeCRate = input.loadKw / input.capacityKwh,
            chargeCRate = input.chargePowerKw / input.capacityKwh
        )
    }

    /** Повертає помилки для кожного некоректного поля (порожня мапа — дані валідні). */
    fun validate(input: BatteryCalcInput): Map<CalcField, String> = buildMap {
        if (input.capacityKwh <= 0 || input.capacityKwh.isNaN()) put(CalcField.CAPACITY, "Ємність має бути > 0")
        if (input.socPercent !in 0.0..100.0) put(CalcField.SOC, "SoC має бути в межах 0–100 %")
        if (input.loadKw <= 0 || input.loadKw.isNaN()) put(CalcField.LOAD, "Навантаження має бути > 0")
        if (input.efficiencyPercent <= 0 || input.efficiencyPercent > 100 || input.efficiencyPercent.isNaN()) {
            put(CalcField.EFFICIENCY, "ККД має бути в межах (0; 100] %")
        }
        if (input.chargePowerKw <= 0 || input.chargePowerKw.isNaN()) put(CalcField.CHARGE_POWER, "Потужність заряду має бути > 0")
        if (input.minSocPercent !in 0.0..100.0) put(CalcField.MIN_SOC, "Резерв має бути в межах 0–100 %")
        else if (input.minSocPercent >= input.maxSocPercent) put(CalcField.MIN_SOC, "Резерв має бути меншим за верхню межу")
    }
}
