package ua.kpi.iate.batterystorage.pw05

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ua.kpi.iate.batterystorage.pw05.notifications.AlertCategory
import ua.kpi.iate.batterystorage.pw05.sensors.SensorMath

class SensorsChartsTest {
    @Test
    fun sensorMathComputesTotalAccelerationAndTilt() {
        val (total, tilt) = SensorMath.computeMetrics(2.0f, 0.0f, 9.81f)
        assertTrue(total > 9.9f)
        assertEquals(18.0f, tilt, 0.1f)
    }

    @Test
    fun alertCategoriesHaveDistinctChannels() {
        val ids = AlertCategory.entries.map { it.channelId }.toSet()
        assertEquals(3, ids.size)
    }
}
