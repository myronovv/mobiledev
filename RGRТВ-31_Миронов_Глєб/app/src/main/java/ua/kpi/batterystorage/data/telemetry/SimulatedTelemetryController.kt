package ua.kpi.batterystorage.data.telemetry

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import ua.kpi.batterystorage.domain.logic.AlarmCandidate
import ua.kpi.batterystorage.domain.logic.AlarmEvaluator
import ua.kpi.batterystorage.domain.logic.BatterySimulator
import ua.kpi.batterystorage.domain.model.Alarm
import ua.kpi.batterystorage.domain.model.AlarmType
import ua.kpi.batterystorage.domain.model.BatteryConfig
import ua.kpi.batterystorage.domain.model.BatteryReading
import ua.kpi.batterystorage.domain.model.ControlMode
import ua.kpi.batterystorage.domain.repository.AlarmRepository
import ua.kpi.batterystorage.domain.repository.BatteryRepository
import ua.kpi.batterystorage.domain.repository.ControlState
import ua.kpi.batterystorage.domain.repository.TelemetryController
import java.util.TimeZone
import kotlin.random.Random

/**
 * Завдання 1. Джерело телеметрії та керування накопичувачем (на основі [BatterySimulator]).
 *
 * Кожні [tickMillis] мс реального часу модель робить крок у [modelStepSeconds] с модельного часу
 * (прискорення 30×), результат записується в Room і перевіряється [AlarmEvaluator].
 * Працює в області застосунку, тому журнал наповнюється незалежно від відкритого екрана.
 */
class SimulatedTelemetryController(
    private val batteryRepository: BatteryRepository,
    private val alarmRepository: AlarmRepository,
    private val scope: CoroutineScope,
    private val tickMillis: Long = 2_000L,
    private val modelStepSeconds: Double = 60.0,
    private val clock: () -> Long = System::currentTimeMillis,
    private val random: Random = Random.Default,
    private val timeZone: TimeZone = TimeZone.getDefault()
) : TelemetryController {

    private val _control = MutableStateFlow(ControlState())
    override val control: StateFlow<ControlState> = _control.asStateFlow()

    private val _modelTime = MutableStateFlow(clock())
    override val modelTimeMs: StateFlow<Long> = _modelTime.asStateFlow()

    private var job: Job? = null

    override fun start() {
        if (job?.isActive == true) return
        _control.update { it.copy(running = true) }
        job = scope.launch { runLoop() }
    }

    override fun stop() {
        job?.cancel()
        job = null
        _control.update { it.copy(running = false) }
    }

    override fun setMode(mode: ControlMode) = _control.update { it.copy(mode = mode) }

    override fun setSetpoint(kw: Double) = _control.update { it.copy(setpointKw = kw.coerceIn(0.0, MAX_SETPOINT_KW)) }

    private suspend fun CoroutineScope.runLoop() {
        var config = BatteryConfig()
        var time = clock()
        var simulator = BatterySimulator(config, 60.0, BatterySimulator.AMBIENT_C, random, timeZone)
        val initialized = guarded {
            ensureSeeded()
            config = batteryRepository.getConfig()
            val last = batteryRepository.getLatest()
            time = last?.timestamp ?: clock()
            simulator = BatterySimulator(config, last?.socPercent ?: 60.0, last?.temperatureC ?: BatterySimulator.AMBIENT_C, random, timeZone)
        }
        if (!initialized) {
            _control.update { it.copy(running = false) }
            return
        }
        var tick = 0L
        while (isActive) {
            guarded {
                val fresh = batteryRepository.getConfig()
                if (fresh != config) {
                    // Нові налаштування — перезапускаємо модель, зберігаючи поточний SoC і температуру.
                    config = fresh
                    simulator = BatterySimulator(config, simulator.socPercent, simulator.temperatureC, random, timeZone)
                }
                time += (modelStepSeconds * 1000).toLong()
                val c = _control.value
                val reading = simulator.step(time, modelStepSeconds, c.mode, c.setpointKw)
                batteryRepository.addReading(reading)
                _modelTime.value = time
                registerAlarms(AlarmEvaluator(config).evaluate(reading), reading, alarmRepository.activeTypes())
                if (++tick % CLEANUP_EVERY_TICKS == 0L) batteryRepository.deleteOlderThan(time - RETENTION_MS)
            }
            delay(tickMillis)
        }
    }

    /**
     * Виконує крок опитування; помилка (наприклад, збій запису в БД) не «вбиває» цикл і застосунок,
     * а показується користувачу в [ControlState.error]. Скасування корутини пропускається далі.
     */
    private suspend fun guarded(block: suspend () -> Unit): Boolean = try {
        block()
        if (_control.value.error != null) _control.update { it.copy(error = null) }
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        _control.update { it.copy(error = "Помилка опитування BMS: ${e.message ?: e.javaClass.simpleName}") }
        false
    }

    private suspend fun registerAlarms(candidates: List<AlarmCandidate>, reading: BatteryReading, active: Set<AlarmType>): Set<AlarmType> {
        val fresh = AlarmEvaluator.filterNew(candidates, active)
        fresh.forEach {
            alarmRepository.add(Alarm(timestamp = reading.timestamp, type = it.type, severity = it.severity, message = it.message, value = it.value))
        }
        return active + fresh.map { it.type }
    }

    /** Під час першого запуску генерує історію за [SEED_HOURS] год (крок 5 хв), щоб журнал не був порожнім. */
    suspend fun ensureSeeded() {
        if (batteryRepository.count() > 0) return
        val config: BatteryConfig = batteryRepository.getConfig()
        val step = 300.0
        val points = (SEED_HOURS * 3600 / step).toInt()
        val end = clock()
        val start = end - (points * step * 1000).toLong()
        val simulator = BatterySimulator(config, 55.0, BatterySimulator.AMBIENT_C, random, timeZone)
        val evaluator = AlarmEvaluator(config)
        var active = alarmRepository.activeTypes()
        val readings = (1..points).map { k ->
            val r = simulator.step(start + (k * step * 1000).toLong(), step, ControlMode.AUTO, 0.0)
            active = registerAlarms(evaluator.evaluate(r), r, active)
            r
        }
        batteryRepository.addReadings(readings)
        _modelTime.value = end
    }

    companion object {
        const val MAX_SETPOINT_KW = 8.0
        const val SEED_HOURS = 48
        const val RETENTION_MS = 7L * 24 * 3_600_000L
        const val CLEANUP_EVERY_TICKS = 100L
    }
}
