package ua.kpi.batterystorage.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ua.kpi.batterystorage.ui.AppViewModelFactory
import ua.kpi.batterystorage.ui.components.NumberField

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = viewModel(factory = AppViewModelFactory.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsContent(state, viewModel::onNameChanged, viewModel::onFieldChanged, viewModel::save, viewModel::resetDefaults)
}

@Composable
fun SettingsContent(
    state: SettingsUiState,
    onNameChanged: (String) -> Unit,
    onFieldChanged: (SettingField, String) -> Unit,
    onSave: () -> Unit,
    onReset: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text("Паспортні дані та експлуатаційні межі накопичувача", style = MaterialTheme.typography.bodyMedium)
        OutlinedTextField(
            value = state.name, onValueChange = onNameChanged, label = { Text("Назва об'єкта") },
            singleLine = true, modifier = Modifier.fillMaxWidth().testTag("setting_name")
        )
        SettingField.entries.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { f ->
                    NumberField(f.label, state.fields[f].orEmpty(), { onFieldChanged(f, it) }, null, Modifier.weight(1f), "setting_${f.name}")
                }
            }
        }
        state.errors.forEach { Text("• $it", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        state.message?.let { Text(it, color = MaterialTheme.colorScheme.primary, modifier = Modifier.testTag("settings_message")) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
            Button(onClick = onSave, modifier = Modifier.weight(1f).testTag("save_settings")) { Text("Зберегти") }
            OutlinedButton(onClick = onReset, modifier = Modifier.weight(1f)) { Text("Типові значення") }
        }
    }
}
