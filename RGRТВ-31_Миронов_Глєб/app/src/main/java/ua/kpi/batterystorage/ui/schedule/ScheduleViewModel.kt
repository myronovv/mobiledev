package ua.kpi.batterystorage.ui.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ua.kpi.batterystorage.domain.logic.ScheduleOptimizer
import ua.kpi.batterystorage.domain.logic.ScheduleResult
import ua.kpi.batterystorage.domain.model.PriceSeries
import ua.kpi.batterystorage.domain.repository.BatteryRepository
import ua.kpi.batterystorage.domain.repository.TariffRepository

data class ScheduleUiState(
    val zone: String = ScheduleViewModel.ZONES.first(),
    val loading: Boolean = false,
    val series: PriceSeries? = null,
    val result: ScheduleResult? = null,
    val initialSoc: Double? = null,
    val error: String? = null
)

/** Завдання 4. Отримання цін через Retrofit та побудова оптимального графіка заряду/розряду. */
class ScheduleViewModel(
    private val tariffRepository: TariffRepository,
    private val batteryRepository: BatteryRepository,
    private val clock: () -> Long = System::currentTimeMillis,
    private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScheduleUiState())
    val uiState: StateFlow<ScheduleUiState> = _uiState.asStateFlow()

    private val optimizer = ScheduleOptimizer()

    init {
        load(forceRefresh = false)
    }

    fun onZoneSelected(zone: String) {
        if (zone == _uiState.value.zone) return
        _uiState.update { it.copy(zone = zone) }
        load(forceRefresh = false)
    }

    fun load(forceRefresh: Boolean = true) {
        val zone = _uiState.value.zone
        _uiState.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            try {
                val series = tariffRepository.loadPrices(zone, clock(), 24, forceRefresh)
                val config = batteryRepository.getConfig()
                val soc = batteryRepository.getLatest()?.socPercent ?: config.minSocPercent
                val result = withContext(computeDispatcher) { optimizer.optimize(series.prices, config, soc) }
                _uiState.update { it.copy(loading = false, series = series, result = result, initialSoc = soc) }
            } catch (e: IllegalArgumentException) {
                _uiState.update { it.copy(loading = false, error = e.message ?: "Некоректні дані") }
            }
        }
    }

    companion object {
        /** Торгові зони ринку «на добу наперед», сусідні з ОЕС України. */
        val ZONES = listOf("PL", "HU", "SK", "RO", "DE-LU")
    }
}
