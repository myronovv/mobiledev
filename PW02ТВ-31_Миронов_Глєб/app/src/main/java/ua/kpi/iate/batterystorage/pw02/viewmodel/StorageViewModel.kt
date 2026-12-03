package ua.kpi.iate.batterystorage.pw02.viewmodel

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import ua.kpi.iate.batterystorage.pw02.data.BatteryUnitEntity
import ua.kpi.iate.batterystorage.pw02.data.StorageRepository
import kotlin.math.roundToInt

data class FleetSummary(
    val totalUnits: Int = 0,
    val totalCapacityKwh: Double = 0.0,
    val totalPowerKw: Double = 0.0,
    val averageSocPercent: Int = 0,
    val estimatedReserveHours: Double = 0.0
)

class StorageViewModel(private val repository: StorageRepository) : ViewModel() {
    private val _units = MutableStateFlow<List<BatteryUnitEntity>>(emptyList())
    val units: StateFlow<List<BatteryUnitEntity>> = _units.asStateFlow()

    private val _summary = MutableStateFlow(FleetSummary())
    val summary: StateFlow<FleetSummary> = _summary.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _statusMessage = MutableStateFlow("Система готова до роботи")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    init {
        refreshUnits()
    }

    fun refreshUnits(preferRemote: Boolean = false) {
        val (loaded, info) = repository.getUnits(preferRemote)
        _units.value = loaded
        recalculateSummary(loaded)
        _statusMessage.value = info
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        val filtered = repository.searchUnits(query)
        _units.value = filtered
        recalculateSummary(filtered)
        _statusMessage.value = if (query.isBlank()) {
            "Показано всі модулі (${filtered.size})"
        } else {
            "Знайдено за запитом «$query»: ${filtered.size}"
        }
    }

    fun validateAndSaveUnit(
        existingId: Int,
        name: String,
        email: String,
        pinCode: String,
        capacityText: String,
        powerText: String,
        socText: String
    ): String? {
        if (name.trim().length < 3) return "Помилка: назва модуля має містити від 3 символів"
        if (!email.contains("@") || !email.contains(".")) return "Помилка: некоректний формат email"
        if (pinCode.length < 6) return "Помилка: пароль доступу має містити від 6 символів"
        val capacity = capacityText.toDoubleOrNull()
        if (capacity == null || capacity <= 0.0) return "Помилка: ємність має бути додатним числом"
        val power = powerText.toDoubleOrNull()
        if (power == null || power <= 0.0) return "Помилка: потужність має бути додатним числом"
        val soc = socText.toIntOrNull()
        if (soc == null || soc !in 0..100) return "Помилка: SoC має бути в межах 0..100 %"

        val entity = BatteryUnitEntity(
            name.trim(),
            email.trim(),
            capacity,
            power,
            soc
        ).apply { id = existingId }

        repository.saveUnit(entity)
        refreshUnits()
        _statusMessage.value = if (existingId == 0) {
            "Додано новий модуль: ${entity.name}"
        } else {
            "Оновлено модуль: ${entity.name}"
        }
        return null
    }

    fun deleteUnit(unit: BatteryUnitEntity) {
        repository.deleteUnit(unit)
        refreshUnits()
        _statusMessage.value = "Видалено модуль: ${unit.name}"
    }

    fun findUnitById(id: Int): BatteryUnitEntity? {
        return _units.value.firstOrNull { it.id == id }
    }

    private fun recalculateSummary(list: List<BatteryUnitEntity>) {
        if (list.isEmpty()) {
            _summary.value = FleetSummary()
            return
        }
        val cap = list.sumOf { it.capacityKwh }
        val pwr = list.sumOf { it.powerKw }
        val avgSoc = list.map { it.socPercent }.average().roundToInt()
        val storedEnergy = list.sumOf { it.capacityKwh * it.socPercent / 100.0 }
        val reserve = if (pwr > 0.0) (storedEnergy / pwr * 10.0).roundToInt() / 10.0 else 0.0
        _summary.value = FleetSummary(
            totalUnits = list.size,
            totalCapacityKwh = (cap * 10.0).roundToInt() / 10.0,
            totalPowerKw = (pwr * 10.0).roundToInt() / 10.0,
            averageSocPercent = avgSoc,
            estimatedReserveHours = reserve
        )
    }
}
