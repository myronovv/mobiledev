package ua.kpi.iate.batterystorage.pw01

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

@Composable
fun AuthScreen(
    initialRegisterMode: Boolean = false,
    initialStatusMessage: String = "Очікування входу оператора СНЕ",
    initialIsError: Boolean = false,
    onAuthenticated: (String) -> Unit
) {
    var isRegisterMode by remember { mutableStateOf(initialRegisterMode) }
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var login by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf(initialStatusMessage) }
    var isError by remember { mutableStateOf(initialIsError) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = EmeraldAccent,
        unfocusedBorderColor = BorderGray,
        focusedLabelColor = EmeraldAccent,
        unfocusedLabelColor = TextSecondary
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NeutralBg)
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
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
                text = if (isRegisterMode) "РЕЄСТРАЦІЯ ОПЕРАТОРА СНЕ" else "АВТОРИЗАЦІЯ ОПЕРАТОРА СНЕ",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = EmeraldAccent
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Система накопичення енергії (Варіант 10)",
                fontSize = 13.sp,
                color = TextSecondary
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    isRegisterMode = false
                    isError = false
                    statusMessage = "Форма авторизації активна"
                },
                shape = RectangleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (!isRegisterMode) EmeraldAccent else SurfaceWhite,
                    contentColor = if (!isRegisterMode) Color.White else TextPrimary
                ),
                border = BorderStroke(1.dp, EmeraldAccent),
                modifier = Modifier.weight(1f)
            ) {
                Text("Вхід")
            }

            Button(
                onClick = {
                    isRegisterMode = true
                    isError = false
                    statusMessage = "Форма реєстрації активна"
                },
                shape = RectangleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRegisterMode) EmeraldAccent else SurfaceWhite,
                    contentColor = if (isRegisterMode) Color.White else TextPrimary
                ),
                border = BorderStroke(1.dp, EmeraldAccent),
                modifier = Modifier.weight(1f)
            ) {
                Text("Реєстрація")
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceWhite)
                .border(1.dp, BorderGray, RectangleShape)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isRegisterMode) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Ім'я оператора") },
                    singleLine = true,
                    shape = RectangleShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Електронна пошта") },
                    singleLine = true,
                    shape = RectangleShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = login,
                onValueChange = { login = it },
                label = { Text("Логін") },
                singleLine = true,
                shape = RectangleShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Пароль") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                shape = RectangleShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            if (isRegisterMode) {
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text("Підтвердження пароля") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    shape = RectangleShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            val canSubmit = if (isRegisterMode) {
                fullName.isNotBlank() && email.isNotBlank() && login.isNotBlank() && password.isNotBlank()
            } else {
                login.isNotBlank() && password.isNotBlank()
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val err = if (isRegisterMode) {
                            BatteryStorageCalculator.validateRegistration(
                                fullName, email, login, password, confirmPassword
                            )
                        } else {
                            BatteryStorageCalculator.validateLogin(login, password)
                        }
                        if (err != null) {
                            isError = true
                            statusMessage = err
                        } else {
                            isError = false
                            statusMessage = "Успішний вхід: $login"
                            onAuthenticated(if (isRegisterMode) fullName else login)
                        }
                    },
                    enabled = canSubmit || isError,
                    shape = RectangleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (isRegisterMode) "Зареєструватися" else "Увійти")
                }

                OutlinedButton(
                    onClick = {
                        val err = if (isRegisterMode) {
                            BatteryStorageCalculator.validateRegistration(
                                fullName, email, login, password, confirmPassword
                            )
                        } else {
                            BatteryStorageCalculator.validateLogin(login, password)
                        }
                        isError = err != null
                        statusMessage = err ?: "Дані коректні"
                    },
                    shape = RectangleShape,
                    border = BorderStroke(1.dp, EmeraldAccent),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Перевірити", color = EmeraldAccent)
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (isError) Color(0xFFFDECEC) else EmeraldSoft)
                .border(1.dp, if (isError) ErrorRed else EmeraldAccent, RectangleShape)
                .padding(12.dp)
        ) {
            Text(
                text = "Рядок стану: $statusMessage",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = if (isError) ErrorRed else EmeraldAccent
            )
        }
    }
}
