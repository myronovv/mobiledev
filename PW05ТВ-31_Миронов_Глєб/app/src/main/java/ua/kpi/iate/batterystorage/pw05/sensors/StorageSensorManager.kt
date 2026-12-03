package ua.kpi.iate.batterystorage.pw05.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.sqrt

data class MultiSensorState(
    val accelX: Float = 0.4f,
    val accelY: Float = 0.2f,
    val accelZ: Float = 9.8f,
    val lightLux: Float = 340f,
    val gyroZ: Float = 0.02f,
    val tiltAngleDeg: Float = 2.4f,
    val totalAccel: Float = 9.81f
)

object SensorMath {
    fun computeMetrics(ax: Float, ay: Float, az: Float): Pair<Float, Float> {
        val total = sqrt(ax * ax + ay * ay + az * az)
        val tilt = abs(ax) * 9.0f + abs(ay) * 4.5f
        return total to tilt.coerceIn(0f, 90f)
    }
}

class StorageSensorManager(context: Context) : SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)
    private val gyroSensor = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    private val _state = MutableStateFlow(MultiSensorState())
    val state: StateFlow<MultiSensorState> = _state.asStateFlow()

    fun start() {
        accelSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
        lightSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
        gyroSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    fun simulateStep(ax: Float, ay: Float, lux: Float) {
        val az = 9.81f
        val (total, tilt) = SensorMath.computeMetrics(ax, ay, az)
        _state.value = _state.value.copy(
            accelX = ax,
            accelY = ay,
            accelZ = az,
            lightLux = lux,
            tiltAngleDeg = tilt,
            totalAccel = total
        )
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        val cur = _state.value
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                val ax = event.values[0]
                val ay = event.values[1]
                val az = event.values[2]
                val (total, tilt) = SensorMath.computeMetrics(ax, ay, az)
                _state.value = cur.copy(
                    accelX = ax,
                    accelY = ay,
                    accelZ = az,
                    tiltAngleDeg = tilt,
                    totalAccel = total
                )
            }
            Sensor.TYPE_LIGHT -> {
                _state.value = cur.copy(lightLux = event.values[0])
            }
            Sensor.TYPE_GYROSCOPE -> {
                _state.value = cur.copy(gyroZ = event.values[2])
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
    }
}
