package ua.kpi.batterystorage.ui.monitor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ua.kpi.batterystorage.domain.model.ControlMode
import ua.kpi.batterystorage.domain.model.OperatingState
import ua.kpi.batterystorage.ui.AppViewModelFactory
import ua.kpi.batterystorage.ui.components.LineChart
import ua.kpi.batterystorage.ui.components.MetricCard
import ua.kpi.batterystorage.ui.components.SectionTitle
import ua.kpi.batterystorage.ui.components.SocGauge
import ua.kpi.batterystorage.ui.theme.EnergyColors
import ua.kpi.batterystorage.util.Fmt

@Composable
fun MonitorScreen(onOpenAlarms: () -> Unit, viewModel: MonitorViewModel = viewModel(factory = AppViewModelFactory.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    MonitorContent(
        state = state,
        onModeSelected = viewModel::onModeSelected,
        onSetpointChanged = viewModel::onSetpointChanged,
        onToggleRunning = viewModel::onToggleRunning,
        onOpenAlarms = onOpenAlarms
    )
}

fun stateColor(state: OperatingState) = when (state) {
    OperatingState.CHARGING -> EnergyColors.Charge
    OperatingState.DISCHARGING -> EnergyColors.Discharge
    OperatingState.IDLE -> EnergyColors.Idle
}

/** Stateless-розмітка екрана: отримує готовий стан і колбеки (зручно для прев'ю та UI-тестів). */
@Composable
fun MonitorContent(
    state: MonitorUiState,
    onModeSelected: (ControlMode) -> Unit,
    onSetpointChanged: (Double) -> Unit,
    onToggleRunning: () -> Unit,
    onOpenAlarms: () -> Unit
) {
    val r = state.reading
    val opState = r?.state ?: OperatingState.IDLE
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(state.config.name, style = MaterialTheme.typography.titleLarge)
                Text(
                    if (r != null) "Модельний час: ${Fmt.dateTime(r.timestamp)}" else "Очікування даних…",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            AssistChip(
                onClick = {},
                label = { Text(opState.title) },
                colors = AssistChipDefaults.assistChipColors(labelColor = stateColor(opState)),
                modifier = Modifier.testTag("state_chip")
            )
        }

        state.control.error?.let {
            Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("telemetry_error"))
        }

        if (state.activeAlarms > 0) {
            Card(
                onClick = onOpenAlarms,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier.fillMaxWidth().testTag("alarm_banner")
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(8.dp))
                    Text("Непідтверджених тривог: ${state.activeAlarms}", color = MaterialTheme.colorScheme.onErrorContainer)
                }
            }
        }

        SocGauge(
            socPercent = r?.socPercent ?: 0.0,
            minSoc = state.config.minSocPercent,
            maxSoc = state.config.maxSocPercent,
            color = stateColor(opState),
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("Потужність", r?.let { Fmt.signed(it.powerKw, 2) } ?: "—", "кВт", Modifier.weight(1f), stateColor(opState))
            MetricCard("Енергія", r?.let { Fmt.num(state.config.capacityKwh * it.socPercent / 100) } ?: "—", "кВт·год", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("Напруга", r?.let { Fmt.num(it.voltageV) } ?: "—", "В", Modifier.weight(1f))
            MetricCard("Струм", r?.let { Fmt.num(it.currentA) } ?: "—", "А", Modifier.weight(1f))
            MetricCard(
                "Температура", r?.let { Fmt.num(it.temperatureC) } ?: "—", "°C", Modifier.weight(1f),
                if ((r?.temperatureC ?: 0.0) >= state.config.maxTemperatureC - 5) EnergyColors.Critical else MaterialTheme.colorScheme.primary
            )
        }

        SectionTitle("Керування")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ControlMode.entries.forEach { mode ->
                FilterChip(
                    selected = state.control.mode == mode,
                    onClick = { onModeSelected(mode) },
                    label = { Text(mode.title) },
                    modifier = Modifier.testTag("mode_${mode.name}")
                )
            }
        }
        if (state.control.mode == ControlMode.CHARGE || state.control.mode == ControlMode.DISCHARGE) {
            Text("Уставка потужності: ${Fmt.num(state.control.setpointKw)} кВт (макс. BMS ${Fmt.num(if (state.control.mode == ControlMode.CHARGE) state.config.maxChargeKw else state.config.maxDischargeKw)} кВт)")
            Slider(
                value = state.control.setpointKw.toFloat(),
                onValueChange = { onSetpointChanged(it.toDouble()) },
                valueRange = 0f..8f,
                steps = 15,
                modifier = Modifier.testTag("setpoint_slider")
            )
        } else if (state.control.mode == ControlMode.AUTO) {
            Text(
                "Авто: заряд уночі (23–06) та вдень (11–16), розряд у пікові години (07–10, 17–22).",
                style = MaterialTheme.typography.bodySmall
            )
        }
        if (state.control.running) {
            OutlinedButton(onClick = onToggleRunning, modifier = Modifier.fillMaxWidth().testTag("toggle_running")) {
                Text("Зупинити опитування BMS")
            }
        } else {
            Button(onClick = onToggleRunning, modifier = Modifier.fillMaxWidth().testTag("toggle_running")) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Text("Запустити опитування BMS")
            }
        }

        SectionTitle("SoC за останні ${state.recent.size} хв")
        LineChart(
            values = state.recent.map { it.socPercent },
            minY = 0.0, maxY = 100.0, unit = "%",
            startLabel = state.recent.firstOrNull()?.let { Fmt.time(it.timestamp) } ?: "",
            endLabel = state.recent.lastOrNull()?.let { Fmt.time(it.timestamp) } ?: "",
            color = stateColor(opState),
            height = 130.dp,
            description = "Графік SoC"
        )
    }
}
