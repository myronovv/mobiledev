package ua.kpi.iate.batterystorage.pw01

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BatteryStorageCalculatorTest {

    @Test
    fun calculateMetricsComputesExpectedEnergyAndAutonomy() {
        val metrics = BatteryStorageCalculator.calculateMetrics(
            socPercent = 80,
            nominalCapacityKwh = 250.0,
            loadPowerKw = 50.0,
            mode = StorageMode.DISCHARGE
        )
        assertEquals(80, metrics.socPercent)
        assertEquals(200.0, metrics.availableEnergyKwh, 0.01)
        assertEquals(4.0, metrics.autonomyHours, 0.01)
        assertEquals(92.8, metrics.cycleEfficiencyPercent, 0.01)
    }

    @Test
    fun generateNextTelemetryStaysWithinBounds() {
        val metrics = BatteryStorageCalculator.generateNextTelemetry(
            mode = StorageMode.CHARGE,
            nominalCapacityKwh = 250.0
        )
        assertTrue(metrics.socPercent in 18..97)
        assertTrue(metrics.powerKw in 12.0..85.0)
    }

    @Test
    fun validateLoginRejectsEmptyLoginOrShortPassword() {
        assertNotNull(BatteryStorageCalculator.validateLogin("", "1234"))
        assertNotNull(BatteryStorageCalculator.validateLogin("operator", "123"))
        assertNull(BatteryStorageCalculator.validateLogin("operator", "1234"))
    }

    @Test
    fun validateRegistrationChecksEmailAndPasswordMatch() {
        assertNotNull(
            BatteryStorageCalculator.validateRegistration(
                fullName = "Миронов Глєб",
                email = "invalid-email",
                login = "myronov",
                password = "password1",
                confirmPassword = "password1"
            )
        )
        assertNotNull(
            BatteryStorageCalculator.validateRegistration(
                fullName = "Миронов Глєб",
                email = "operator@kpi.ua",
                login = "myronov",
                password = "password1",
                confirmPassword = "password2"
            )
        )
        assertNull(
            BatteryStorageCalculator.validateRegistration(
                fullName = "Миронов Глєб",
                email = "operator@kpi.ua",
                login = "myronov",
                password = "password1",
                confirmPassword = "password1"
            )
        )
    }
}
