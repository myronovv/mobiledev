package ua.kpi.iate.batterystorage.pw04.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ua.kpi.iate.batterystorage.pw04.data.BatteryStation
import ua.kpi.iate.batterystorage.pw04.viewmodel.FlowMapViewModel
import kotlin.math.hypot

val EmeraldAccent = Color(0xFF1B5E4A)
val EmeraldSoft = Color(0xFFE8F3EE)
val NeutralBg = Color(0xFFF2F4F3)
val SurfaceWhite = Color(0xFFFFFFFF)
val BorderGray = Color(0xFFC8DAD2)
val TextPrimary = Color(0xFF111514)
val TextSecondary = Color(0xFF4A5753)

@Composable
fun Pw04Theme(content: @Composable () -> Unit) {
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
fun StationsMainScreen(
    viewModel: FlowMapViewModel,
    onOpenDetails: (String) -> Unit
) {
    val stations by viewModel.stations.collectAsState()
    val query by viewModel.searchQuery.collectAsState()
    val typeFilter by viewModel.typeFilter.collectAsState()
    val selectedId by viewModel.selectedStationId.collectAsState()
    val telemetry by viewModel.liveTelemetry.collectAsState()
    val userLoc by viewModel.userLocation.collectAsState()
    val status by viewModel.statusText.collectAsState()

    val selectedStation = stations.firstOrNull { it.id == selectedId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NeutralBg)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceWhite)
                .border(1.dp, BorderGray, RectangleShape)
                .padding(10.dp)
        ) {
            Text("ПОТІК ТЕЛЕМЕТРІЇ (FLOW)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = EmeraldAccent)
            Text(
                text = "U: ${telemetry.voltageV} В  |  I: ${telemetry.currentA} А  |  P: ${telemetry.powerKw} кВт  |  T: ${telemetry.temperatureC} °C",
                fontSize = 12.sp,
                color = TextPrimary
            )
        }

        StationMapCanvas(
            stations = stations,
            selectedStationId = selectedId,
            userLocation = userLoc,
            onMarkerClick = { viewModel.selectStation(it.id) }
        )

        if (selectedStation != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(EmeraldSoft)
                    .border(1.dp, EmeraldAccent, RectangleShape)
                    .padding(10.dp)
            ) {
                Text("InfoWindow: ${selectedStation.name} (${selectedStation.type})", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = EmeraldAccent)
                Text(selectedStation.shortDescription, fontSize = 12.sp, color = TextPrimary)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { viewModel.updateSearch(it) },
                label = { Text("Пошук СНЕ") },
                singleLine = true,
                shape = RectangleShape,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = EmeraldAccent),
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = { viewModel.togglePowerSort() },
                shape = RectangleShape,
                border = BorderStroke(1.dp, EmeraldAccent),
                modifier = Modifier.padding(top = 6.dp)
            ) {
                Text("кВт ⇅", color = EmeraldAccent)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("Усі", "LiFePO4", "Li-Ion NMC", "Flow").forEach { t ->
                val active = typeFilter == t
                Button(
                    onClick = { viewModel.setTypeFilter(t) },
                    shape = RectangleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (active) EmeraldAccent else SurfaceWhite,
                        contentColor = if (active) Color.White else TextPrimary
                    ),
                    border = BorderStroke(1.dp, EmeraldAccent),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(t, fontSize = 10.sp)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(stations, key = { it.id }) { st ->
                val isSelected = st.id == selectedId
                Card(
                    shape = RectangleShape,
                    colors = CardDefaults.cardColors(containerColor = if (isSelected) EmeraldSoft else SurfaceWhite),
                    border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) EmeraldAccent else BorderGray),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            viewModel.selectStation(st.id)
                            onOpenDetails(st.id)
                        }
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("${st.name} [${st.type}]", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = EmeraldAccent)
                        Text("${st.shortDescription} • ${st.powerKw} кВт / ${st.capacityKwh} кВт·год", fontSize = 12.sp, color = TextSecondary)
                    }
                }
            }
        }

        Text(text = status, fontSize = 12.sp, color = EmeraldAccent, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun StationMapCanvas(
    stations: List<BatteryStation>,
    selectedStationId: String?,
    userLocation: Pair<Double, Double>,
    onMarkerClick: (BatteryStation) -> Unit
) {
    val minLat = 50.428
    val maxLat = 50.462
    val minLon = 30.438
    val maxLon = 30.486

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(170.dp)
            .background(Color(0xFFEAF0EC))
            .border(1.dp, EmeraldAccent, RectangleShape)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(stations) {
                    detectTapGestures { offset ->
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        val hit = stations.minByOrNull { st ->
                            val x = ((st.longitude - minLon) / (maxLon - minLon)).toFloat() * w
                            val y = (1f - ((st.latitude - minLat) / (maxLat - minLat)).toFloat()) * h
                            hypot(offset.x - x, offset.y - y)
                        }
                        if (hit != null) onMarkerClick(hit)
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            for (i in 1..4) {
                drawLine(Color(0xFFD0DDD6), Offset(0f, h * i / 5f), Offset(w, h * i / 5f), 1.5f)
                drawLine(Color(0xFFD0DDD6), Offset(w * i / 5f, 0f), Offset(w * i / 5f, h), 1.5f)
            }
            val ux = ((userLocation.second - minLon) / (maxLon - minLon)).toFloat() * w
            val uy = (1f - ((userLocation.first - minLat) / (maxLat - minLat)).toFloat()) * h
            drawCircle(Color(0xFF1976D2), radius = 10f, center = Offset(ux, uy))

            stations.forEach { st ->
                val x = ((st.longitude - minLon) / (maxLon - minLon)).toFloat() * w
                val y = (1f - ((st.latitude - minLat) / (maxLat - minLat)).toFloat()) * h
                val selected = st.id == selectedStationId
                drawRect(
                    color = if (selected) Color(0xFFB00020) else EmeraldAccent,
                    topLeft = Offset(x - 11f, y - 11f),
                    size = Size(22f, 22f)
                )
            }
        }
    }
}

@Composable
fun StationDetailScreen(station: BatteryStation?, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NeutralBg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedButton(onClick = onBack, shape = RectangleShape, border = BorderStroke(1.dp, EmeraldAccent)) {
            Text("Назад до списку та мапи", color = EmeraldAccent)
        }
        if (station != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceWhite)
                    .border(1.dp, EmeraldAccent, RectangleShape)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(station.name, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = EmeraldAccent)
                Text("Тип накопичувача: ${station.type}", fontSize = 14.sp)
                Text("Номінальна потужність: ${station.powerKw} кВт", fontSize = 14.sp)
                Text("Номінальна ємність: ${station.capacityKwh} кВт·год", fontSize = 14.sp)
                Text("Координати GPS: ${station.latitude}, ${station.longitude}", fontSize = 14.sp)
                Text("Опис: ${station.shortDescription}", fontSize = 13.sp, color = TextSecondary)
            }
        }
    }
}
