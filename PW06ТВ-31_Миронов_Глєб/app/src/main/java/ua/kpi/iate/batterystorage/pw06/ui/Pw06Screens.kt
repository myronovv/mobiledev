package ua.kpi.iate.batterystorage.pw06.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ua.kpi.iate.batterystorage.pw06.BuildConfig
import ua.kpi.iate.batterystorage.pw06.data.MediaDocItem
import ua.kpi.iate.batterystorage.pw06.data.MediaDocType
import ua.kpi.iate.batterystorage.pw06.data.StorageFileRepository
import ua.kpi.iate.batterystorage.pw06.data.StorageHistoryEntry
import ua.kpi.iate.batterystorage.pw06.monitor.DeviceResourceMonitor

val EmeraldAccent = Color(0xFF1B5E4A)
val EmeraldSoft = Color(0xFFE8F3EE)

@Composable
fun Pw06Theme(darkTheme: Boolean, content: @Composable () -> Unit) {
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = EmeraldAccent,
            background = Color(0xFF121615),
            surface = Color(0xFF1C2220),
            onBackground = Color(0xFFEAF0EC),
            onSurface = Color(0xFFEAF0EC)
        )
    } else {
        lightColorScheme(
            primary = EmeraldAccent,
            background = Color(0xFFF2F4F3),
            surface = Color.White,
            onBackground = Color(0xFF111514),
            onSurface = Color(0xFF111514)
        )
    }
    MaterialTheme(
        colorScheme = scheme,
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
fun Pw06DashboardScreen(
    fileRepo: StorageFileRepository,
    resourceMonitor: DeviceResourceMonitor
) {
    var darkTheme by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(0) }
    var history by remember { mutableStateOf(fileRepo.loadHistory()) }
    var powerInput by remember { mutableStateOf("") }
    var statusMsg by remember { mutableStateOf("Збірка: ${BuildConfig.ENV_LABEL} • Готово") }
    var gaugeTarget by remember { mutableFloatStateOf(72f) }
    var snapshot by remember { mutableStateOf(resourceMonitor.readSnapshot()) }
    var mediaFilter by remember { mutableStateOf<MediaDocType?>(null) }
    var selectedDoc by remember { mutableStateOf<MediaDocItem?>(null) }

    val mediaDocs = remember {
        listOf(
            MediaDocItem("D1", "Фото інвертора СНЕ-А1", MediaDocType.PHOTO, "2026-12-01", "Зовнішній огляд стійки 250 кВт·год"),
            MediaDocItem("D2", "Протокол випробувань.pdf", MediaDocType.PDF, "2026-12-02", "Звіт опору ізоляції та балансування"),
            MediaDocItem("D3", "Інструкція ТО.docx", MediaDocType.DOCX, "2026-12-03", "Регламент квартального обслуговування")
        )
    }

    val bg = MaterialTheme.colorScheme.background
    val cardBg = MaterialTheme.colorScheme.surface
    val textClr = MaterialTheme.colorScheme.onSurface
    val borderClr = Color(0xFFC8DAD2)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .padding(14.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = "СНЕ АНАЛІТИКА [${BuildConfig.ENV_LABEL}]",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = EmeraldAccent
            )
            OutlinedButton(
                onClick = { darkTheme = !darkTheme },
                shape = RectangleShape,
                border = BorderStroke(1.dp, EmeraldAccent)
            ) {
                Text(if (darkTheme) "Світла тема" else "Темна тема", color = EmeraldAccent, fontSize = 11.sp)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("JSON/PDF", "Медіа", "Ресурси").forEachIndexed { idx, title ->
                val selected = activeTab == idx
                Button(
                    onClick = { activeTab = idx },
                    shape = RectangleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selected) EmeraldAccent else cardBg,
                        contentColor = if (selected) Color.White else textClr
                    ),
                    border = BorderStroke(1.dp, EmeraldAccent),
                    modifier = Modifier.weight(1f).testTag("tab_$idx")
                ) {
                    Text(title, fontSize = 11.sp)
                }
            }
        }

        if (activeTab == 0) {
            val animVal by animateFloatAsState(gaugeTarget, tween(350), label = "pw06Gauge")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cardBg)
                    .border(1.dp, borderClr, RectangleShape)
                    .padding(12.dp)
            ) {
                Text("ДИНАМІЧНА ШКАЛА ПОТУЖНОСТІ: ${animVal.toInt()} %", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = EmeraldAccent)
                Canvas(modifier = Modifier.fillMaxWidth().height(90.dp).padding(top = 6.dp)) {
                    val d = size.height * 1.4f
                    val tl = Offset((size.width - d) / 2f, 8f)
                    drawArc(EmeraldSoft, 180f, 180f, false, tl, Size(d, d), style = Stroke(16f, cap = StrokeCap.Butt))
                    drawArc(EmeraldAccent, 180f, (animVal / 100f) * 180f, false, tl, Size(d, d), style = Stroke(16f, cap = StrokeCap.Butt))
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = powerInput,
                    onValueChange = { powerInput = it },
                    label = { Text("Потужність (кВт)") },
                    singleLine = true,
                    shape = RectangleShape,
                    modifier = Modifier.weight(1f).testTag("power_input")
                )
                Button(
                    onClick = {
                        val p = powerInput.toDoubleOrNull()
                        if (p != null && p > 0.0) {
                            val updated = listOf(StorageHistoryEntry("2026-12-03 19:50", p, "Заряд")) + history
                            history = updated
                            fileRepo.saveHistory(updated)
                            gaugeTarget = (p.toFloat()).coerceIn(5f, 100f)
                            powerInput = ""
                            statusMsg = "Збережено у JSON (${updated.size} записів)"
                        } else {
                            statusMsg = "Помилка: введіть додатну потужність"
                        }
                    },
                    shape = RectangleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
                    modifier = Modifier.padding(top = 6.dp).testTag("add_json_btn")
                ) {
                    Text("У JSON")
                }
            }

            Button(
                onClick = {
                    val pdf = fileRepo.generatePdfReport(history)
                    statusMsg = "Згенеровано PDF: ${pdf.name}"
                },
                shape = RectangleShape,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Сформувати PDF-звіт")
            }

            history.take(4).forEach { entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(cardBg)
                        .border(1.dp, borderClr, RectangleShape)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(entry.timestamp, fontSize = 12.sp, color = textClr)
                    Text("${entry.powerKw} кВт (${entry.status})", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = EmeraldAccent)
                }
            }
        } else if (activeTab == 1) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Button(
                    onClick = { mediaFilter = null },
                    shape = RectangleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = if (mediaFilter == null) EmeraldAccent else cardBg, contentColor = if (mediaFilter == null) Color.White else textClr),
                    border = BorderStroke(1.dp, EmeraldAccent),
                    modifier = Modifier.weight(1f)
                ) { Text("Усі", fontSize = 11.sp) }
                MediaDocType.entries.forEach { t ->
                    val act = mediaFilter == t
                    Button(
                        onClick = { mediaFilter = t },
                        shape = RectangleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = if (act) EmeraldAccent else cardBg, contentColor = if (act) Color.White else textClr),
                        border = BorderStroke(1.dp, EmeraldAccent),
                        modifier = Modifier.weight(1f)
                    ) { Text(t.label, fontSize = 11.sp) }
                }
            }

            val visibleDocs = if (mediaFilter == null) mediaDocs else mediaDocs.filter { it.type == mediaFilter }
            visibleDocs.forEach { doc ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(cardBg)
                        .border(1.dp, borderClr, RectangleShape)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(doc.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = EmeraldAccent)
                        Text("${doc.type.label} • ${doc.dateStr}", fontSize = 11.sp, color = textClr)
                    }
                    OutlinedButton(onClick = { selectedDoc = doc }, shape = RectangleShape, border = BorderStroke(1.dp, EmeraldAccent)) {
                        Text("Перегляд", color = EmeraldAccent, fontSize = 11.sp)
                    }
                }
            }
            if (selectedDoc != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(EmeraldSoft)
                        .border(1.dp, EmeraldAccent, RectangleShape)
                        .padding(10.dp)
                ) {
                    Text("Попередній перегляд: ${selectedDoc!!.title}", fontWeight = FontWeight.Bold, color = EmeraldAccent, fontSize = 13.sp)
                    Text(selectedDoc!!.summary, fontSize = 12.sp, color = Color(0xFF111514))
                }
            }
        } else {
            ResourceBar("Завантаження CPU", snapshot.cpuPercent, cardBg, borderClr, textClr)
            ResourceBar("Оперативна пам'ять (RAM)", snapshot.memoryUsedPercent, cardBg, borderClr, textClr)
            ResourceBar("Заряд батареї пристрою", snapshot.batteryPercent, cardBg, borderClr, textClr)
            Button(
                onClick = {
                    snapshot = resourceMonitor.readSnapshot()
                    statusMsg = "Ресурси оновлено: CPU ${snapshot.cpuPercent}%"
                },
                shape = RectangleShape,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Оновити моніторинг ресурсів")
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(EmeraldSoft)
                .border(1.dp, EmeraldAccent, RectangleShape)
                .padding(10.dp)
        ) {
            Text(text = statusMsg, fontSize = 12.sp, color = EmeraldAccent, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun ResourceBar(label: String, percent: Int, cardBg: Color, borderClr: Color, textClr: Color) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(cardBg)
            .border(1.dp, borderClr, RectangleShape)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 12.sp, color = textClr)
            Text("$percent %", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = EmeraldAccent)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .background(EmeraldSoft)
                .border(1.dp, borderClr, RectangleShape)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(percent.coerceIn(0, 100) / 100f)
                    .fillMaxHeight()
                    .background(if (percent > 80) Color(0xFFB00020) else EmeraldAccent)
            )
        }
    }
}
