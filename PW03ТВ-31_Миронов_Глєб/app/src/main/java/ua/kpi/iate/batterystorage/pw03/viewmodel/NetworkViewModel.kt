package ua.kpi.iate.batterystorage.pw03.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ua.kpi.iate.batterystorage.pw03.data.NetworkRepository
import ua.kpi.iate.batterystorage.pw03.network.NetworkErrorMapper
import ua.kpi.iate.batterystorage.pw03.network.SimulatedNetworkFault
import ua.kpi.iate.batterystorage.pw03.network.StorageNodeDto
import ua.kpi.iate.batterystorage.pw03.network.TariffItemDto

class NetworkViewModel(
    private val repository: NetworkRepository,
    private val onFaultChange: (SimulatedNetworkFault) -> Unit
) : ViewModel() {

    private val _nodes = MutableStateFlow<List<StorageNodeDto>>(emptyList())
    val nodes: StateFlow<List<StorageNodeDto>> = _nodes.asStateFlow()

    private val _tariffs = MutableStateFlow<List<TariffItemDto>>(emptyList())
    val tariffs: StateFlow<List<TariffItemDto>> = _tariffs.asStateFlow()

    private val _sortBySocDesc = MutableStateFlow(true)
    val sortBySocDesc: StateFlow<Boolean> = _sortBySocDesc.asStateFlow()

    private val _filterChemistry = MutableStateFlow("Усі")
    val filterChemistry: StateFlow<String> = _filterChemistry.asStateFlow()

    private val _tokenState = MutableStateFlow("Токен відсутній")
    val tokenState: StateFlow<String> = _tokenState.asStateFlow()

    private val _statusMessage = MutableStateFlow("Готово до завантаження даних API")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    private val _errorLog = MutableStateFlow<List<String>>(emptyList())
    val errorLog: StateFlow<List<String>> = _errorLog.asStateFlow()

    private var allNodes: List<StorageNodeDto> = emptyList()

    fun setSimulatedFault(fault: SimulatedNetworkFault) {
        onFaultChange(fault)
        _statusMessage.value = "Режим імітації: ${fault.name}"
    }

    fun login(login: String, password: String) {
        if (login.isBlank() || password.isBlank()) {
            appendError("Помилка входу: логін і пароль обов'язкові")
            return
        }
        viewModelScope.launch {
            try {
                val token = repository.login(login, password)
                _tokenState.value = "Токен активний (${token.take(18)}...)"
                _statusMessage.value = "Авторизацію виконано успішно"
            } catch (t: Throwable) {
                appendError(NetworkErrorMapper.map(t))
            }
        }
    }

    fun expireToken() {
        repository.forceExpireToken()
        _tokenState.value = "Токен протермінований"
        _statusMessage.value = "Токен позначено як протермінований"
    }

    fun loadDashboard(forceRefresh: Boolean) {
        viewModelScope.launch {
            try {
                val payload = repository.loadDashboard(forceRefresh)
                allNodes = payload.nodes
                _tariffs.value = payload.tariffs
                applyFilterAndSort()
                val src = if (payload.fromCache) "кеш" else "REST API"
                _statusMessage.value = "${payload.clusterName} завантажено ($src)"
            } catch (t: Throwable) {
                appendError(NetworkErrorMapper.map(t))
            }
        }
    }

    fun callSecureEndpoint() {
        viewModelScope.launch {
            try {
                val secure = repository.fetchSecureDispatch()
                _statusMessage.value = "Захищений запит OK: ${secure.dispatchCommandId}, ${secure.targetPowerKw} кВт"
            } catch (t: Throwable) {
                appendError(NetworkErrorMapper.map(t))
            }
        }
    }

    fun toggleSort() {
        _sortBySocDesc.value = !_sortBySocDesc.value
        applyFilterAndSort()
    }

    fun setChemistryFilter(chemistry: String) {
        _filterChemistry.value = chemistry
        applyFilterAndSort()
    }

    private fun applyFilterAndSort() {
        val chem = _filterChemistry.value
        val filtered = if (chem == "Усі") allNodes else allNodes.filter { it.chemistry == chem }
        _nodes.value = if (_sortBySocDesc.value) {
            filtered.sortedByDescending { it.telemetry.socPercent }
        } else {
            filtered.sortedBy { it.telemetry.socPercent }
        }
    }

    private fun appendError(message: String) {
        _statusMessage.value = message
        _errorLog.value = (listOf(message) + _errorLog.value).take(5)
    }
}
