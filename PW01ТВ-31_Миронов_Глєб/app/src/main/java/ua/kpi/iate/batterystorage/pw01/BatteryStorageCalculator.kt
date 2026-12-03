package ua.kpi.iate.batterystorage.pw01

import kotlin.math.roundToInt
import kotlin.random.Random

enum class StorageMode(val title: String) {
    CHARGE("Заряд"),
    DISCHARGE("Розряд"),
    STANDBY("Очікування")
}

data class StorageMetrics(
    val socPercent: Int,
    val powerKw: Double,
    val voltageV: Double,
    val nominalCapacityKwh: Double,
    val availableEnergyKwh: Double,
    val autonomyHours: Double,
    val cycleEfficiencyPercent: Double
)

object BatteryStorageCalculator {
    fun calculateMetrics(
        socPercent: Int,
        nominalCapacityKwh: Double,
        loadPowerKw: Double,
        mode: StorageMode
    ): StorageMetrics {
        val clampedSoc = socPercent.coerceIn(5, 100)
        val availableEnergy = (nominalCapacityKwh * clampedSoc / 100.0 * 100.0).roundToInt() / 100.0
        val effectivePower = when (mode) {
            StorageMode.CHARGE -> loadPowerKw
            StorageMode.DISCHARGE -> loadPowerKw
            StorageMode.STANDBY -> 0.2
        }
        val autonomy = if (effectivePower > 0.0) {
            (availableEnergy / effectivePower * 10.0).roundToInt() / 10.0
        } else {
            0.0
        }
        val voltage = 720.0 + (clampedSoc - 50) * 0.85
        val efficiency = when (mode) {
            StorageMode.CHARGE -> 94.2
            StorageMode.DISCHARGE -> 92.8
            StorageMode.STANDBY -> 99.1
        }
        return StorageMetrics(
            socPercent = clampedSoc,
            powerKw = (effectivePower * 10.0).roundToInt() / 10.0,
            voltageV = (voltage * 10.0).roundToInt() / 10.0,
            nominalCapacityKwh = nominalCapacityKwh,
            availableEnergyKwh = availableEnergy,
            autonomyHours = autonomy,
            cycleEfficiencyPercent = efficiency
        )
    }

    fun generateNextTelemetry(mode: StorageMode, nominalCapacityKwh: Double): StorageMetrics {
        val soc = Random.nextInt(18, 98)
        val power = Random.nextDouble(12.0, 85.0)
        return calculateMetrics(soc, nominalCapacityKwh, power, mode)
    }

    fun validateLogin(login: String, password: String): String? {
        if (login.isBlank()) return "Помилка: введіть логін оператора"
        if (password.length < 4) return "Помилка: пароль має містити щонайменше 4 символи"
        return null
    }

    fun validateRegistration(
        fullName: String,
        email: String,
        login: String,
        password: String,
        confirmPassword: String
    ): String? {
        if (fullName.isBlank()) return "Помилка: вкажіть ім'я оператора"
        if (!email.contains("@") || !email.contains(".")) return "Помилка: некоректний формат електронної пошти"
        if (login.isBlank()) return "Помилка: введіть логін"
        if (password.length < 6) return "Помилка: пароль має містити щонайменше 6 символів"
        if (password != confirmPassword) return "Помилка: паролі не співпадають"
        return null
    }
}
