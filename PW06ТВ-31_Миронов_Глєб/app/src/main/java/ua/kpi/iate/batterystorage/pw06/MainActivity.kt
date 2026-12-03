package ua.kpi.iate.batterystorage.pw06

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import ua.kpi.iate.batterystorage.pw06.data.StorageFileRepository
import ua.kpi.iate.batterystorage.pw06.monitor.DeviceResourceMonitor
import ua.kpi.iate.batterystorage.pw06.ui.Pw06DashboardScreen
import ua.kpi.iate.batterystorage.pw06.ui.Pw06Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val fileRepo = StorageFileRepository(applicationContext)
        val resourceMonitor = DeviceResourceMonitor(applicationContext)

        setContent {
            Pw06Theme(darkTheme = false) {
                Pw06DashboardScreen(
                    fileRepo = fileRepo,
                    resourceMonitor = resourceMonitor
                )
            }
        }
    }
}
