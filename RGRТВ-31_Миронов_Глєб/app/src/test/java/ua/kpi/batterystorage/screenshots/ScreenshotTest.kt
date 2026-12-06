package ua.kpi.batterystorage.screenshots

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ua.kpi.batterystorage.domain.logic.BatteryCalcInput
import ua.kpi.batterystorage.domain.logic.BatteryCalculator
import ua.kpi.batterystorage.domain.logic.CalcField
import ua.kpi.batterystorage.domain.logic.HealthEstimator
import ua.kpi.batterystorage.domain.logic.HistoryAnalyzer
import ua.kpi.batterystorage.domain.logic.ScheduleOptimizer
import ua.kpi.batterystorage.domain.model.Alarm
import ua.kpi.batterystorage.domain.model.AlarmType
import ua.kpi.batterystorage.domain.model.BatteryConfig
import ua.kpi.batterystorage.domain.model.ControlMode
import ua.kpi.batterystorage.domain.model.PriceSeries
import ua.kpi.batterystorage.domain.model.PriceSource
import ua.kpi.batterystorage.domain.model.Severity
import ua.kpi.batterystorage.domain.repository.ControlState
import ua.kpi.batterystorage.testutil.SampleData
import ua.kpi.batterystorage.ui.alarms.AlarmsContent
import ua.kpi.batterystorage.ui.alarms.AlarmsUiState
import ua.kpi.batterystorage.ui.calculator.CalculatorContent
import ua.kpi.batterystorage.ui.calculator.CalculatorUiState
import ua.kpi.batterystorage.ui.history.HistoryContent
import ua.kpi.batterystorage.ui.history.HistoryPeriod
import ua.kpi.batterystorage.ui.history.HistoryUiState
import ua.kpi.batterystorage.ui.monitor.MonitorContent
import ua.kpi.batterystorage.ui.monitor.MonitorUiState
import ua.kpi.batterystorage.ui.navigation.AppScaffold
import ua.kpi.batterystorage.ui.navigation.Screen
import ua.kpi.batterystorage.ui.schedule.ScheduleContent
import ua.kpi.batterystorage.ui.schedule.ScheduleUiState
import ua.kpi.batterystorage.ui.settings.SettingField
import ua.kpi.batterystorage.ui.settings.SettingsContent
import ua.kpi.batterystorage.ui.settings.SettingsUiState
import ua.kpi.batterystorage.ui.theme.BatteryStorageTheme
import ua.kpi.batterystorage.util.Fmt
import java.util.TimeZone

