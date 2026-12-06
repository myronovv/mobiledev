package ua.kpi.batterystorage.domain.logic

import ua.kpi.batterystorage.domain.model.BatteryReading

data class HistoryStats(
    val count: Int,
    val periodHours: Double,
    val chargedKwh: Double,
    val dischargedKwh: Double,
    val minSoc: Double,
    val maxSoc: Double,
    val avgSoc: Double,
    val maxTemperatureC: Double,
    val avgTemperatureC: Double,
    val equivalentCycles: Double,
    /** Частка часу з температурою вище за [HistoryAnalyzer.HIGH_TEMPERATURE_C], %. */
    val highTemperatureSharePercent: Double
) {
    /** Відношення відданої енергії до отриманої, % (null — якщо заряду не було). */
    val energyRatioPercent: Double? get() = if (chargedKwh > 1e-6) dischargedKwh / chargedKwh * 100 else null

    companion object {
        val EMPTY = HistoryStats(0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0)
    }
}

/**
 * Завдання 3. Аналіз журналу телеметрії.
 * Енергія обчислюється чисельним інтегруванням потужності методом лівих прямокутників:
 *   E = Σ P_k · (t_{k+1} − t_k);   розриви довші за [maxGapMs] не враховуються (зв'язок був втрачений).
 */
object HistoryAnalyzer {

    const val HIGH_TEMPERATURE_C = 35.0
    private const val MS_IN_HOUR = 3_600_000.0

    fun analyze(readings: List<BatteryReading>, capacityKwh: Double, maxGapMs: Long = 30 * 60_000L): HistoryStats {
        if (readings.isEmpty()) return HistoryStats.EMPTY
        val sorted = readings.sortedBy { it.timestamp }
        var charged = 0.0
        var discharged = 0.0
        var hotMs = 0L
        var totalMs = 0L
        for (k in 0 until sorted.size - 1) {
            val a = sorted[k]
            val dtMs = sorted[k + 1].timestamp - a.timestamp
            if (dtMs <= 0 || dtMs > maxGapMs) continue
            val energy = a.powerKw * dtMs / MS_IN_HOUR
            if (energy > 0) charged += energy else discharged += -energy
            totalMs += dtMs
            if (a.temperatureC > HIGH_TEMPERATURE_C) hotMs += dtMs
        }
        return HistoryStats(
            count = sorted.size,
            periodHours = (sorted.last().timestamp - sorted.first().timestamp) / MS_IN_HOUR,
            chargedKwh = charged,
            dischargedKwh = discharged,
            minSoc = sorted.minOf { it.socPercent },
            maxSoc = sorted.maxOf { it.socPercent },
            avgSoc = sorted.sumOf { it.socPercent } / sorted.size,
            maxTemperatureC = sorted.maxOf { it.temperatureC },
            avgTemperatureC = sorted.sumOf { it.temperatureC } / sorted.size,
            equivalentCycles = if (capacityKwh > 0) discharged / capacityKwh else 0.0,
            highTemperatureSharePercent = if (totalMs > 0) hotMs * 100.0 / totalMs else 0.0
        )
    }

    /**
     * Проріджування ряду для побудови графіка: ділимо ряд на [maxPoints] кошиків
     * і з кожного беремо середнє — графік лишається плавним і швидко малюється.
     */
    fun downsample(readings: List<BatteryReading>, maxPoints: Int): List<BatteryReading> {
        require(maxPoints > 0)
        if (readings.size <= maxPoints) return readings
        val bucket = readings.size.toDouble() / maxPoints
        return (0 until maxPoints).map { b ->
            val from = (b * bucket).toInt()
            val to = ((b + 1) * bucket).toInt().coerceAtMost(readings.size).coerceAtLeast(from + 1)
            val part = readings.subList(from, to)
            BatteryReading(
                timestamp = part.last().timestamp,
                socPercent = part.sumOf { it.socPercent } / part.size,
                powerKw = part.sumOf { it.powerKw } / part.size,
                voltageV = part.sumOf { it.voltageV } / part.size,
                currentA = part.sumOf { it.currentA } / part.size,
                temperatureC = part.sumOf { it.temperatureC } / part.size
            )
        }
    }
}
