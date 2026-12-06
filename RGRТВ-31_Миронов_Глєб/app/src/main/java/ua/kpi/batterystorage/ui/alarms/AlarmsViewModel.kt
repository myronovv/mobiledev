package ua.kpi.batterystorage.ui.alarms

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ua.kpi.batterystorage.domain.logic.HealthEstimator
import ua.kpi.batterystorage.domain.logic.HealthReport
import ua.kpi.batterystorage.domain.logic.HistoryAnalyzer
import ua.kpi.batterystorage.domain.model.Alarm
import ua.kpi.batterystorage.domain.repository.AlarmRepository
import ua.kpi.batterystorage.domain.repository.BatteryRepository

data class AlarmsUiState(
    val alarms: List<Alarm> = emptyList(),
    val showAcknowledged: Boolean = false,
    val health: HealthReport? = null
) {
    val activeCount: Int get() = alarms.count { !it.acknowledged }
    val visible: List<Alarm> get() = if (showAcknowledged) alarms else alarms.filter { !it.acknowledged }
}

/** Завдання 5. Журнал тривог і оцінка стану здоров'я (SoH) батареї. */
class AlarmsViewModel(
    private val alarmRepository: AlarmRepository,
    batteryRepository: BatteryRepository,
    computeDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    private val showAcknowledged = MutableStateFlow(false)

    private val health = combine(batteryRepository.observeReadingsSince(0), batteryRepository.observeConfig()) { readings, config ->
        val stats = HistoryAnalyzer.analyze(readings, config.capacityKwh)
        HealthEstimator.estimate(stats.equivalentCycles, stats.highTemperatureSharePercent, config)
    }.conflate().flowOn(computeDispatcher)

    val uiState: StateFlow<AlarmsUiState> = combine(alarmRepository.observeAlarms(), showAcknowledged, health) { alarms, show, h ->
        AlarmsUiState(alarms, show, h)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AlarmsUiState())

    fun onToggleShowAcknowledged() {
        showAcknowledged.value = !showAcknowledged.value
    }

    fun acknowledge(id: Long) {
        viewModelScope.launch { alarmRepository.acknowledge(id) }
    }

    fun acknowledgeAll() {
        viewModelScope.launch { alarmRepository.acknowledgeAll() }
    }
}
