package ua.kpi.iate.batterystorage.pw04.data

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlin.random.Random

data class BatteryStation(
    val id: String,
    val name: String,
    val type: String,
    val powerKw: Double,
    val capacityKwh: Double,
    val shortDescription: String,
    val latitude: Double,
    val longitude: Double
)

data class LiveTelemetryReading(
    val voltageV: Double,
    val currentA: Double,
    val temperatureC: Double,
    val powerKw: Double
)

object StorageFlowDataSource {
    fun telemetryStream(simulateFault: Boolean = false): Flow<LiveTelemetryReading> = flow {
        var tick = 0
        while (true) {
            tick++
            if (simulateFault && tick >= 2) {
                throw IllegalStateException("Збій датчика шини DC")
            }
            val voltage = 735.0 + Random.nextDouble(-8.0, 12.0)
            val current = 55.0 + Random.nextDouble(-15.0, 25.0)
            val temp = 25.0 + Random.nextDouble(0.0, 9.0)
            emit(Triple(voltage, current, temp))
            delay(1500L)
        }
    }
        .filter { (_, current, _) -> current > 0.0 }
        .map { (v, c, t) ->
            val pwr = ((v * c) / 1000.0 * 10.0).toInt() / 10.0
            LiveTelemetryReading(
                voltageV = (v * 10.0).toInt() / 10.0,
                currentA = (c * 10.0).toInt() / 10.0,
                temperatureC = (t * 10.0).toInt() / 10.0,
                powerKw = pwr
            )
        }
        .catch {
            emit(LiveTelemetryReading(0.0, 0.0, 0.0, 0.0))
        }

    fun defaultStations(): List<BatteryStation> = listOf(
        BatteryStation(
            "ST-01",
            "СНЕ КПІ-Корпус 5",
            "LiFePO4",
            120.0,
            400.0,
            "Акумуляторна підстанція резервування навчального кластера",
            50.4495,
            30.4612
        ),
        BatteryStation(
            "ST-02",
            "СНЕ Солом'янська",
            "Li-Ion NMC",
            85.0,
            220.0,
            "Піковий балансувальник навантаження міської мережі",
            50.4332,
            30.4785
        ),
        BatteryStation(
            "ST-03",
            "СНЕ Шулявка-Північ",
            "Flow",
            200.0,
            800.0,
            "Ванадієвий проточний накопичувач тривалого розряду",
            50.4560,
            30.4450
        ),
        BatteryStation(
            "ST-04",
            "СНЕ Політехнічний парк",
            "LiFePO4",
            60.0,
            180.0,
            "Локальний буфер живлення освітлення та датчиків",
            50.4525,
            30.4690
        )
    )
}
