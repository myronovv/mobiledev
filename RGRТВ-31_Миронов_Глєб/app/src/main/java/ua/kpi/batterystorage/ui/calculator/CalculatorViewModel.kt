package ua.kpi.batterystorage.ui.calculator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ua.kpi.batterystorage.domain.logic.BatteryCalcInput
import ua.kpi.batterystorage.domain.logic.BatteryCalcResult
import ua.kpi.batterystorage.domain.logic.BatteryCalculator
import ua.kpi.batterystorage.domain.logic.CalcField
import ua.kpi.batterystorage.domain.repository.BatteryRepository
import ua.kpi.batterystorage.util.Fmt

data class CalculatorUiState(
    val fields: Map<CalcField, String> = CalcField.entries.associateWith { "" },
    val errors: Map<CalcField, String> = emptyMap(),
    val result: BatteryCalcResult? = null
)

/** Завдання 2. Калькулятор енергетичних параметрів (поля форми → валідація → розрахунок). */
class CalculatorViewModel(private val batteryRepository: BatteryRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(CalculatorUiState())
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch { loadFromBattery() }
    }

    /** Заповнює форму паспортними даними батареї та поточним SoC. */
    suspend fun loadFromBattery() {
        val config = batteryRepository.getConfig()
        val soc = batteryRepository.getLatest()?.socPercent ?: 50.0
        _uiState.value = CalculatorUiState(
            fields = mapOf(
                CalcField.CAPACITY to Fmt.num(config.capacityKwh),
                CalcField.SOC to Fmt.num(soc, 0),
                CalcField.LOAD to "2,0",
                CalcField.EFFICIENCY to Fmt.num(config.roundTripEfficiencyPercent, 0),
                CalcField.CHARGE_POWER to Fmt.num(config.maxChargeKw),
                CalcField.MIN_SOC to Fmt.num(config.minSocPercent, 0)
            )
        )
    }

    fun onFieldChanged(field: CalcField, text: String) = _uiState.update {
        it.copy(fields = it.fields + (field to text), errors = it.errors - field)
    }

    fun calculate() {
        val fields = _uiState.value.fields
        val parsed = fields.mapValues { (_, v) -> Fmt.parse(v) }
        val parseErrors = parsed.filterValues { it == null }.mapValues { "Введіть число" }
        if (parseErrors.isNotEmpty()) {
            _uiState.update { it.copy(errors = parseErrors, result = null) }
            return
        }
        val input = BatteryCalcInput(
            capacityKwh = parsed.getValue(CalcField.CAPACITY)!!,
            socPercent = parsed.getValue(CalcField.SOC)!!,
            loadKw = parsed.getValue(CalcField.LOAD)!!,
            efficiencyPercent = parsed.getValue(CalcField.EFFICIENCY)!!,
            chargePowerKw = parsed.getValue(CalcField.CHARGE_POWER)!!,
            minSocPercent = parsed.getValue(CalcField.MIN_SOC)!!
        )
        val errors = BatteryCalculator.validate(input)
        _uiState.update {
            if (errors.isEmpty()) it.copy(errors = emptyMap(), result = BatteryCalculator.calculate(input))
            else it.copy(errors = errors, result = null)
        }
    }
}
