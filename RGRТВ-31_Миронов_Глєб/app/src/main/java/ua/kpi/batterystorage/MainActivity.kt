package ua.kpi.batterystorage

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import ua.kpi.batterystorage.ui.navigation.BatteryStorageRoot
import ua.kpi.batterystorage.ui.theme.BatteryStorageTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BatteryStorageTheme {
                BatteryStorageRoot()
            }
        }
    }
}
