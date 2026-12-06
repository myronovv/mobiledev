package ua.kpi.batterystorage.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ua.kpi.batterystorage.domain.logic.BatteryCalcInput
import ua.kpi.batterystorage.domain.logic.BatteryCalculator
import ua.kpi.batterystorage.domain.logic.CalcField

class BatteryCalculatorTest {

    private val base = BatteryCalcInput(capacityKwh = 20.0, socPercent = 75.0, loadKw = 2.0, efficiencyPercent = 90.0, chargePowerKw = 5.0)

    @Test
    fun `control example from practical work - 13_5 kWh and 6_75 h`() {
        // Arrange: C = 20 кВт·год, SoC = 75 %, η = 90 %, P = 2 кВт (контрольний приклад ПР №1)
        // Act
        val r = BatteryCalculator.calculate(base)
        // Assert
        assertEquals(15.0, r.storedEnergyKwh, 1e-9)
        assertEquals(13.5, r.availableEnergyKwh, 1e-9)
        assertEquals(6.75, r.autonomyHours, 1e-9)
    }

    @Test
    fun `reserve SoC reduces available energy`() {
        val r = BatteryCalculator.calculate(base.copy(minSocPercent = 10.0))
        assertEquals(20 * 0.65 * 0.9, r.availableEnergyKwh, 1e-9)
    }

    @Test
    fun `SoC below reserve gives zero available energy`() {
        val r = BatteryCalculator.calculate(base.copy(socPercent = 5.0, minSocPercent = 10.0))
        assertEquals(0.0, r.availableEnergyKwh, 1e-9)
        assertEquals(0.0, r.autonomyHours, 1e-9)
    }

    @Test
    fun `charge time and C-rate`() {
        val r = BatteryCalculator.calculate(base)
        assertEquals(5.0, r.energyToFullKwh, 1e-9)
        assertEquals(5.0 / (5.0 * 0.9), r.timeToFullHours, 1e-9)
        assertEquals(0.1, r.dischargeCRate, 1e-9)
        assertEquals(0.25, r.chargeCRate, 1e-9)
    }

    @Test
    fun `validation reports every invalid field`() {
        val errors = BatteryCalculator.validate(
            BatteryCalcInput(capacityKwh = 0.0, socPercent = 120.0, loadKw = 0.0, efficiencyPercent = 0.0, chargePowerKw = -1.0, minSocPercent = 100.0)
        )
        assertEquals(setOf(CalcField.CAPACITY, CalcField.SOC, CalcField.LOAD, CalcField.EFFICIENCY, CalcField.CHARGE_POWER, CalcField.MIN_SOC), errors.keys)
    }

    @Test
    fun `valid input has no errors`() {
        assertTrue(BatteryCalculator.validate(base).isEmpty())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `zero load is rejected`() {
        BatteryCalculator.calculate(base.copy(loadKw = 0.0))
    }

    @Test
    fun `power formula from guidelines - P = U I cos phi`() {
        val power = 220.0 * 10.0 * 0.95 / 1000
        assertEquals(2.09, power, 0.01)
    }
}
