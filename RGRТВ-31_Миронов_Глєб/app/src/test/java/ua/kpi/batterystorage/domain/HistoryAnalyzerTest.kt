package ua.kpi.batterystorage.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import ua.kpi.batterystorage.domain.logic.HistoryAnalyzer
import ua.kpi.batterystorage.domain.logic.HistoryStats
import ua.kpi.batterystorage.testutil.SampleData.reading

class HistoryAnalyzerTest {

    private val t0 = 1_000_000_000_000L
    private val fiveMin = 300_000L

    @Test
    fun `constant charging for one hour gives P times t`() {
        val readings = (0..12).map { reading(t0 + it * fiveMin, 50.0, 2.0) }
        val s = HistoryAnalyzer.analyze(readings, 20.0)
        assertEquals(2.0, s.chargedKwh, 1e-9)
        assertEquals(0.0, s.dischargedKwh, 1e-9)
        assertEquals(1.0, s.periodHours, 1e-9)
        assertEquals(0.0, s.energyRatioPercent!!, 1e-9)
        assertNull(HistoryStats.EMPTY.energyRatioPercent)
    }

    @Test
    fun `charge then discharge - balance ratio and cycles`() {
        val charge = (0 until 12).map { reading(t0 + it * fiveMin, 50.0, 3.0) }
        val discharge = (12..24).map { reading(t0 + it * fiveMin, 60.0, -2.0) }
        val s = HistoryAnalyzer.analyze(charge + discharge, 20.0)
        assertEquals(3.0, s.chargedKwh, 1e-9)
        assertEquals(2.0, s.dischargedKwh, 1e-9)
        assertEquals(200.0 / 3.0, s.energyRatioPercent!!, 1e-9)
        assertEquals(0.1, s.equivalentCycles, 1e-9)
    }

    @Test
    fun `communication gaps are not integrated`() {
        val readings = listOf(reading(t0, 50.0, 5.0), reading(t0 + 2 * 3_600_000L, 50.0, 5.0))
        assertEquals(0.0, HistoryAnalyzer.analyze(readings, 20.0).chargedKwh, 1e-9)
    }

    @Test
    fun `statistics of SoC and temperature`() {
        val readings = listOf(
            reading(t0, 20.0, 0.0, temp = 30.0),
            reading(t0 + fiveMin, 40.0, 0.0, temp = 40.0),
            reading(t0 + 2 * fiveMin, 60.0, 0.0, temp = 20.0)
        )
        val s = HistoryAnalyzer.analyze(readings.shuffled(), 20.0)
        assertEquals(20.0, s.minSoc, 1e-9)
        assertEquals(60.0, s.maxSoc, 1e-9)
        assertEquals(40.0, s.avgSoc, 1e-9)
        assertEquals(40.0, s.maxTemperatureC, 1e-9)
        assertEquals(50.0, s.highTemperatureSharePercent, 1e-9)
    }

    @Test
    fun `empty history gives EMPTY stats`() {
        assertEquals(HistoryStats.EMPTY, HistoryAnalyzer.analyze(emptyList(), 20.0))
    }

    @Test
    fun `downsampling keeps size limit and averages buckets`() {
        val readings = (0 until 1000).map { reading(t0 + it * 60_000L, (it % 2) * 100.0, 0.0) }
        val d = HistoryAnalyzer.downsample(readings, 100)
        assertEquals(100, d.size)
        assertEquals(50.0, d.first().socPercent, 1e-9)
        assertEquals(readings.last().timestamp, d.last().timestamp)
    }
}
