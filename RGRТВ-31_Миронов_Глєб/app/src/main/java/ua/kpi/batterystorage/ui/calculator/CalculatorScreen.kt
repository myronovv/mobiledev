package ua.kpi.batterystorage.ui.calculator

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ua.kpi.batterystorage.domain.logic.CalcField
import ua.kpi.batterystorage.ui.AppViewModelFactory
import ua.kpi.batterystorage.ui.components.NumberField
import ua.kpi.batterystorage.ui.components.SectionTitle
import ua.kpi.batterystorage.ui.components.ValueRow
import ua.kpi.batterystorage.util.Fmt

@Composable
fun CalculatorScreen(viewModel: CalculatorViewModel = viewModel(factory = AppViewModelFactory.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CalculatorContent(state, viewModel::onFieldChanged, viewModel::calculate)
}

private val labels = mapOf(
    CalcField.CAPACITY to "Ємність C, кВт·год",
    CalcField.SOC to "Рівень заряду SoC, %",
    CalcField.LOAD to "Навантаження P, кВт",
    CalcField.EFFICIENCY to "ККД η, %",
    CalcField.CHARGE_POWER to "Потужність заряду, кВт",
    CalcField.MIN_SOC to "Резерв SoC_min, %"
)

@Composable
fun CalculatorContent(
    state: CalculatorUiState,
    onFieldChanged: (CalcField, String) -> Unit,
    onCalculate: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text("Розрахунок доступної енергії, часу автономної роботи та заряджання.", style = MaterialTheme.typography.bodyMedium)
        val pairs = CalcField.entries.chunked(2)
        pairs.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { field ->
                    NumberField(
                        label = labels.getValue(field),
                        value = state.fields[field].orEmpty(),
                        onValueChange = { onFieldChanged(field, it) },
                        error = state.errors[field],
                        modifier = Modifier.weight(1f),
                        tag = "field_${field.name}"
                    )
                }
            }
        }
        Button(onClick = onCalculate, modifier = Modifier.fillMaxWidth().testTag("calculate")) { Text("Обчислити") }

        state.result?.let { res ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).testTag("calc_result")
            ) {
                Column(Modifier.padding(16.dp)) {
                    SectionTitle("Результати")
                    ValueRow("Накопичена енергія", "${Fmt.num(res.storedEnergyKwh, 2)} кВт·год")
                    ValueRow("Доступна енергія (з урахуванням η і резерву)", "${Fmt.num(res.availableEnergyKwh, 2)} кВт·год")
                    ValueRow("Час автономної роботи", Fmt.hours(res.autonomyHours))
                    ValueRow("Енергія до повного заряду", "${Fmt.num(res.energyToFullKwh, 2)} кВт·год")
                    ValueRow("Час до повного заряду", Fmt.hours(res.timeToFullHours))
                    ValueRow("C-rate розряду / заряду", "${Fmt.num(res.dischargeCRate, 2)}C / ${Fmt.num(res.chargeCRate, 2)}C")
                }
            }
            if (res.dischargeCRate > 0.5) {
                Text(
                    "Увага: C-rate понад 0,5C прискорює деградацію LFP-комірок.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
