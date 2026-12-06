package ua.kpi.batterystorage.ui

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import ua.kpi.batterystorage.domain.model.Alarm
import ua.kpi.batterystorage.domain.model.AlarmType
import ua.kpi.batterystorage.domain.model.ControlMode
import ua.kpi.batterystorage.domain.model.Severity
import ua.kpi.batterystorage.domain.repository.ControlState
import ua.kpi.batterystorage.testutil.FakeBatteryRepository
import ua.kpi.batterystorage.testutil.SampleData
import ua.kpi.batterystorage.ui.alarms.AlarmsContent
import ua.kpi.batterystorage.ui.alarms.AlarmsUiState
import ua.kpi.batterystorage.ui.calculator.CalculatorScreen
import ua.kpi.batterystorage.ui.calculator.CalculatorViewModel
import ua.kpi.batterystorage.ui.monitor.MonitorContent
import ua.kpi.batterystorage.ui.monitor.MonitorUiState
import ua.kpi.batterystorage.ui.navigation.AppScaffold
import ua.kpi.batterystorage.ui.navigation.Screen
import ua.kpi.batterystorage.ui.theme.BatteryStorageTheme

/** UI-тести Jetpack Compose (виконуються на JVM через Robolectric). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w411dp-h1400dp")
class ComposeUiTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun monitor_displaysReadingAndForwardsModeClick() {
        var selected: ControlMode? = null
        compose.setContent {
            BatteryStorageTheme {
                MonitorContent(
                    state = MonitorUiState(reading = SampleData.reading(SampleData.DAY_START, 64.0, 3.2), control = ControlState(true, ControlMode.CHARGE, 3.0)),
                    onModeSelected = { selected = it }, onSetpointChanged = {}, onToggleRunning = {}, onOpenAlarms = {}
                )
            }
        }
        compose.onNodeWithText("Заряджання").assertIsDisplayed()
        compose.onNodeWithText("+3,20").assertIsDisplayed()
        compose.onNodeWithTag("setpoint_slider").assertExists()
        compose.onNodeWithTag("mode_DISCHARGE").performClick()
        assertEquals(ControlMode.DISCHARGE, selected)
    }

    @Test
    fun monitor_showsAlarmBanner() {
        var opened = false
        compose.setContent {
            BatteryStorageTheme {
                MonitorContent(MonitorUiState(activeAlarms = 3), {}, {}, {}, { opened = true })
            }
        }
        compose.onNodeWithText("Непідтверджених тривог: 3").assertIsDisplayed().performClick()
        assertEquals(true, opened)
    }

    @Test
    fun calculator_validatesInputAndShowsResult() {
        val vm = CalculatorViewModel(FakeBatteryRepository())
        compose.setContent { BatteryStorageTheme { CalculatorScreen(vm) } }
        compose.waitForIdle()

        compose.onNodeWithTag("field_LOAD").performTextReplacement("abc")
        compose.onNodeWithTag("calculate").performClick()
        compose.onNodeWithText("Введіть число").assertIsDisplayed()

        compose.onNodeWithTag("field_LOAD").performTextReplacement("2")
        compose.onNodeWithTag("calculate").performClick()
        compose.onNodeWithTag("calc_result").assertIsDisplayed()
        compose.onNodeWithText("Час автономної роботи").assertIsDisplayed()
    }

    @Test
    fun alarms_emptyStateAndAcknowledge() {
        var acked = -1L
        val alarm = Alarm(7, SampleData.DAY_START, AlarmType.OVER_TEMPERATURE, Severity.CRITICAL, "Температура 46 °C", 46.0)
        compose.setContent {
            BatteryStorageTheme { AlarmsContent(AlarmsUiState(alarms = listOf(alarm)), {}, { acked = it }, {}) }
        }
        compose.onNodeWithText("Перегрів").assertIsDisplayed()
        compose.onNodeWithText("Аварія", substring = true).assertIsDisplayed()
        compose.onNodeWithText("OK").performClick()
        assertEquals(7L, acked)
    }

    @Test
    fun alarms_noActiveAlarmsMessage() {
        compose.setContent { BatteryStorageTheme { AlarmsContent(AlarmsUiState(), {}, {}, {}) } }
        compose.onNodeWithTag("no_alarms").assertIsDisplayed()
    }

    @Test
    fun scaffold_tabClickAndBadge() {
        var tab: Screen? = null
        compose.setContent {
            BatteryStorageTheme { AppScaffold(Screen.Monitor, 2, { tab = it }, {}, {}) {} }
        }
        compose.onNodeWithText("Моніторинг BESS").assertIsDisplayed()
        compose.onNodeWithText("2", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("tab_schedule").performClick()
        assertEquals(Screen.Schedule, tab)
    }
}
