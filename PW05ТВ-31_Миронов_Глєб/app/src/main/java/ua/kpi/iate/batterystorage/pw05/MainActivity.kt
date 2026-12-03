package ua.kpi.iate.batterystorage.pw05

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import ua.kpi.iate.batterystorage.pw05.notifications.StorageNotificationHelper
import ua.kpi.iate.batterystorage.pw05.sensors.StorageSensorManager
import ua.kpi.iate.batterystorage.pw05.ui.Pw05Theme
import ua.kpi.iate.batterystorage.pw05.ui.SensorsAndChartsScreen

class MainActivity : ComponentActivity() {
    private lateinit var sensorManager: StorageSensorManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sensorManager = StorageSensorManager(applicationContext)
        val notificationHelper = StorageNotificationHelper(applicationContext)

        setContent {
            Pw05Theme {
                SensorsAndChartsScreen(
                    sensorManager = sensorManager,
                    notificationHelper = notificationHelper
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        sensorManager.start()
    }

    override fun onPause() {
        super.onPause()
        sensorManager.stop()
    }
}
