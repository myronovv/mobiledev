package ua.kpi.batterystorage.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ua.kpi.batterystorage.domain.model.BatteryConfig
import ua.kpi.batterystorage.domain.repository.BatteryRepository
import ua.kpi.batterystorage.util.Fmt

/** Поля форми налаштувань (рядки — бо користувач може ввести будь-що). */
enum class SettingField(val label: String) {
    CAPACITY("Ємність, кВт·год"),
    VOLTAGE("Номінальна напруга, В"),
    MAX_CHARGE("Макс. потужність заряду, кВт"),
    MAX_DISCHARGE("Макс. потужність розряду, кВт"),
    EFFICIENCY("ККД циклу, %"),
    MIN_SOC("Мінімальний SoC, %"),
    MAX_SOC("Максимальний SoC, %"),
    MAX_TEMP("Макс. температура, °C"),
    CYCLE_LIFE("Ресурс, циклів"),
    INITIAL_CYCLES("Відпрацьовано циклів до моніторингу"),
    DEGRADATION("Вартість деградації, €/кВт·год")
}

data class SettingsUiState(
    val name: String = "",
    val fields: Map<SettingField, String> = emptyMap(),
    val errors: List<String> = emptyList(),
    val message: String? = null
)

class SettingsViewModel(private val batteryRepository: BatteryRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch { fill(batteryRepository.getConfig()) }
    }

    private fun fill(c: BatteryConfig, message: String? = null) {
        _uiState.value = SettingsUiState(
            name = c.name,
            fields = mapOf(
                SettingField.CAPACITY to Fmt.num(c.capacityKwh),
                SettingField.VOLTAGE to Fmt.num(c.nominalVoltageV),
                SettingField.MAX_CHARGE to Fmt.num(c.maxChargeKw),
                SettingField.MAX_DISCHARGE to Fmt.num(c.maxDischargeKw),
                SettingField.EFFICIENCY to Fmt.num(c.roundTripEfficiencyPercent),
                SettingField.MIN_SOC to Fmt.num(c.minSocPercent),
                SettingField.MAX_SOC to Fmt.num(c.maxSocPercent),
                SettingField.MAX_TEMP to Fmt.num(c.maxTemperatureC),
                SettingField.CYCLE_LIFE to c.cycleLife.toString(),
                SettingField.INITIAL_CYCLES to Fmt.num(c.cyclesBeforeMonitoring, 0),
                SettingField.DEGRADATION to Fmt.num(c.degradationCostEurPerKwh, 3)
            ),
            message = message
        )
    }

    fun onNameChanged(name: String) = _uiState.update { it.copy(name = name, message = null) }

    fun onFieldChanged(field: SettingField, value: String) =
        _uiState.update { it.copy(fields = it.fields + (field to value), message = null) }

    /** Перетворює форму на [BatteryConfig]; повертає null і заповнює errors, якщо дані некоректні. */
    fun buildConfig(): BatteryConfig? {
        val s = _uiState.value
        val parsed = SettingField.entries.associateWith { Fmt.parse(s.fields[it].orEmpty()) }
        val notNumbers = parsed.filterValues { it == null }.keys.map { "${it.label}: введіть число" }
        if (notNumbers.isNotEmpty()) {
            _uiState.update { it.copy(errors = notNumbers) }
            return null
        }
        fun v(f: SettingField) = parsed.getValue(f)!!
        val config = BatteryConfig(
            name = s.name.trim(),
            capacityKwh = v(SettingField.CAPACITY),
            nominalVoltageV = v(SettingField.VOLTAGE),
            maxChargeKw = v(SettingField.MAX_CHARGE),
            maxDischargeKw = v(SettingField.MAX_DISCHARGE),
            roundTripEfficiencyPercent = v(SettingField.EFFICIENCY),
            minSocPercent = v(SettingField.MIN_SOC),
            maxSocPercent = v(SettingField.MAX_SOC),
            maxTemperatureC = v(SettingField.MAX_TEMP),
            cycleLife = v(SettingField.CYCLE_LIFE).toInt(),
            cyclesBeforeMonitoring = v(SettingField.INITIAL_CYCLES),
            degradationCostEurPerKwh = v(SettingField.DEGRADATION)
        )
        val errors = config.validate()
        _uiState.update { it.copy(errors = errors) }
        return config.takeIf { errors.isEmpty() }
    }

    fun save() {
        val config = buildConfig() ?: return
        viewModelScope.launch {
            batteryRepository.saveConfig(config)
            _uiState.update { it.copy(message = "Налаштування збережено") }
        }
    }

    fun resetDefaults() = fill(BatteryConfig(), "Відновлено типові значення — натисніть «Зберегти»")
}
