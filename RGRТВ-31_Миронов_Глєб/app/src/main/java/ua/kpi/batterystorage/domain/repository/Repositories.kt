package ua.kpi.batterystorage.domain.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import ua.kpi.batterystorage.domain.model.Alarm
import ua.kpi.batterystorage.domain.model.AlarmType
import ua.kpi.batterystorage.domain.model.BatteryConfig
import ua.kpi.batterystorage.domain.model.BatteryReading
import ua.kpi.batterystorage.domain.model.ControlMode
import ua.kpi.batterystorage.domain.model.PriceSeries

/** Доступ до конфігурації та журналу телеметрії. */
interface BatteryRepository {
    fun observeConfig(): Flow<BatteryConfig>
    suspend fun getConfig(): BatteryConfig
    suspend fun saveConfig(config: BatteryConfig)

    fun observeReadingsSince(fromMs: Long): Flow<List<BatteryReading>>
    fun observeLatest(): Flow<BatteryReading?>
    suspend fun getLatest(): BatteryReading?
    suspend fun addReading(reading: BatteryReading)
    suspend fun addReadings(readings: List<BatteryReading>)
    suspend fun deleteOlderThan(timestampMs: Long)
    suspend fun clearHistory()
    suspend fun count(): Int
}

/** Журнал тривог. */
interface AlarmRepository {
    fun observeAlarms(): Flow<List<Alarm>>
    suspend fun activeTypes(): Set<AlarmType>
    suspend fun add(alarm: Alarm)
    suspend fun acknowledge(id: Long)
    suspend fun acknowledgeAll()
    suspend fun clear()
}

/** Ціни ринку «на добу наперед» (мережа → кеш Room → типовий профіль). */
interface TariffRepository {
    suspend fun loadPrices(zone: String, fromMs: Long, hours: Int = 24, forceRefresh: Boolean = false): PriceSeries
}

/** Стан керування накопичувачем. */
data class ControlState(
    val running: Boolean = false,
    val mode: ControlMode = ControlMode.AUTO,
    val setpointKw: Double = 3.0,
    /** Остання помилка опитування (null — зв'язок у нормі). */
    val error: String? = null
)

/**
 * Джерело телеметрії та канал керування накопичувачем.
 * Реалізація — симулятор; за потреби може бути замінена клієнтом MQTT/Modbus.
 */
interface TelemetryController {
    val control: StateFlow<ControlState>
    val modelTimeMs: StateFlow<Long>
    fun start()
    fun stop()
    fun setMode(mode: ControlMode)
    fun setSetpoint(kw: Double)
}
