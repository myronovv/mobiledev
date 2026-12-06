package ua.kpi.batterystorage.ui

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import ua.kpi.batterystorage.domain.logic.CalcField
import ua.kpi.batterystorage.domain.model.Alarm
import ua.kpi.batterystorage.domain.model.AlarmType
import ua.kpi.batterystorage.domain.model.ControlMode
import ua.kpi.batterystorage.domain.model.PriceSeries
import ua.kpi.batterystorage.domain.model.PriceSource
import ua.kpi.batterystorage.domain.model.Severity
import ua.kpi.batterystorage.testutil.FakeAlarmRepository
import ua.kpi.batterystorage.testutil.FakeBatteryRepository
import ua.kpi.batterystorage.testutil.FakeTariffRepository
import ua.kpi.batterystorage.testutil.FakeTelemetryController
import ua.kpi.batterystorage.testutil.MainDispatcherRule
import ua.kpi.batterystorage.testutil.SampleData
import ua.kpi.batterystorage.ui.alarms.AlarmsViewModel
import ua.kpi.batterystorage.ui.calculator.CalculatorViewModel
import ua.kpi.batterystorage.ui.history.HistoryPeriod
import ua.kpi.batterystorage.ui.history.HistoryViewModel
import ua.kpi.batterystorage.ui.monitor.MonitorViewModel
import ua.kpi.batterystorage.ui.schedule.ScheduleViewModel
import ua.kpi.batterystorage.ui.settings.SettingField
import ua.kpi.batterystorage.ui.settings.SettingsViewModel

