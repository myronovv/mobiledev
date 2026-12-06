package ua.kpi.batterystorage.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ua.kpi.batterystorage.domain.logic.AlarmEvaluator
import ua.kpi.batterystorage.domain.logic.HealthEstimator
import ua.kpi.batterystorage.domain.logic.HealthStatus
import ua.kpi.batterystorage.domain.model.AlarmType
import ua.kpi.batterystorage.domain.model.BatteryConfig
import ua.kpi.batterystorage.domain.model.BatteryReading
import ua.kpi.batterystorage.domain.model.Severity

class AlarmEvaluatorTest {

    private val config = BatteryConfig()
    private val evaluator = AlarmEvaluator(config)
    private fun r(soc: Double = 50.0, p: Double = 1.0, v: Double = 52.6, t: Double = 28.0) = BatteryReading(0, soc, p, v, p * 1000 / v, t)

    @Test
    fun `normal reading produces no alarms`() {
        assertTrue(evaluator.evaluate(r()).isEmpty())
    }

    @Test
    fun `low SoC - warning at limit, critical 5 percent below`() {
        assertEquals(Severity.WARNING, evaluator.evaluate(r(soc = 10.0)).single().severity)
        assertEquals(Severity.CRITICAL, evaluator.evaluate(r(soc = 4.0)).single().severity)
        assertEquals(AlarmType.SOC_LOW, evaluator.evaluate(r(soc = 4.0)).single().type)
    }

    @Test
    fun `temperature thresholds`() {
        assertEquals(AlarmType.HIGH_TEMPERATURE, evaluator.evaluate(r(t = 41.0)).single().type)
        val over = evaluator.evaluate(r(t = 46.0)).single()
        assertEquals(AlarmType.OVER_TEMPERATURE, over.type)
        assertEquals(Severity.CRITICAL, over.severity)
        assertEquals(AlarmType.UNDER_TEMPERATURE, evaluator.evaluate(r(t = -2.0)).single().type)
    }

    @Test
    fun `power above BMS limit`() {
        assertEquals(AlarmType.OVER_POWER, evaluator.evaluate(r(p = 6.5)).single().type)
        assertEquals(AlarmType.OVER_POWER, evaluator.evaluate(r(p = -7.0)).single().type)
    }

    @Test
    fun `voltage outside 0_875 - 1_14 of nominal`() {
        assertEquals(AlarmType.VOLTAGE_OUT_OF_RANGE, evaluator.evaluate(r(v = 44.0)).single().type)
        assertEquals(AlarmType.VOLTAGE_OUT_OF_RANGE, evaluator.evaluate(r(v = 59.0)).single().type)
    }

    @Test
    fun `debounce - active alarm types are not repeated`() {
        val candidates = evaluator.evaluate(r(soc = 10.0, t = 46.0))
        assertEquals(2, candidates.size)
        val fresh = AlarmEvaluator.filterNew(candidates, setOf(AlarmType.SOC_LOW))
        assertEquals(listOf(AlarmType.OVER_TEMPERATURE), fresh.map { it.type })
    }
}

class HealthEstimatorTest {

    @Test
    fun `new battery with 350 cycles is in good state`() {
        val h = HealthEstimator.estimate(0.0, 0.0, BatteryConfig())
        assertEquals(100 - 20.0 * 350 / 6000, h.sohPercent, 1e-9)
        assertEquals(HealthStatus.GOOD, h.status)
        assertEquals(6000 * (h.sohPercent - 80) / 20, h.remainingCycles, 1e-6)
    }

    @Test
    fun `full cycle life reaches 80 percent end of life`() {
        val h = HealthEstimator.estimate(6000.0, 0.0, BatteryConfig(cyclesBeforeMonitoring = 0.0))
        assertEquals(80.0, h.sohPercent, 1e-9)
        assertEquals(HealthStatus.FAIR, h.status)
        assertEquals(0.0, h.remainingCycles, 1e-9)
    }

    @Test
    fun `high temperature accelerates ageing`() {
        val cool = HealthEstimator.estimate(100.0, 0.0, BatteryConfig())
        val hot = HealthEstimator.estimate(100.0, 50.0, BatteryConfig())
        assertEquals(1.0, cool.sohPercent - hot.sohPercent, 1e-9)
    }

    @Test
    fun `worn battery is POOR`() {
        assertEquals(HealthStatus.POOR, HealthEstimator.estimate(7000.0, 0.0, BatteryConfig(cyclesBeforeMonitoring = 0.0)).status)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `negative cycles are rejected`() {
        HealthEstimator.estimate(-1.0, 0.0, BatteryConfig())
    }
}
