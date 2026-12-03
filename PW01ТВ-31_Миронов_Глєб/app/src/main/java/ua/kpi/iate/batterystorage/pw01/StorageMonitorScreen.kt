package ua.kpi.iate.batterystorage.pw01

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun StorageMonitorScreen(
    operatorName: String,
    initialMode: StorageMode = StorageMode.CHARGE,
    onLogout: () -> Unit
) {
    val nominalCapacityKwh = 250.0
    var activeMode by remember { mutableStateOf(initialMode) }
    var metrics by remember {
        mutableStateOf(
            BatteryStorageCalculator.calculateMetrics(
                socPercent = 76,
                nominalCapacityKwh = nominalCapacityKwh,
                loadPowerKw = 42.5,
                mode = initialMode
            )
        )
    }
    var statusText by remember { mutableStateOf("Телеметрія активна • Режим: ${initialMode.title}") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NeutralBg)
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceWhite)
                .border(1.dp, BorderGray, RectangleShape)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_battery_storage),
                contentDescription = "Іконка СНЕ",
                modifier = Modifier.size(44.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "СИСТЕМА НАКОПИЧЕННЯ ЕНЕРГІЇ",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldAccent
                )
                Text(
                    text = "Оператор: $operatorName",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
            }
            OutlinedButton(
                onClick = onLogout,
                shape = RectangleShape,
                border = BorderStroke(1.dp, EmeraldAccent)
            ) {
                Text("Вихід", color = EmeraldAccent, fontSize = 12.sp)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceWhite)
                .border(1.dp, BorderGray, RectangleShape)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "ПОТОЧНІ ПОКАЗНИКИ ТЕЛЕМЕТРІЇ",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricCell(
                    label = "Рівень заряду (SoC)",
                    value = "${metrics.socPercent} %",
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    label = "Потужність",
                    value = "${metrics.powerKw} кВт",
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricCell(
                    label = "Напруга шини DC",
                    value = "${metrics.voltageV} В",
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    label = "Доступна енергія",
                    value = "${metrics.availableEnergyKwh} кВт·год",
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricCell(
                    label = "Час автономії",
                    value = "${metrics.autonomyHours} год",
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    label = "ККД циклу",
                    value = "${metrics.cycleEfficiencyPercent} %",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceWhite)
                .border(1.dp, BorderGray, RectangleShape)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "КЕРУВАННЯ РЕЖИМОМ РОБОТИ",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            ModeSelectorRow(
                activeMode = activeMode,
                onSelectMode = { selected ->
                    activeMode = selected
                    metrics = BatteryStorageCalculator.calculateMetrics(
                        socPercent = metrics.socPercent,
                        nominalCapacityKwh = nominalCapacityKwh,
                        loadPowerKw = metrics.powerKw,
                        mode = selected
                    )
                    statusText = "Активовано режим: ${selected.title}"
                }
            )

            Button(
                onClick = {
                    metrics = BatteryStorageCalculator.generateNextTelemetry(
                        mode = activeMode,
                        nominalCapacityKwh = nominalCapacityKwh
                    )
                    statusText = "Показники оновлено • SoC: ${metrics.socPercent} %"
                },
                shape = RectangleShape,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Оновити показники (симуляція)")
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(EmeraldSoft)
                .border(1.dp, EmeraldAccent, RectangleShape)
                .padding(12.dp)
        ) {
            Text(
                text = "Стан системи: $statusText",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = EmeraldAccent
            )
        }
    }
}

@Composable
private fun MetricCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(NeutralBg)
            .border(1.dp, BorderGray, RectangleShape)
            .padding(10.dp)
    ) {
        Text(text = label, fontSize = 11.sp, color = TextSecondary)
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = EmeraldAccent)
    }
}

@Composable
private fun ModeSelectorRow(
    activeMode: StorageMode,
    onSelectMode: (StorageMode) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        StorageMode.entries.forEach { mode ->
            val selected = mode == activeMode
            Button(
                onClick = { onSelectMode(mode) },
                shape = RectangleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selected) EmeraldAccent else SurfaceWhite,
                    contentColor = if (selected) Color.White else TextPrimary
                ),
                border = BorderStroke(1.dp, EmeraldAccent),
                modifier = Modifier.weight(1f)
            ) {
                Text(text = mode.title, fontSize = 12.sp)
            }
        }
    }
}
