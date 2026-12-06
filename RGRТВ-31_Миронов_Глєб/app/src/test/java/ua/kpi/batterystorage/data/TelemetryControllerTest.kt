package ua.kpi.batterystorage.data

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ua.kpi.batterystorage.data.telemetry.SimulatedTelemetryController
import ua.kpi.batterystorage.domain.model.AlarmType
import ua.kpi.batterystorage.domain.model.BatteryConfig
import ua.kpi.batterystorage.domain.model.ControlMode
import ua.kpi.batterystorage.testutil.FakeAlarmRepository
import ua.kpi.batterystorage.testutil.FakeBatteryRepository
import ua.kpi.batterystorage.testutil.SampleData
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class TelemetryControllerTest {

    private val now = SampleData.DAY_START

    private fun TestScope.controller(battery: FakeBatteryRepository, alarms: FakeAlarmRepository) =
        SimulatedTelemetryController(battery, alarms, backgroundScope, tickMillis = 2_000, clock = { now }, random = Random(7), timeZone = SampleData.KYIV)

    @Test
    fun `first start seeds 48 hours of history`() = runTest {
        val battery = FakeBatteryRepository()
        val c = controller(battery, FakeAlarmRepository())
        c.ensureSeeded()
        assertEquals(48 * 12, battery.count())
        assertEquals(now, battery.getLatest()!!.timestamp)
        c.ensureSeeded() // повторно не генерує
        assertEquals(48 * 12, battery.count())
    }

    @Test
    fun `running controller writes one reading per tick and stops on demand`() = runTest {
        val battery = FakeBatteryRepository()
        val c = controller(battery, FakeAlarmRepository())
        c.start()
        runCurrent()
        val afterSeed = battery.count()
        assertTrue(c.control.value.running)
        advanceTimeBy(10_001)
        assertEquals(afterSeed + 5, battery.count())
        assertEquals(now + 6 * 60_000L, c.modelTimeMs.value)

        c.stop()
        assertFalse(c.control.value.running)
        advanceTimeBy(10_000)
        assertEquals(afterSeed + 5, battery.count())
    }

    @Test
    fun `manual control mode and setpoint are applied`() = runTest {
        val battery = FakeBatteryRepository()
        val c = controller(battery, FakeAlarmRepository())
        c.setMode(ControlMode.CHARGE)
        c.setSetpoint(20.0)
        assertEquals(SimulatedTelemetryController.MAX_SETPOINT_KW, c.control.value.setpointKw, 1e-9)
        c.setSetpoint(4.0)
        battery.readings.value = listOf(SampleData.reading(now, 50.0, 0.0))
        c.start()
        advanceTimeBy(2_001)
        assertEquals(4.0, battery.getLatest()!!.powerKw, 1e-9)
        c.stop()
    }

    @Test
    fun `storage error is reported and polling recovers`() = runTest {
        val battery = FakeBatteryRepository()
        battery.readings.value = listOf(SampleData.reading(now, 50.0, 0.0))
        val c = controller(battery, FakeAlarmRepository())
        battery.failOnWrite = true
        c.start()
        advanceTimeBy(4_001)
        assertTrue(c.control.value.running)
        assertEquals("Помилка опитування BMS: disk full", c.control.value.error)

        battery.failOnWrite = false
        advanceTimeBy(2_000)
        assertEquals(null, c.control.value.error)
        assertTrue(battery.count() > 1)
        c.stop()
    }

    @Test
    fun `alarms are registered once until acknowledged`() = runTest {
        val battery = FakeBatteryRepository(BatteryConfig(maxTemperatureC = 26.0))
        battery.readings.value = listOf(SampleData.reading(now, 50.0, 0.0, temp = 30.0))
        val alarms = FakeAlarmRepository()
        val c = controller(battery, alarms)
        c.setMode(ControlMode.DISCHARGE)
        c.setSetpoint(5.0)
        c.start()
        advanceTimeBy(20_001)
        c.stop()
        val over = alarms.alarms.value.filter { it.type == AlarmType.OVER_TEMPERATURE }
        assertEquals(1, over.size)
    }
}
