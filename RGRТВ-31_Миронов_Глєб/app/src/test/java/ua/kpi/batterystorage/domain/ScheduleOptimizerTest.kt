package ua.kpi.batterystorage.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ua.kpi.batterystorage.domain.logic.ScheduleAction
import ua.kpi.batterystorage.domain.logic.ScheduleOptimizer
import ua.kpi.batterystorage.domain.model.BatteryConfig
import ua.kpi.batterystorage.domain.model.HourPrice
import ua.kpi.batterystorage.testutil.SampleData

class ScheduleOptimizerTest {

    private val config = BatteryConfig()
    private val optimizer = ScheduleOptimizer()

    private fun prices(vararg p: Double) = p.mapIndexed { i, v -> HourPrice(SampleData.DAY_START + i * 3_600_000L, v) }

    @Test
    fun `flat prices - battery stays idle`() {
        val r = optimizer.optimize(prices(*DoubleArray(24) { 100.0 }), config, 50.0)
        assertTrue(r.slots.all { it.action == ScheduleAction.IDLE })
        assertEquals(0.0, r.profitEur, 1e-9)
    }

    @Test
    fun `charges when cheap and discharges when expensive`() {
        val r = optimizer.optimize(prices(10.0, 10.0, 300.0, 300.0), config, 50.0)
        assertEquals(ScheduleAction.CHARGE, r.slots[0].action)
        assertEquals(ScheduleAction.DISCHARGE, r.slots[3].action)
        assertTrue("прибуток має бути додатним", r.profitEur > 0)
    }

    @Test
    fun `small spread below efficiency losses is not traded`() {
        // 100 / 0,959 ≈ 104,3 € витрат проти 105 · 0,959 ≈ 100,7 € виручки — збиток, отже очікування.
        val r = optimizer.optimize(prices(100.0, 105.0), config, 50.0)
        assertTrue(r.slots.all { it.action == ScheduleAction.IDLE })
    }

    @Test
    fun `SoC and power limits are respected`() {
        val r = optimizer.optimize(SampleData.typicalPrices(), config, 30.0)
        r.slots.forEach { s ->
            assertTrue(s.socEndPercent >= config.minSocPercent - 1e-6 && s.socEndPercent <= config.maxSocPercent + 1e-6)
            assertTrue(s.gridEnergyKwh <= config.maxChargeKw + 1e-6)
            assertTrue(-s.gridEnergyKwh <= config.maxDischargeKw + 1e-6)
        }
    }

    @Test
    fun `final SoC is not lower than initial`() {
        val r = optimizer.optimize(SampleData.typicalPrices(), config, 40.0)
        assertTrue(r.slots.last().socEndPercent >= 40.0 - 100 * 0.25 / config.capacityKwh)
    }

    @Test
    fun `typical profile gives profit and discharges at evening peak`() {
        val p = SampleData.typicalPrices()
        val r = optimizer.optimize(p, config, 50.0)
        val peakHour = p.indices.maxBy { p[it].priceEurMwh }
        assertTrue(r.profitEur > 0)
        assertEquals(ScheduleAction.DISCHARGE, r.slots[peakHour].action)
        assertTrue(r.chargedFromGridKwh > r.dischargedToGridKwh) // втрати ККД
    }

    @Test
    fun `negative price - charging earns money`() {
        val r = optimizer.optimize(prices(-50.0, 0.0), config, 50.0)
        assertEquals(ScheduleAction.CHARGE, r.slots[0].action)
        assertTrue(r.profitEur > 0)
    }

    @Test
    fun `empty price list gives empty schedule`() {
        assertTrue(optimizer.optimize(emptyList(), config, 50.0).isEmpty)
    }
}
