package ua.kpi.batterystorage.ui.schedule

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ua.kpi.batterystorage.domain.logic.ScheduleAction
import ua.kpi.batterystorage.domain.logic.ScheduleSlot
import ua.kpi.batterystorage.domain.model.PriceSource
import ua.kpi.batterystorage.ui.AppViewModelFactory
import ua.kpi.batterystorage.ui.components.MetricCard
import ua.kpi.batterystorage.ui.components.PriceBarChart
import ua.kpi.batterystorage.ui.components.SectionTitle
import ua.kpi.batterystorage.ui.theme.EnergyColors
import ua.kpi.batterystorage.util.Fmt

@Composable
fun ScheduleScreen(viewModel: ScheduleViewModel = viewModel(factory = AppViewModelFactory.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ScheduleContent(state, viewModel::onZoneSelected) { viewModel.load(forceRefresh = true) }
}

private fun actionColor(a: ScheduleAction) = when (a) {
    ScheduleAction.CHARGE -> EnergyColors.Charge
    ScheduleAction.DISCHARGE -> EnergyColors.Discharge
    ScheduleAction.IDLE -> EnergyColors.Idle
}

@Composable
fun ScheduleContent(state: ScheduleUiState, onZoneSelected: (String) -> Unit, onRefresh: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize().testTag("schedule_list"), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ScheduleViewModel.ZONES.forEach { z ->
                        FilterChip(selected = state.zone == z, onClick = { onZoneSelected(z) }, label = { Text(z) }, modifier = Modifier.testTag("zone_$z"))
                    }
                }
                IconButton(onClick = onRefresh, modifier = Modifier.testTag("refresh_prices")) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Оновити ціни")
                }
            }
        }
        if (state.loading) {
            item { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
        }
        state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
        val series = state.series
        val result = state.result
        if (series != null && result != null) {
            item {
                val offline = series.source != PriceSource.NETWORK
                Text(
                    "Джерело: ${series.source.title}" + (series.message?.let { ". $it" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (offline) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("price_source")
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricCard("Прибуток за добу", Fmt.num(result.profitEur, 2), "€", Modifier.weight(1f), if (result.profitEur >= 0) EnergyColors.Charge else EnergyColors.Critical)
                    MetricCard("Цикли", Fmt.num(result.equivalentCycles, 2), "екв.", Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricCard("Купівля", Fmt.num(result.chargedFromGridKwh), "кВт·год", Modifier.weight(1f), EnergyColors.Charge)
                    MetricCard("Продаж", Fmt.num(result.dischargedToGridKwh), "кВт·год", Modifier.weight(1f), EnergyColors.Discharge)
                }
            }
            item {
                SectionTitle("Ціни РДН, €/МВт·год — колір = дія")
                PriceBarChart(
                    prices = result.slots.map { it.priceEurMwh },
                    colors = result.slots.map { actionColor(it.action) },
                    labels = result.slots.map { Fmt.time(it.startEpochMs) }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 4.dp)) {
                    ScheduleAction.entries.forEach { Legend(actionColor(it), it.title) }
                }
            }
            item { SectionTitle("Погодинний графік (початковий SoC ${Fmt.num(state.initialSoc ?: 0.0)} %)") }
            items(result.slots, key = { it.startEpochMs }) { slot -> SlotRow(slot) }
        }
    }
}

@Composable
private fun Legend(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).background(color, CircleShape))
        Text(" $text", style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun SlotRow(slot: ScheduleSlot) {
    Card(colors = CardDefaults.cardColors(containerColor = actionColor(slot.action).copy(alpha = 0.10f))) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(Fmt.time(slot.startEpochMs), fontWeight = FontWeight.SemiBold, modifier = Modifier.width(52.dp))
            Text("${Fmt.num(slot.priceEurMwh, 0)} €", modifier = Modifier.width(60.dp))
            Text(slot.action.title, color = actionColor(slot.action), fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(
                if (slot.action == ScheduleAction.IDLE) "" else "${Fmt.signed(slot.gridEnergyKwh)} кВт·год",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.width(92.dp)
            )
            Text("${Fmt.num(slot.socEndPercent, 0)} %", style = MaterialTheme.typography.bodySmall)
        }
    }
    HorizontalDivider(color = Color.Transparent)
}
