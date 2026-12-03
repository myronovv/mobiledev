package ua.kpi.iate.batterystorage.pw01

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BatteryStorageTheme {
                var authenticatedOperator by remember { mutableStateOf<String?>(null) }
                if (authenticatedOperator == null) {
                    AuthScreen(onAuthenticated = { operator ->
                        authenticatedOperator = operator
                    })
                } else {
                    StorageMonitorScreen(
                        operatorName = authenticatedOperator!!,
                        onLogout = { authenticatedOperator = null }
                    )
                }
            }
        }
    }
}
