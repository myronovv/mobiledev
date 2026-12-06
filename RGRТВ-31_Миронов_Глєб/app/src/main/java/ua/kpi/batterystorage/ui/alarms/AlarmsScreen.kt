package ua.kpi.batterystorage.ui.alarms

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ua.kpi.batterystorage.domain.logic.HealthReport
import ua.kpi.batterystorage.domain.logic.HealthStatus
import ua.kpi.batterystorage.domain.model.Alarm
import ua.kpi.batterystorage.domain.model.Severity
import ua.kpi.batterystorage.ui.AppViewModelFactory
import ua.kpi.batterystorage.ui.components.SectionTitle
import ua.kpi.batterystorage.ui.components.ValueRow
import ua.kpi.batterystorage.ui.theme.EnergyColors
import ua.kpi.batterystorage.util.Fmt

@Composable
fun AlarmsScreen(viewModel: AlarmsViewModel = viewModel(factory = AppViewModelFactory.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AlarmsContent(state, viewModel::onToggleShowAcknowledged, viewModel::acknowledge, viewModel::acknowledgeAll)
}

private fun severityColor(s: Severity) = when (s) {
    Severity.CRITICAL -> EnergyColors.Critical
    Severity.WARNING -> EnergyColors.Warning
    Severity.INFO -> EnergyColors.Info
}

@Composable
fun AlarmsContent(
    state: AlarmsUiState,
    onToggleShowAcknowledged: () -> Unit,
    onAcknowledge: (Long) -> Unit,
    onAcknowledgeAll: () -> Unit
) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        state.health?.let { item { HealthCard(it) } }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionTitle("Тривоги (${state.activeCount} активних)", Modifier.weight(1f))
                if (state.activeCount > 0) {
                    TextButton(onClick = onAcknowledgeAll, modifier = Modifier.testTag("ack_all")) { Text("Підтвердити всі") }
                }
            }
            FilterChip(
                selected = state.showAcknowledged,
                onClick = onToggleShowAcknowledged,
                label = { Text("Показувати підтверджені") },
                modifier = Modifier.testTag("show_ack")
            )
        }
        if (state.visible.isEmpty()) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EnergyColors.Charge)
                    Spacer(Modifier.width(8.dp))
                    Text("Активних тривог немає — система працює в штатному режимі.", modifier = Modifier.testTag("no_alarms"))
                }
            }
        }
        items(state.visible, key = { it.id }) { alarm -> AlarmRow(alarm, onAcknowledge) }
    }
}

@Composable
private fun HealthCard(h: HealthReport) {
    val color = when (h.status) {
        HealthStatus.GOOD -> EnergyColors.Charge
        HealthStatus.FAIR -> EnergyColors.Warning
        HealthStatus.POOR -> EnergyColors.Critical
    }
    Card(Modifier.fillMaxWidth().testTag("health_card")) {
        Column(Modifier.padding(16.dp)) {
            SectionTitle("Стан здоров'я батареї (SoH)")
            Row(verticalAlignment = Alignment.Bottom) {
                Text("${Fmt.num(h.sohPercent)} %", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = color)
                Text("  ${h.status.title}", color = color, modifier = Modifier.padding(bottom = 4.dp))
            }
            LinearProgressIndicator(
                progress = { ((h.sohPercent - 70) / 30).toFloat().coerceIn(0f, 1f) },
                color = color,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
            )
            ValueRow("Еквівалентні повні цикли", Fmt.num(h.equivalentCycles, 1))
            ValueRow("Залишковий ресурс до SoH 80 %", "${Fmt.num(h.remainingCycles, 0)} циклів")
        }
    }
}

@Composable
private fun AlarmRow(alarm: Alarm, onAcknowledge: (Long) -> Unit) {
    val color = severityColor(alarm.severity)
    Card(
        colors = CardDefaults.cardColors(containerColor = if (alarm.acknowledged) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f) else color.copy(alpha = 0.12f)),
        modifier = Modifier.fillMaxWidth().testTag("alarm_${alarm.id}")
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (alarm.severity == Severity.INFO) Icons.Filled.Info else Icons.Filled.Warning, contentDescription = alarm.severity.title, tint = color)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(alarm.type.title, fontWeight = FontWeight.SemiBold)
                Text(alarm.message, style = MaterialTheme.typography.bodySmall)
                Text(
                    "${alarm.severity.title} · ${Fmt.dateTime(alarm.timestamp)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (alarm.acknowledged) MaterialTheme.colorScheme.onSurfaceVariant else color
                )
            }
            if (!alarm.acknowledged) {
                TextButton(onClick = { onAcknowledge(alarm.id) }) { Text("OK") }
            }
        }
    }
}
