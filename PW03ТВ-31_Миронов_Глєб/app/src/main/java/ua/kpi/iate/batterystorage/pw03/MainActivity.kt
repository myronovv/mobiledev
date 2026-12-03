package ua.kpi.iate.batterystorage.pw03

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import ua.kpi.iate.batterystorage.pw03.data.NetworkRepository
import ua.kpi.iate.batterystorage.pw03.network.AndroidNetworkChecker
import ua.kpi.iate.batterystorage.pw03.network.ApiClientFactory
import ua.kpi.iate.batterystorage.pw03.network.PrefsTokenStorage
import ua.kpi.iate.batterystorage.pw03.network.SimulatedNetworkFault
import ua.kpi.iate.batterystorage.pw03.ui.NetworkDashboardScreen
import ua.kpi.iate.batterystorage.pw03.ui.Pw03Theme
import ua.kpi.iate.batterystorage.pw03.viewmodel.NetworkViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        var currentFault = SimulatedNetworkFault.NONE
        val tokenStorage = PrefsTokenStorage(applicationContext)
        val api = ApiClientFactory.create(tokenStorage) { currentFault }
        val checker = AndroidNetworkChecker(applicationContext)
        val repository = NetworkRepository(api, tokenStorage, checker)
        val viewModel = NetworkViewModel(repository) { currentFault = it }

        setContent {
            Pw03Theme {
                NetworkDashboardScreen(viewModel = viewModel)
            }
        }
    }
}
