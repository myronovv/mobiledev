package ua.kpi.batterystorage.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ua.kpi.batterystorage.ui.AppViewModelFactory
import ua.kpi.batterystorage.ui.components.LineChart
import ua.kpi.batterystorage.ui.components.MetricCard
import ua.kpi.batterystorage.ui.components.SectionTitle
import ua.kpi.batterystorage.ui.components.ValueRow
import ua.kpi.batterystorage.ui.theme.EnergyColors
import ua.kpi.batterystorage.util.Fmt

@Composable
fun HistoryScreen(viewModel: HistoryViewModel = viewModel(factory = AppViewModelFactory.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HistoryContent(state, viewModel::onPeriodSelected, viewModel::clearHistory)
}

@Composable
fun HistoryContent(state: HistoryUiState, onPeriodSelected: (HistoryPeriod) -> Unit, onClear: () -> Unit) {
    var confirmClear by remember { mutableStateOf(false) }
    val s = state.stats
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            HistoryPeriod.entries.forEach { p ->
                FilterChip(selected = state.period == p, onClick = { onPeriodSelected(p) }, label = { Text(p.title) }, modifier = Modifier.testTag("period_${p.name}"))
            }
        }
        if (!state.loading && state.points.isEmpty()) {
            Text("За обраний період записів немає.", modifier = Modifier.testTag("history_empty"))
            return@Column
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("Заряджено", Fmt.num(s.chargedKwh), "кВт·год", Modifier.weight(1f), EnergyColors.Charge)
            MetricCard("Віддано", Fmt.num(s.dischargedKwh), "кВт·год", Modifier.weight(1f), EnergyColors.Discharge)
        }

        SectionTitle("Рівень заряду, %")
        LineChart(
            values = state.points.map { it.socPercent }, minY = 0.0, maxY = 100.0, unit = "%",
            startLabel = state.points.firstOrNull()?.let { Fmt.dateTime(it.timestamp) } ?: "",
            endLabel = state.points.lastOrNull()?.let { Fmt.dateTime(it.timestamp) } ?: "",
            description = "Графік SoC за період"
        )
        SectionTitle("Потужність, кВт (+ заряд / − розряд)")
        LineChart(
            values = state.points.map { it.powerKw }, unit = "кВт", color = EnergyColors.Discharge,
            startLabel = state.points.firstOrNull()?.let { Fmt.dateTime(it.timestamp) } ?: "",
            endLabel = state.points.lastOrNull()?.let { Fmt.dateTime(it.timestamp) } ?: "",
            description = "Графік потужності за період"
        )

        Card(Modifier.fillMaxWidth().testTag("history_stats")) {
            Column(Modifier.padding(16.dp)) {
                SectionTitle("Статистика за ${Fmt.num(s.periodHours)} год (${s.count} записів)")
                ValueRow("SoC мін / сер / макс", "${Fmt.num(s.minSoc)} / ${Fmt.num(s.avgSoc)} / ${Fmt.num(s.maxSoc)} %")
                ValueRow("Температура сер / макс", "${Fmt.num(s.avgTemperatureC)} / ${Fmt.num(s.maxTemperatureC)} °C")
                ValueRow("Еквівалентні повні цикли", Fmt.num(s.equivalentCycles, 2))
                ValueRow("Віддано / заряджено", s.energyRatioPercent?.let { "${Fmt.num(it)} %" } ?: "—")
                ValueRow("Час при T > 35 °C", "${Fmt.num(s.highTemperatureSharePercent)} %")
            }
        }
        TextButton(onClick = { confirmClear = true }, modifier = Modifier.testTag("clear_history")) {
            Text("Очистити журнал", color = MaterialTheme.colorScheme.error)
        }
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Очистити журнал?") },
            text = { Text("Усі записи телеметрії буде видалено без можливості відновлення.") },
            confirmButton = { TextButton(onClick = { confirmClear = false; onClear() }) { Text("Видалити") } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Скасувати") } }
        )
    }
}
