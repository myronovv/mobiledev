package ua.kpi.batterystorage.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ua.kpi.batterystorage.domain.logic.HistoryAnalyzer
import ua.kpi.batterystorage.domain.logic.HistoryStats
import ua.kpi.batterystorage.domain.model.BatteryReading
import ua.kpi.batterystorage.domain.repository.BatteryRepository

enum class HistoryPeriod(val title: String, val hours: Int) {
    H6("6 год", 6), H24("24 год", 24), H48("48 год", 48), D7("7 діб", 168)
}

data class HistoryUiState(
    val period: HistoryPeriod = HistoryPeriod.H24,
    val points: List<BatteryReading> = emptyList(),
    val stats: HistoryStats = HistoryStats.EMPTY,
    val loading: Boolean = true
)

/** Завдання 3. Журнал телеметрії з Room: вибір періоду, графіки та енергетичний баланс. */
@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModel(
    private val batteryRepository: BatteryRepository,
    computeDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val clock: () -> Long = System::currentTimeMillis
) : ViewModel() {

    private val period = MutableStateFlow(HistoryPeriod.H24)

    private val readings = period.flatMapLatest { p ->
        flow {
            // Відлік періоду — від останнього виміру (модельний час симулятора).
            val anchor = batteryRepository.getLatest()?.timestamp ?: clock()
            emitAll(batteryRepository.observeReadingsSince(anchor - p.hours * 3_600_000L))
        }
    }

    val uiState: StateFlow<HistoryUiState> = combine(period, readings, batteryRepository.observeConfig()) { p, list, config ->
        HistoryUiState(
            period = p,
            points = HistoryAnalyzer.downsample(list, MAX_POINTS),
            stats = HistoryAnalyzer.analyze(list, config.capacityKwh),
            loading = false
        )
    }.conflate().flowOn(computeDispatcher)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState())

    fun onPeriodSelected(p: HistoryPeriod) {
        period.value = p
    }

    fun clearHistory() {
        viewModelScope.launch { batteryRepository.clearHistory() }
    }

    companion object {
        const val MAX_POINTS = 120
    }
}
