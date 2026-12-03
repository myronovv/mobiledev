package ua.kpi.iate.batterystorage.pw03.ui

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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ua.kpi.iate.batterystorage.pw03.network.SimulatedNetworkFault
import ua.kpi.iate.batterystorage.pw03.viewmodel.NetworkViewModel

val EmeraldAccent = Color(0xFF1B5E4A)
val EmeraldSoft = Color(0xFFE8F3EE)
val NeutralBg = Color(0xFFF2F4F3)
val SurfaceWhite = Color(0xFFFFFFFF)
val BorderGray = Color(0xFFC8DAD2)
val TextPrimary = Color(0xFF111514)
val TextSecondary = Color(0xFF4A5753)
val ErrorRed = Color(0xFFB00020)

@Composable
fun Pw03Theme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = EmeraldAccent,
            background = NeutralBg,
            surface = SurfaceWhite,
            error = ErrorRed
        ),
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
fun NetworkDashboardScreen(viewModel: NetworkViewModel) {
    val nodes by viewModel.nodes.collectAsState()
    val tariffs by viewModel.tariffs.collectAsState()
    val tokenState by viewModel.tokenState.collectAsState()
    val status by viewModel.statusMessage.collectAsState()
    val errorLog by viewModel.errorLog.collectAsState()
    val filterChem by viewModel.filterChemistry.collectAsState()

    var login by remember { mutableStateOf("myronov_tv31") }
    var password by remember { mutableStateOf("123456") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NeutralBg)
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceWhite)
                .border(1.dp, BorderGray, RectangleShape)
                .padding(14.dp)
        ) {
            Text(
                text = "REST API ТА АВТЕНТИФІКАЦІЯ СНЕ",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = EmeraldAccent
            )
            Text(text = tokenState, fontSize = 12.sp, color = TextSecondary)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceWhite)
                .border(1.dp, BorderGray, RectangleShape)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = login,
                    onValueChange = { login = it },
                    label = { Text("Логін") },
                    singleLine = true,
                    shape = RectangleShape,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = EmeraldAccent),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Пароль") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RectangleShape,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = EmeraldAccent),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { viewModel.login(login, password) },
                    shape = RectangleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Отримати токен", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { viewModel.expireToken() },
                    shape = RectangleShape,
                    border = BorderStroke(1.dp, ErrorRed),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Протермінувати", color = ErrorRed, fontSize = 12.sp)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { viewModel.loadDashboard(forceRefresh = true) },
                shape = RectangleShape,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
                modifier = Modifier.weight(1f)
            ) {
                Text("Запит API", fontSize = 12.sp)
            }
            OutlinedButton(
                onClick = { viewModel.callSecureEndpoint() },
                shape = RectangleShape,
                border = BorderStroke(1.dp, EmeraldAccent),
                modifier = Modifier.weight(1f)
            ) {
                Text("Захищений ресурс", color = EmeraldAccent, fontSize = 12.sp)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Усі", "LiFePO4", "Li-Ion NMC").forEach { chem ->
                val active = filterChem == chem
                Button(
                    onClick = { viewModel.setChemistryFilter(chem) },
                    shape = RectangleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (active) EmeraldAccent else SurfaceWhite,
                        contentColor = if (active) Color.White else TextPrimary
                    ),
                    border = BorderStroke(1.dp, EmeraldAccent),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(chem, fontSize = 11.sp)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(
                onClick = { viewModel.setSimulatedFault(SimulatedNetworkFault.NONE) },
                shape = RectangleShape,
                border = BorderStroke(1.dp, EmeraldAccent),
                modifier = Modifier.weight(1f)
            ) {
                Text("Норма", color = EmeraldAccent, fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = { viewModel.setSimulatedFault(SimulatedNetworkFault.HTTP_500) },
                shape = RectangleShape,
                border = BorderStroke(1.dp, ErrorRed),
                modifier = Modifier.weight(1f)
            ) {
                Text("HTTP 500", color = ErrorRed, fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = { viewModel.toggleSort() },
                shape = RectangleShape,
                border = BorderStroke(1.dp, BorderGray),
                modifier = Modifier.weight(1f)
            ) {
                Text("Сорт. SoC", color = TextPrimary, fontSize = 11.sp)
            }
        }

        nodes.forEach { node ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceWhite)
                    .border(1.dp, BorderGray, RectangleShape)
                    .padding(10.dp)
            ) {
                Text(text = "${node.title} [${node.chemistry}]", fontWeight = FontWeight.Bold, color = EmeraldAccent, fontSize = 14.sp)
                Text(
                    text = "SoC: ${node.telemetry.socPercent}% • U: ${node.telemetry.voltageV} В • T: ${node.telemetry.temperatureC} °C",
                    fontSize = 12.sp,
                    color = TextPrimary
                )
            }
        }

        if (tariffs.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceWhite)
                    .border(1.dp, BorderGray, RectangleShape)
                    .padding(10.dp)
            ) {
                Text("ТАРИФНІ ЗОНИ", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                tariffs.forEach { t ->
                    Text("${t.zone}: ${t.priceUahPerKwh} грн/кВт·год → ${t.recommendedMode}", fontSize = 12.sp, color = TextSecondary)
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (status.contains("Помилка") || status.contains("HTTP")) Color(0xFFFDECEC) else EmeraldSoft)
                .border(1.dp, EmeraldAccent, RectangleShape)
                .padding(10.dp)
        ) {
            Text(text = "Статус: $status", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = EmeraldAccent)
            if (errorLog.isNotEmpty()) {
                Text(text = "Журнал помилок (${errorLog.size}): ${errorLog.first()}", fontSize = 11.sp, color = ErrorRed)
            }
        }
    }
}
