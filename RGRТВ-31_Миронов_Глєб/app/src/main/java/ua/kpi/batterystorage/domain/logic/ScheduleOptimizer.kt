package ua.kpi.batterystorage.domain.logic

import ua.kpi.batterystorage.domain.model.BatteryConfig
import ua.kpi.batterystorage.domain.model.HourPrice
import kotlin.math.floor
import kotlin.math.roundToInt

enum class ScheduleAction(val title: String) { CHARGE("Заряд"), DISCHARGE("Розряд"), IDLE("Очікування") }

data class ScheduleSlot(
    val startEpochMs: Long,
    val priceEurMwh: Double,
    val action: ScheduleAction,
    /** Енергія з мережі (> 0) або в мережу (< 0) протягом години, кВт·год. */
    val gridEnergyKwh: Double,
    val socStartPercent: Double,
    val socEndPercent: Double
)

data class ScheduleResult(
    val slots: List<ScheduleSlot>,
    val profitEur: Double,
    val chargedFromGridKwh: Double,
    val dischargedToGridKwh: Double,
    val equivalentCycles: Double
) {
    val isEmpty: Boolean get() = slots.isEmpty()
}

/**
 * Завдання 4. Оптимізація погодинного графіка заряду/розряду за ринковими цінами.
 *
 * Метод — динамічне програмування за дискретизованим рівнем енергії в батареї.
 *  Стан: рівень енергії E_i = E_min + i·Δ, i = 0..N.
 *  Рішення на годині h: перейти з рівня i на рівень j (|j − i| обмежено потужністю).
 *  Винагорода: виручка від продажу − витрати на купівлю − вартість деградації.
 *  Умова на кінці горизонту: енергія не менша за початкову (батарею не «спустошуємо» заради прибутку).
 * Складність O(H · N · K), де H — кількість годин, K — максимальний крок зміни рівня.
 */
class ScheduleOptimizer(private val stepKwh: Double = 0.25) {

    init {
        require(stepKwh > 0) { "Крок дискретизації має бути > 0" }
    }

    fun optimize(prices: List<HourPrice>, config: BatteryConfig, initialSocPercent: Double): ScheduleResult {
        require(config.validate().isEmpty()) { "Некоректна конфігурація батареї" }
        if (prices.isEmpty()) return ScheduleResult(emptyList(), 0.0, 0.0, 0.0, 0.0)

        val eta = config.oneWayEfficiency
        val minE = config.capacityKwh * config.minSocPercent / 100.0
        val maxE = config.capacityKwh * config.maxSocPercent / 100.0
        val levels = floor((maxE - minE) / stepKwh + 1e-9).toInt().coerceAtLeast(1)
        val startE = config.capacityKwh * initialSocPercent / 100.0
        val i0 = ((startE - minE) / stepKwh).roundToInt().coerceIn(0, levels)

        // Максимальна зміна рівня за годину (у кроках) з урахуванням ККД.
        val maxUp = floor(config.maxChargeKw * eta / stepKwh + 1e-9).toInt()
        val maxDown = floor(config.maxDischargeKw / eta / stepKwh + 1e-9).toInt()

        val hours = prices.size
        val negInf = Double.NEGATIVE_INFINITY
        // value[h][i] — максимальний прибуток від години h до кінця, якщо на початку години рівень i.
        val value = Array(hours + 1) { DoubleArray(levels + 1) { negInf } }
        val choice = Array(hours) { IntArray(levels + 1) }
        for (i in 0..levels) value[hours][i] = if (i >= i0) 0.0 else negInf

        for (h in hours - 1 downTo 0) {
            val priceEurKwh = prices[h].priceEurMwh / 1000.0
            for (i in 0..levels) {
                var best = negInf
                var bestJ = i
                // Спочатку розглядаємо очікування, щоб за рівного прибутку не «смикати» батарею.
                val candidates = sequence {
                    yield(i)
                    for (j in (i - maxDown).coerceAtLeast(0)..(i + maxUp).coerceAtMost(levels)) if (j != i) yield(j)
                }
                for (j in candidates) {
                    val future = value[h + 1][j]
                    if (future == negInf) continue
                    val reward = transitionReward(j - i, priceEurKwh, eta, config.degradationCostEurPerKwh)
                    val total = reward + future
                    if (total > best + 1e-9) {
                        best = total
                        bestJ = j
                    }
                }
                value[h][i] = best
                choice[h][i] = bestJ
            }
        }

        // Відновлення оптимальної траєкторії.
        val slots = ArrayList<ScheduleSlot>(hours)
        var level = i0
        var profit = 0.0
        var charged = 0.0
        var discharged = 0.0
        var storageOut = 0.0
        for (h in 0 until hours) {
            val next = choice[h][level]
            val delta = (next - level) * stepKwh
            val grid = when {
                delta > 0 -> delta / eta
                delta < 0 -> delta * eta
                else -> 0.0
            }
            profit += transitionReward(next - level, prices[h].priceEurMwh / 1000.0, eta, config.degradationCostEurPerKwh)
            if (grid > 0) charged += grid else discharged += -grid
            if (delta < 0) storageOut += -delta
            slots += ScheduleSlot(
                startEpochMs = prices[h].startEpochMs,
                priceEurMwh = prices[h].priceEurMwh,
                action = when {
                    delta > 0 -> ScheduleAction.CHARGE
                    delta < 0 -> ScheduleAction.DISCHARGE
                    else -> ScheduleAction.IDLE
                },
                gridEnergyKwh = grid,
                socStartPercent = (minE + level * stepKwh) / config.capacityKwh * 100.0,
                socEndPercent = (minE + next * stepKwh) / config.capacityKwh * 100.0
            )
            level = next
        }
        return ScheduleResult(slots, profit, charged, discharged, storageOut / config.capacityKwh)
    }

    /** Прибуток (€) від зміни рівня на [steps] кроків за ціни [priceEurKwh]. */
    private fun transitionReward(steps: Int, priceEurKwh: Double, eta: Double, degradation: Double): Double {
        if (steps == 0) return 0.0
        val deltaStorage = steps * stepKwh
        return if (deltaStorage > 0) {
            val bought = deltaStorage / eta
            -bought * priceEurKwh - degradation * deltaStorage
        } else {
            val sold = -deltaStorage * eta
            sold * priceEurKwh - degradation * (-deltaStorage)
        }
    }
}
