package ua.kpi.batterystorage.ui.monitor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.flow.stateIn
import ua.kpi.batterystorage.domain.model.BatteryConfig
import ua.kpi.batterystorage.domain.model.BatteryReading
import ua.kpi.batterystorage.domain.model.ControlMode
import ua.kpi.batterystorage.domain.repository.AlarmRepository
import ua.kpi.batterystorage.domain.repository.BatteryRepository
import ua.kpi.batterystorage.domain.repository.ControlState
import ua.kpi.batterystorage.domain.repository.TelemetryController

data class MonitorUiState(
    val reading: BatteryReading? = null,
    val config: BatteryConfig = BatteryConfig(),
    val control: ControlState = ControlState(),
    val recent: List<BatteryReading> = emptyList(),
    val activeAlarms: Int = 0
)

/** Завдання 1. Моніторинг у реальному часі та керування режимом роботи накопичувача. */
class MonitorViewModel(
    private val telemetry: TelemetryController,
    batteryRepository: BatteryRepository,
    alarmRepository: AlarmRepository
) : ViewModel() {

    /** Ковзне вікно останніх [WINDOW] вимірів для міні-графіка. */
    private val recent = batteryRepository.observeLatest()
        .filterNotNull()
        .distinctUntilChangedBy { it.timestamp }
        .scan(emptyList<BatteryReading>()) { acc, r -> (acc + r).takeLast(WINDOW) }

    val uiState: StateFlow<MonitorUiState> = combine(
        recent,
        batteryRepository.observeConfig(),
        telemetry.control,
        alarmRepository.observeAlarms().map { list -> list.count { !it.acknowledged } }
    ) { window, config, control, alarms ->
        MonitorUiState(window.lastOrNull(), config, control, window, alarms)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MonitorUiState())

    fun onModeSelected(mode: ControlMode) = telemetry.setMode(mode)

    fun onSetpointChanged(kw: Double) = telemetry.setSetpoint(kw)

    fun onToggleRunning() {
        if (telemetry.control.value.running) telemetry.stop() else telemetry.start()
    }

    companion object {
        const val WINDOW = 90
    }
}