/** Тести ViewModel з фейковими репозиторіями (інтеграція шарів презентації та домену). */
@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    @Test
    fun `monitor - state follows latest reading and alarms`() = runTest {
        val battery = FakeBatteryRepository()
        val alarms = FakeAlarmRepository()
        val telemetry = FakeTelemetryController()
        val vm = MonitorViewModel(telemetry, battery, alarms)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        battery.addReading(SampleData.reading(1, 40.0, 2.0))
        battery.addReading(SampleData.reading(2, 41.0, 2.0))
        alarms.add(Alarm(timestamp = 2, type = AlarmType.SOC_LOW, severity = Severity.WARNING, message = "", value = 0.0))

        val s = vm.uiState.value
        assertEquals(41.0, s.reading!!.socPercent, 1e-9)
        assertEquals(2, s.recent.size)
        assertEquals(1, s.activeAlarms)
    }

    @Test
    fun `monitor - control commands are forwarded to telemetry`() = runTest {
        val telemetry = FakeTelemetryController()
        val vm = MonitorViewModel(telemetry, FakeBatteryRepository(), FakeAlarmRepository())
        vm.onModeSelected(ControlMode.DISCHARGE)
        vm.onSetpointChanged(4.5)
        vm.onToggleRunning()
        assertEquals(ControlMode.DISCHARGE, telemetry.control.value.mode)
        assertEquals(4.5, telemetry.control.value.setpointKw, 1e-9)
        assertTrue(telemetry.control.value.running)
        vm.onToggleRunning()
        assertFalse(telemetry.control.value.running)
    }

    @Test
    fun `calculator - prefilled from battery and computes result`() = runTest {
        val battery = FakeBatteryRepository()
        battery.addReading(SampleData.reading(1, 75.0, 0.0))
        val vm = CalculatorViewModel(battery)
        assertEquals("20,0", vm.uiState.value.fields[CalcField.CAPACITY])
        assertEquals("75", vm.uiState.value.fields[CalcField.SOC])
        vm.onFieldChanged(CalcField.MIN_SOC, "0")
        vm.onFieldChanged(CalcField.EFFICIENCY, "90")
        vm.calculate()
        assertEquals(13.5, vm.uiState.value.result!!.availableEnergyKwh, 1e-9)
    }

    @Test
    fun `calculator - not a number and out of range errors`() = runTest {
        val vm = CalculatorViewModel(FakeBatteryRepository())
        vm.onFieldChanged(CalcField.LOAD, "abc")
        vm.calculate()
        assertEquals("Введіть число", vm.uiState.value.errors[CalcField.LOAD])
        assertNull(vm.uiState.value.result)

        vm.onFieldChanged(CalcField.LOAD, "2.5")
        vm.onFieldChanged(CalcField.SOC, "150")
        vm.calculate()
        assertTrue(vm.uiState.value.errors.containsKey(CalcField.SOC))
        assertFalse(vm.uiState.value.errors.containsKey(CalcField.LOAD))
    }

    @Test
    fun `schedule - loads prices and optimizes, zone switch reloads`() = runTest {
        val battery = FakeBatteryRepository()
        battery.addReading(SampleData.reading(1, 50.0, 0.0))
        val tariffs = FakeTariffRepository(PriceSeries("PL", SampleData.typicalPrices(), PriceSource.NETWORK))
        val vm = ScheduleViewModel(tariffs, battery, clock = { SampleData.DAY_START }, computeDispatcher = mainRule.dispatcher)

        val s = vm.uiState.value
        assertFalse(s.loading)
        assertEquals(24, s.result!!.slots.size)
        assertTrue(s.result!!.profitEur > 0)
        assertEquals(50.0, s.initialSoc!!, 1e-9)

        vm.onZoneSelected("HU")
        assertEquals("HU", tariffs.lastZone)
        assertEquals("HU", vm.uiState.value.series!!.zone)
        assertEquals(2, tariffs.calls)
    }

    @Test
    fun `history - period filter and statistics`() = runTest {
        val battery = FakeBatteryRepository()
        battery.addReadings(SampleData.simulatedDay(hours = 48))
        val vm = HistoryViewModel(battery, computeDispatcher = mainRule.dispatcher)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        val day = vm.uiState.value
        assertEquals(HistoryPeriod.H24, day.period)
        assertEquals(HistoryViewModel.MAX_POINTS, day.points.size)
        assertTrue(day.stats.chargedKwh > 0 && day.stats.dischargedKwh > 0)

        vm.onPeriodSelected(HistoryPeriod.H6)
        val six = vm.uiState.value
        assertTrue(six.stats.count < day.stats.count)
        assertEquals(6.0, six.stats.periodHours, 0.1)

        vm.clearHistory()
        assertTrue(vm.uiState.value.points.isEmpty())
    }

    @Test
    fun `alarms - acknowledge and health report`() = runTest {
        val battery = FakeBatteryRepository()
        battery.addReadings(SampleData.simulatedDay())
        val alarms = FakeAlarmRepository()
        alarms.add(Alarm(timestamp = 1, type = AlarmType.SOC_LOW, severity = Severity.WARNING, message = "", value = 0.0))
        alarms.add(Alarm(timestamp = 2, type = AlarmType.OVER_POWER, severity = Severity.WARNING, message = "", value = 0.0))
        val vm = AlarmsViewModel(alarms, battery, computeDispatcher = mainRule.dispatcher)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        assertEquals(2, vm.uiState.value.activeCount)
        assertNotNull(vm.uiState.value.health)
        assertTrue(vm.uiState.value.health!!.sohPercent in 95.0..100.0)

        vm.acknowledge(1)
        assertEquals(1, vm.uiState.value.visible.size)
        vm.acknowledgeAll()
        assertTrue(vm.uiState.value.visible.isEmpty())
        vm.onToggleShowAcknowledged()
        assertEquals(2, vm.uiState.value.visible.size)
    }

    @Test
    fun `settings - invalid form is not saved, valid form is saved`() = runTest {
        val battery = FakeBatteryRepository()
        val vm = SettingsViewModel(battery)
        vm.onFieldChanged(SettingField.MIN_SOC, "96")
        vm.save()
        assertTrue(vm.uiState.value.errors.isNotEmpty())
        assertEquals(10.0, battery.getConfig().minSocPercent, 1e-9)

        vm.onFieldChanged(SettingField.MIN_SOC, "15")
        vm.onFieldChanged(SettingField.CAPACITY, "30,5")
        vm.save()
        assertTrue(vm.uiState.value.errors.isEmpty())
        assertEquals(30.5, battery.getConfig().capacityKwh, 1e-9)
        assertEquals("Налаштування збережено", vm.uiState.value.message)

        vm.onFieldChanged(SettingField.VOLTAGE, "x")
        assertNull(vm.buildConfig())
    }
}
