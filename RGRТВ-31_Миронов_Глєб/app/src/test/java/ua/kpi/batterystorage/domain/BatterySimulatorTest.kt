package ua.kpi.batterystorage.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ua.kpi.batterystorage.domain.logic.BatterySimulator
import ua.kpi.batterystorage.domain.model.BatteryConfig
import ua.kpi.batterystorage.domain.model.ControlMode
import ua.kpi.batterystorage.domain.model.OperatingState
import ua.kpi.batterystorage.testutil.SampleData
import kotlin.random.Random

class BatterySimulatorTest {

    private val config = BatteryConfig()
    private fun sim(soc: Double, temp: Double = 25.0) = BatterySimulator(config, soc, temp, Random(1), SampleData.KYIV)

    @Test
    fun `energy balance while charging`() {
        val s = sim(50.0)
        repeat(12) { s.step(it * 60_000L, 60.0, ControlMode.CHARGE, 5.0) } // 12 хв = 0,2 год
        val expected = 50.0 + 5.0 * 0.2 * config.oneWayEfficiency / 20.0 * 100
        assertEquals(expected, s.socPercent, 1e-9)
    }

    @Test
    fun `BMS stops charging at max SoC`() {
        val s = sim(94.0)
        var last = s.step(0, 60.0, ControlMode.CHARGE, 5.0)
        repeat(60) { last = s.step(it * 60_000L, 60.0, ControlMode.CHARGE, 5.0) }
        assertEquals(config.maxSocPercent, s.socPercent, 1e-9)
        assertEquals(0.0, last.powerKw, 1e-9)
        assertEquals(OperatingState.IDLE, last.state)
    }

    @Test
    fun `BMS stops discharging at min SoC`() {
        val s = sim(12.0)
        repeat(60) { s.step(it * 60_000L, 60.0, ControlMode.DISCHARGE, 5.0) }
        assertEquals(config.minSocPercent, s.socPercent, 1e-9)
    }

    @Test
    fun `heavy load heats the battery, idle cools it down`() {
        val s = sim(90.0)
        repeat(90) { s.step(it * 60_000L, 60.0, ControlMode.DISCHARGE, 8.0) }
        val hot = s.temperatureC
        assertTrue("температура $hot має перевищити 40 °C", hot > 40.0)
        repeat(120) { s.step(it * 60_000L, 60.0, ControlMode.IDLE, 0.0) }
        assertTrue(s.temperatureC < hot && s.temperatureC < 26.0)
    }

    @Test
    fun `open circuit voltage is monotonic and matches LFP table`() {
        assertEquals(16 * 3.29, BatterySimulator.packOpenCircuitVoltage(50.0), 1e-9)
        val curve = (0..100).map { BatterySimulator.packOpenCircuitVoltage(it.toDouble()) }
        assertTrue(curve.zipWithNext().all { (a, b) -> b >= a })
    }

    @Test
    fun `auto profile - night charge and evening discharge`() {
        val s = sim(50.0)
        assertEquals(3.0, s.autoProfileKw(2), 1e-9)
        assertEquals(-3.5, s.autoProfileKw(19), 1e-9)
        assertEquals(0.0, s.autoProfileKw(16), 1e-9)
    }

    @Test
    fun `charging raises terminal voltage above OCV`() {
        val s = sim(50.0)
        val r = s.step(0, 1.0, ControlMode.CHARGE, 5.0)
        assertTrue(r.voltageV > BatterySimulator.packOpenCircuitVoltage(50.0))
        assertTrue(r.currentA > 0)
    }
}
