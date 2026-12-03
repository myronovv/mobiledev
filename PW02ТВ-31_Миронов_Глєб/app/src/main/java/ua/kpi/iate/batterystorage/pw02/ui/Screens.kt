package ua.kpi.iate.batterystorage.pw02.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import ua.kpi.iate.batterystorage.pw02.data.BatteryUnitEntity
import ua.kpi.iate.batterystorage.pw02.viewmodel.StorageViewModel

@Composable
fun MainMenuScreen(
    viewModel: StorageViewModel,
    lastActionNote: String,
    onOpenUnits: () -> Unit,
    onOpenForm: (Int) -> Unit
) {
    val summary by viewModel.summary.collectAsState()
    val status by viewModel.statusMessage.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NeutralBg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceWhite)
                .border(1.dp, BorderGray, RectangleShape)
                .padding(16.dp)
        ) {
            Text(
                text = "ГОЛОВНЕ МЕНЮ СНЕ",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = EmeraldAccent
            )
            Text(
                text = "Моніторинг та реєстр накопичувачів енергії",
                fontSize = 13.sp,
                color = TextSecondary
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceWhite)
                .border(1.dp, BorderGray, RectangleShape)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "АГРЕГОВАНІ ПОКАЗНИКИ (MVVM)",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryBox("Активних блоків", "${summary.totalUnits}", Modifier.weight(1f))
                SummaryBox("Сумарна ємність", "${summary.totalCapacityKwh} кВт·год", Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryBox("Середній SoC", "${summary.averageSocPercent} %", Modifier.weight(1f))
                SummaryBox("Резерв парку", "${summary.estimatedReserveHours} год", Modifier.weight(1f))
            }
        }

        Button(
            onClick = onOpenUnits,
            shape = RectangleShape,
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Реєстр та пошук блоків СНЕ (Room)")
        }

        OutlinedButton(
            onClick = { onOpenForm(0) },
            shape = RectangleShape,
            border = BorderStroke(1.dp, EmeraldAccent),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Додати новий модуль СНЕ", color = EmeraldAccent)
        }

        OutlinedButton(
            onClick = { viewModel.refreshUnits(preferRemote = true) },
            shape = RectangleShape,
            border = BorderStroke(1.dp, BorderGray),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Синхронізувати з віддаленим джерелом", color = TextPrimary)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(EmeraldSoft)
                .border(1.dp, EmeraldAccent, RectangleShape)
                .padding(12.dp)
        ) {
            Text(
                text = "Стан: $status",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = EmeraldAccent
            )
            if (lastActionNote.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Остання дія: $lastActionNote",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
fun UnitsListScreen(
    viewModel: StorageViewModel,
    onEditUnit: (Int) -> Unit,
    onBackToMenu: (String) -> Unit
) {
    val units by viewModel.units.collectAsState()
    val query by viewModel.searchQuery.collectAsState()
    val status by viewModel.statusMessage.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NeutralBg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { onBackToMenu("Переглянуто реєстр (${units.size} од.)") },
                shape = RectangleShape,
                border = BorderStroke(1.dp, EmeraldAccent)
            ) {
                Text("Назад", color = EmeraldAccent)
            }
            Text(
                text = "РЕЄСТР БЛОКІВ СНЕ",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = EmeraldAccent,
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 10.dp)
            )
        }

        OutlinedTextField(
            value = query,
            onValueChange = { viewModel.updateSearchQuery(it) },
            label = { Text("Пошук за назвою або email") },
            singleLine = true,
            shape = RectangleShape,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = EmeraldAccent,
                unfocusedBorderColor = BorderGray
            ),
            modifier = Modifier.fillMaxWidth()
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(units, key = { it.id }) { unit ->
                UnitCard(
                    unit = unit,
                    onEdit = { onEditUnit(unit.id) },
                    onDelete = { viewModel.deleteUnit(unit) }
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(EmeraldSoft)
                .border(1.dp, EmeraldAccent, RectangleShape)
                .padding(10.dp)
        ) {
            Text(text = status, fontSize = 12.sp, color = EmeraldAccent, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun UnitFormScreen(
    viewModel: StorageViewModel,
    unitId: Int,
    onSaved: (String) -> Unit,
    onCancel: () -> Unit
) {
    val existing = remember(unitId) { viewModel.findUnitById(unitId) }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var email by remember { mutableStateOf(existing?.operatorEmail ?: "") }
    var pinCode by remember { mutableStateOf("") }
    var capacity by remember { mutableStateOf(existing?.capacityKwh?.toString() ?: "") }
    var power by remember { mutableStateOf(existing?.powerKw?.toString() ?: "") }
    var soc by remember { mutableStateOf(existing?.socPercent?.toString() ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = EmeraldAccent,
        unfocusedBorderColor = BorderGray,
        focusedLabelColor = EmeraldAccent
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NeutralBg)
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = if (unitId == 0) "НОВИЙ МОДУЛЬ СНЕ" else "РЕДАГУВАННЯ МОДУЛЯ #$unitId",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = EmeraldAccent
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceWhite)
                .border(1.dp, BorderGray, RectangleShape)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Назва модуля СНЕ") },
                supportingText = { Text("Мінімум 3 символи, наприклад: СНЕ-Блок Г4") },
                singleLine = true,
                shape = RectangleShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email відповідального") },
                supportingText = { Text("Формат: operator@domain.ua") },
                singleLine = true,
                shape = RectangleShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = pinCode,
                onValueChange = { pinCode = it },
                label = { Text("Пароль підтвердження") },
                supportingText = { Text("Щонайменше 6 символів для запису в БД") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                shape = RectangleShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = capacity,
                    onValueChange = { capacity = it },
                    label = { Text("Ємність (кВт·год)") },
                    singleLine = true,
                    shape = RectangleShape,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = power,
                    onValueChange = { power = it },
                    label = { Text("Потужність (кВт)") },
                    singleLine = true,
                    shape = RectangleShape,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = soc,
                onValueChange = { soc = it },
                label = { Text("Поточний SoC (%)") },
                supportingText = { Text("Ціле число від 0 до 100") },
                singleLine = true,
                shape = RectangleShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val err = viewModel.validateAndSaveUnit(
                            existingId = unitId,
                            name = name,
                            email = email,
                            pinCode = pinCode,
                            capacityText = capacity,
                            powerText = power,
                            socText = soc
                        )
                        if (err != null) {
                            errorMsg = err
                        } else {
                            onSaved("Збережено модуль: ${name.trim()}")
                        }
                    },
                    shape = RectangleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Зберегти")
                }
                OutlinedButton(
                    onClick = onCancel,
                    shape = RectangleShape,
                    border = BorderStroke(1.dp, EmeraldAccent),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Скасувати", color = EmeraldAccent)
                }
            }
        }

        val boxText = errorMsg ?: "Перевірка полів активна"
        val isErr = errorMsg != null
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (isErr) Color(0xFFFDECEC) else EmeraldSoft)
                .border(1.dp, if (isErr) ErrorRed else EmeraldAccent, RectangleShape)
                .padding(12.dp)
        ) {
            Text(
                text = boxText,
                fontSize = 13.sp,
                color = if (isErr) ErrorRed else EmeraldAccent,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun SummaryBox(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(NeutralBg)
            .border(1.dp, BorderGray, RectangleShape)
            .padding(10.dp)
    ) {
        Text(text = label, fontSize = 11.sp, color = TextSecondary)
        Text(text = value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = EmeraldAccent)
    }
}

@Composable
private fun UnitCard(unit: BatteryUnitEntity, onEdit: () -> Unit, onDelete: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceWhite)
            .border(1.dp, BorderGray, RectangleShape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(text = unit.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = EmeraldAccent)
        Text(
            text = "Ємність: ${unit.capacityKwh} кВт·год • Потужність: ${unit.powerKw} кВт • SoC: ${unit.socPercent}%",
            fontSize = 12.sp,
            color = TextPrimary
        )
        Text(text = "Оператор: ${unit.operatorEmail}", fontSize = 12.sp, color = TextSecondary)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onEdit,
                shape = RectangleShape,
                border = BorderStroke(1.dp, EmeraldAccent),
                modifier = Modifier.weight(1f)
            ) {
                Text("Редагувати", color = EmeraldAccent, fontSize = 12.sp)
            }
            OutlinedButton(
                onClick = onDelete,
                shape = RectangleShape,
                border = BorderStroke(1.dp, ErrorRed),
                modifier = Modifier.weight(1f)
            ) {
                Text("Видалити", color = ErrorRed, fontSize = 12.sp)
            }
        }
    }
}
