package ua.kpi.iate.batterystorage.pw04

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ua.kpi.iate.batterystorage.pw04.ui.Pw04Theme
import ua.kpi.iate.batterystorage.pw04.ui.StationDetailScreen
import ua.kpi.iate.batterystorage.pw04.ui.StationsMainScreen
import ua.kpi.iate.batterystorage.pw04.viewmodel.FlowMapViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val viewModel = FlowMapViewModel()

        setContent {
            Pw04Theme {
                val navController = rememberNavController()
                NavHost(navController = navController, startDestination = "main") {
                    composable("main") {
                        StationsMainScreen(
                            viewModel = viewModel,
                            onOpenDetails = { stationId ->
                                navController.navigate("detail/$stationId")
                            }
                        )
                    }
                    composable(
                        route = "detail/{stationId}",
                        arguments = listOf(navArgument("stationId") { type = NavType.StringType })
                    ) { entry ->
                        val id = entry.arguments?.getString("stationId") ?: ""
                        StationDetailScreen(
                            station = viewModel.getStationById(id),
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