/**
 * Скріншоти всіх екранів для пояснювальної записки (Roborazzi + Robolectric Native Graphics).
 * Запуск: ./gradlew recordRoborazziDebug → PNG у docs/screenshots.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "w393dp-h851dp-xxhdpi")
class ScreenshotTest {

    private val config = BatteryConfig()
    private val day = run {
        TimeZone.setDefault(SampleData.KYIV)
        SampleData.simulatedDay(config, hours = 48)
    }
    private val alarms = listOf(
        Alarm(1, day[530].timestamp, AlarmType.HIGH_TEMPERATURE, Severity.WARNING, "Температура 41,2 °C наближається до межі", 41.2),
        Alarm(2, day[400].timestamp, AlarmType.SOC_LOW, Severity.WARNING, "SoC 10,0 % ≤ мінімуму 10,0 %", 10.0),
        Alarm(3, day[250].timestamp, AlarmType.OVER_POWER, Severity.WARNING, "Розряд 6,5 кВт > 5,0 кВт", -6.5, acknowledged = true),
        Alarm(4, day[120].timestamp, AlarmType.SOC_HIGH, Severity.INFO, "SoC 95,0 % ≥ межі 95,0 %", 95.0, acknowledged = true)
    )

    private fun shot(name: String, screen: Screen, activeAlarms: Int = 2, content: @Composable () -> Unit) {
        captureRoboImage("../docs/screenshots/$name.png") {
            BatteryStorageTheme(darkTheme = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    AppScaffold(screen, activeAlarms, {}, {}, {}) { padding -> Box(Modifier.padding(padding)) { content() } }
                }
            }
        }
    }

    @Test
    fun monitor() {
        val recent = day.takeLast(90)
        shot("01_monitor", Screen.Monitor) {
            MonitorContent(MonitorUiState(recent.last(), config, ControlState(true, ControlMode.AUTO, 3.0), recent, 2), {}, {}, {}, {})
        }
    }

    @Test
    fun monitorManualCharge() {
        val r = SampleData.reading(day.last().timestamp, 63.4, 4.0, 33.8).copy(voltageV = 53.4, currentA = 74.9)
        shot("02_monitor_manual", Screen.Monitor, activeAlarms = 0) {
            MonitorContent(MonitorUiState(r, config, ControlState(true, ControlMode.CHARGE, 4.0), day.takeLast(60), 0), {}, {}, {}, {})
        }
    }

    @Test
    fun calculator() {
        val input = BatteryCalcInput(20.0, 75.0, 2.0, 90.0, 5.0, 10.0)
        val fields = mapOf(
            CalcField.CAPACITY to "20", CalcField.SOC to "75", CalcField.LOAD to "2",
            CalcField.EFFICIENCY to "90", CalcField.CHARGE_POWER to "5", CalcField.MIN_SOC to "10"
        )
        shot("03_calculator", Screen.Calculator) {
            CalculatorContent(CalculatorUiState(fields, emptyMap(), BatteryCalculator.calculate(input)), { _, _ -> }, {})
        }
    }

    @Test
    fun calculatorErrors() {
        val fields = mapOf(
            CalcField.CAPACITY to "20", CalcField.SOC to "120", CalcField.LOAD to "abc",
            CalcField.EFFICIENCY to "90", CalcField.CHARGE_POWER to "0", CalcField.MIN_SOC to "10"
        )
        val errors = mapOf(CalcField.SOC to "SoC має бути в межах 0–100 %", CalcField.LOAD to "Введіть число", CalcField.CHARGE_POWER to "Потужність заряду має бути > 0")
        shot("04_calculator_errors", Screen.Calculator) { CalculatorContent(CalculatorUiState(fields, errors, null), { _, _ -> }, {}) }
    }

    @Test
    fun history() {
        val last24 = day.takeLast(288)
        shot("05_history", Screen.History) {
            HistoryContent(HistoryUiState(HistoryPeriod.H24, HistoryAnalyzer.downsample(last24, 120), HistoryAnalyzer.analyze(last24, config.capacityKwh), false), {}, {})
        }
    }

    @Test
    fun schedule() {
        val prices = SampleData.typicalPrices()
        val result = ScheduleOptimizer().optimize(prices, config, 45.0)
        shot("06_schedule", Screen.Schedule) {
            ScheduleContent(ScheduleUiState("PL", false, PriceSeries("PL", prices, PriceSource.NETWORK), result, 45.0), {}, {})
        }
    }

    @Test
    fun scheduleOffline() {
        val prices = SampleData.typicalPrices()
        val result = ScheduleOptimizer().optimize(prices, config, 45.0)
        shot("07_schedule_offline", Screen.Schedule) {
            ScheduleContent(
                ScheduleUiState("HU", false, PriceSeries("HU", prices, PriceSource.DEFAULT_PROFILE, "Немає зв'язку з сервером цін (UnknownHostException)"), result, 45.0),
                {}, {}
            )
        }
    }

    @Test
    fun alarms() {
        val stats = HistoryAnalyzer.analyze(day, config.capacityKwh)
        val health = HealthEstimator.estimate(stats.equivalentCycles, stats.highTemperatureSharePercent, config)
        shot("08_alarms", Screen.Alarms) {
            AlarmsContent(AlarmsUiState(alarms, showAcknowledged = true, health = health), {}, {}, {})
        }
    }

    @Test
    fun settings() {
        val c = config
        val fields = mapOf(
            SettingField.CAPACITY to Fmt.num(c.capacityKwh), SettingField.VOLTAGE to Fmt.num(c.nominalVoltageV),
            SettingField.MAX_CHARGE to Fmt.num(c.maxChargeKw), SettingField.MAX_DISCHARGE to Fmt.num(c.maxDischargeKw),
            SettingField.EFFICIENCY to Fmt.num(c.roundTripEfficiencyPercent), SettingField.MIN_SOC to Fmt.num(c.minSocPercent),
            SettingField.MAX_SOC to Fmt.num(c.maxSocPercent), SettingField.MAX_TEMP to Fmt.num(c.maxTemperatureC),
            SettingField.CYCLE_LIFE to c.cycleLife.toString(), SettingField.INITIAL_CYCLES to "350",
            SettingField.DEGRADATION to "0,020"
        )
        shot("09_settings", Screen.Settings, activeAlarms = 0) {
            SettingsContent(SettingsUiState(c.name, fields, emptyList(), "Налаштування збережено"), {}, { _, _ -> }, {}, {})
        }
    }
}
