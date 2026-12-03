package ua.kpi.iate.batterystorage.pw05.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ua.kpi.iate.batterystorage.pw05.notifications.AlertCategory
import ua.kpi.iate.batterystorage.pw05.notifications.ScheduledAlert
import ua.kpi.iate.batterystorage.pw05.notifications.StorageNotificationHelper
import ua.kpi.iate.batterystorage.pw05.sensors.StorageSensorManager
import kotlin.random.Random

val EmeraldAccent = Color(0xFF1B5E4A)
val EmeraldSoft = Color(0xFFE8F3EE)
val NeutralBg = Color(0xFFF2F4F3)
val SurfaceWhite = Color(0xFFFFFFFF)
val BorderGray = Color(0xFFC8DAD2)
val TextPrimary = Color(0xFF111514)
val TextSecondary = Color(0xFF4A5753)

@Composable
fun Pw05Theme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(primary = EmeraldAccent, background = NeutralBg, surface = SurfaceWhite),
        shapes = Shapes(
            extraSmall = RoundedCornerShape(0.dp),
            small = RoundedCornerShape(0.dp),
            medium = RoundedCornerShape(0.dp),
            large = RoundedCornerShape(0.dp)
        ),
        content = content
    )
}

@Composable
fun SensorsAndChartsScreen(
    sensorManager: StorageSensorManager,
    notificationHelper: StorageNotificationHelper
) {
    val sensorState by sensorManager.state.collectAsState()
    var selectedCategory by remember { mutableStateOf<AlertCategory?>(null) }
    var statusText by remember { mutableStateOf("Моніторинг сенсорів та графіків активний") }

    val alerts = remember {
        listOf(
            ScheduledAlert(1, AlertCategory.TEMPERATURE, "Перегрів СНЕ", "Модуль А1 досяг 42.5 °C"),
            ScheduledAlert(2, AlertCategory.LOW_SOC, "Низький заряд SoC", "Резерв Б2 знизився до 18 %"),
            ScheduledAlert(3, AlertCategory.MAINTENANCE, "Планове ТО", "Перевірка контактів шини DC")
        )
    }
    val visibleAlerts = if (selectedCategory == null) alerts else alerts.filter { it.category == selectedCategory }

    val linePoints = remember { listOf(42f, 55f, 48f, 68f, 74f, 63f, 81f) }
    val zoneBars = remember {
        listOf(
            ZoneEnergyBar("Зона А", 145f),
            ZoneEnergyBar("Зона Б", 210f),
            ZoneEnergyBar("Зона В", 178f),
            ZoneEnergyBar("Зона Г", 240f)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NeutralBg)
            .padding(14.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "СЕНСОРИ, СПОВІЩЕННЯ ТА ГРАФІКИ СНЕ",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = EmeraldAccent
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .background(SurfaceWhite)
                    .border(1.dp, BorderGray, RectangleShape)
                    .padding(10.dp)
            ) {
                Text("Акселерометр", fontSize = 11.sp, color = TextSecondary)
                Text("X=${"%.2f".format(sensorState.accelX)} Y=${"%.2f".format(sensorState.accelY)}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = EmeraldAccent)
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .background(SurfaceWhite)
                    .border(1.dp, BorderGray, RectangleShape)
                    .padding(10.dp)
            ) {
                Text("Освітленість / Гіро", fontSize = 11.sp, color = TextSecondary)
                Text("${sensorState.lightLux.toInt()} лк • ${"%.2f".format(sensorState.gyroZ)}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = EmeraldAccent)
            }
        }

        AnimatedTiltGauge(tiltAngleDeg = sensorState.tiltAngleDeg, totalAccel = sensorState.totalAccel)

        OutlinedButton(
            onClick = {
                val ax = Random.nextFloat() * 4.5f
                val ay = Random.nextFloat() * 2.5f
                val lux = (150 + Random.nextInt(500)).toFloat()
                sensorManager.simulateStep(ax, ay, lux)
                statusText = "Оновлено дані сенсорів (X=${"%.2f".format(ax)})"
            },
            shape = RectangleShape,
            border = BorderStroke(1.dp, EmeraldAccent),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Симулювати зміну сенсорів", color = EmeraldAccent)
        }

        Text("ДИНАМІКА СПОЖИВАННЯ (кВт·год)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        EnergyLineChart(values = linePoints)

        Text("ПОРІВНЯННЯ ЗОН СНЕ", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        InteractiveZoneBarChart(bars = zoneBars)

        Text("КАТЕГОРІЇ СПОВІЩЕНЬ", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Button(
                onClick = { selectedCategory = null },
                shape = RectangleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selectedCategory == null) EmeraldAccent else SurfaceWhite,
                    contentColor = if (selectedCategory == null) Color.White else TextPrimary
                ),
                border = BorderStroke(1.dp, EmeraldAccent),
                modifier = Modifier.weight(1f)
            ) { Text("Усі", fontSize = 10.sp) }

            AlertCategory.entries.forEach { cat ->
                val active = selectedCategory == cat
                Button(
                    onClick = { selectedCategory = cat },
                    shape = RectangleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (active) EmeraldAccent else SurfaceWhite,
                        contentColor = if (active) Color.White else TextPrimary
                    ),
                    border = BorderStroke(1.dp, EmeraldAccent),
                    modifier = Modifier.weight(1f)
                ) { Text(cat.label.substringBefore(" "), fontSize = 10.sp) }
            }
        }

        visibleAlerts.forEach { alert ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceWhite)
                    .border(1.dp, BorderGray, RectangleShape)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(alert.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = EmeraldAccent)
                    Text(alert.body, fontSize = 11.sp, color = TextSecondary)
                }
                Button(
                    onClick = {
                        notificationHelper.sendNotification(alert)
                        statusText = "Надіслано сповіщення: ${alert.title}"
                    },
                    shape = RectangleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent)
                ) {
                    Text("Надіслати", fontSize = 11.sp)
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(EmeraldSoft)
                .border(1.dp, EmeraldAccent, RectangleShape)
                .padding(10.dp)
        ) {
            Text(text = statusText, fontSize = 12.sp, color = EmeraldAccent, fontWeight = FontWeight.Medium)
        }
    }
}
