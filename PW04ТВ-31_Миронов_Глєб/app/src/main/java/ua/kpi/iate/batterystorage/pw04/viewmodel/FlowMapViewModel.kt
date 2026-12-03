package ua.kpi.iate.batterystorage.pw04.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import ua.kpi.iate.batterystorage.pw04.data.BatteryStation
import ua.kpi.iate.batterystorage.pw04.data.LiveTelemetryReading
import ua.kpi.iate.batterystorage.pw04.data.StorageFlowDataSource

@OptIn(FlowPreview::class)
class FlowMapViewModel : ViewModel() {
    private val allStations = StorageFlowDataSource.defaultStations()

    private val _stations = MutableStateFlow(allStations)
    val stations: StateFlow<List<BatteryStation>> = _stations.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _typeFilter = MutableStateFlow("Усі")
    val typeFilter: StateFlow<String> = _typeFilter.asStateFlow()

    private val _sortByPowerDesc = MutableStateFlow(true)
    val sortByPowerDesc: StateFlow<Boolean> = _sortByPowerDesc.asStateFlow()

    private val _selectedStationId = MutableStateFlow<String?>(allStations.first().id)
    val selectedStationId: StateFlow<String?> = _selectedStationId.asStateFlow()

    private val _liveTelemetry = MutableStateFlow(LiveTelemetryReading(742.5, 58.2, 26.4, 43.2))
    val liveTelemetry: StateFlow<LiveTelemetryReading> = _liveTelemetry.asStateFlow()

    private val _userLocation = MutableStateFlow(50.4480 to 30.4590)
    val userLocation: StateFlow<Pair<Double, Double>> = _userLocation.asStateFlow()

    private val _statusText = MutableStateFlow("Потік телеметрії активний • Карта синхронізована")
    val statusText: StateFlow<String> = _statusText.asStateFlow()

    init {
        viewModelScope.launch {
            StorageFlowDataSource.telemetryStream().collect { reading ->
                _liveTelemetry.value = reading
            }
        }
        viewModelScope.launch {
            _searchQuery.debounce(150L).collect {
                applyFilterAndSort()
            }
        }
    }

    fun updateSearch(query: String) {
        _searchQuery.value = query
        applyFilterAndSort()
    }

    fun setTypeFilter(type: String) {
        _typeFilter.value = type
        applyFilterAndSort()
    }

    fun togglePowerSort() {
        _sortByPowerDesc.value = !_sortByPowerDesc.value
        applyFilterAndSort()
    }

    fun selectStation(stationId: String) {
        _selectedStationId.value = stationId
        val st = allStations.firstOrNull { it.id == stationId }
        if (st != null) {
            _statusText.value = "Обрано: ${st.name} (${st.powerKw} кВт)"
        }
    }

    fun updateUserLocation(lat: Double, lon: Double) {
        _userLocation.value = lat to lon
        _statusText.value = "GPS оновлено: $lat, $lon"
    }

    fun getStationById(id: String): BatteryStation? = allStations.firstOrNull { it.id == id }

    fun applyFilterAndSort() {
        val q = _searchQuery.value.trim().lowercase()
        val type = _typeFilter.value
        val filtered = allStations.filter { st ->
            val matchesQuery = q.isEmpty() || st.name.lowercase().contains(q)
            val matchesType = type == "Усі" || st.type == type
            matchesQuery && matchesType
        }
        _stations.value = if (_sortByPowerDesc.value) {
            filtered.sortedByDescending { it.powerKw }
        } else {
            filtered.sortedBy { it.powerKw }
        }
    }
}
