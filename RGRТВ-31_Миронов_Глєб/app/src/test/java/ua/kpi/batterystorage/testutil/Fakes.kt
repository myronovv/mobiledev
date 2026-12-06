package ua.kpi.batterystorage.testutil

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import ua.kpi.batterystorage.domain.model.Alarm
import ua.kpi.batterystorage.domain.model.AlarmType
import ua.kpi.batterystorage.domain.model.BatteryConfig
import ua.kpi.batterystorage.domain.model.BatteryReading
import ua.kpi.batterystorage.domain.model.ControlMode
import ua.kpi.batterystorage.domain.model.PriceSeries
import ua.kpi.batterystorage.domain.repository.AlarmRepository
import ua.kpi.batterystorage.domain.repository.BatteryRepository
import ua.kpi.batterystorage.domain.repository.ControlState
import ua.kpi.batterystorage.domain.repository.TariffRepository
import ua.kpi.batterystorage.domain.repository.TelemetryController

/** Підміняє Dispatchers.Main тестовим диспетчером (viewModelScope працює на Main). */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(val dispatcher: TestDispatcher = UnconfinedTestDispatcher()) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}

class FakeBatteryRepository(config: BatteryConfig = BatteryConfig()) : BatteryRepository {
    val configFlow = MutableStateFlow(config)
    val readings = MutableStateFlow<List<BatteryReading>>(emptyList())

    override fun observeConfig(): Flow<BatteryConfig> = configFlow
    override suspend fun getConfig() = configFlow.value
    override suspend fun saveConfig(config: BatteryConfig) {
        require(config.validate().isEmpty())
        configFlow.value = config
    }
    override fun observeReadingsSince(fromMs: Long): Flow<List<BatteryReading>> =
        readings.map { list -> list.filter { it.timestamp >= fromMs }.sortedBy { it.timestamp } }
    override fun observeLatest(): Flow<BatteryReading?> = readings.map { list -> list.maxByOrNull { it.timestamp } }
    override suspend fun getLatest() = readings.value.maxByOrNull { it.timestamp }
    /** Імітація збою сховища (наприклад, закінчилося місце на диску). */
    var failOnWrite = false

    override suspend fun addReading(reading: BatteryReading) {
        if (failOnWrite) throw IllegalStateException("disk full")
        readings.update { it + reading }
    }
    override suspend fun addReadings(readings: List<BatteryReading>) = this.readings.update { it + readings }
    override suspend fun deleteOlderThan(timestampMs: Long) = readings.update { list -> list.filter { it.timestamp >= timestampMs } }
    override suspend fun clearHistory() { readings.value = emptyList() }
    override suspend fun count() = readings.value.size
}

class FakeAlarmRepository : AlarmRepository {
    val alarms = MutableStateFlow<List<Alarm>>(emptyList())
    private var nextId = 1L

    override fun observeAlarms(): Flow<List<Alarm>> = alarms
    override suspend fun activeTypes(): Set<AlarmType> = alarms.value.filter { !it.acknowledged }.map { it.type }.toSet()
    override suspend fun add(alarm: Alarm) = alarms.update { it + alarm.copy(id = nextId++) }
    override suspend fun acknowledge(id: Long) = alarms.update { list -> list.map { if (it.id == id) it.copy(acknowledged = true) else it } }
    override suspend fun acknowledgeAll() = alarms.update { list -> list.map { it.copy(acknowledged = true) } }
    override suspend fun clear() { alarms.value = emptyList() }
}

class FakeTariffRepository(var series: PriceSeries) : TariffRepository {
    var calls = 0
    var lastZone: String? = null
    override suspend fun loadPrices(zone: String, fromMs: Long, hours: Int, forceRefresh: Boolean): PriceSeries {
        calls++
        lastZone = zone
        return series.copy(zone = zone)
    }
}

class FakeTelemetryController : TelemetryController {
    private val _control = MutableStateFlow(ControlState())
    override val control: StateFlow<ControlState> = _control.asStateFlow()
    override val modelTimeMs: StateFlow<Long> = MutableStateFlow(0L)
    override fun start() = _control.update { it.copy(running = true) }
    override fun stop() = _control.update { it.copy(running = false) }
    override fun setMode(mode: ControlMode) = _control.update { it.copy(mode = mode) }
    override fun setSetpoint(kw: Double) = _control.update { it.copy(setpointKw = kw) }
}
