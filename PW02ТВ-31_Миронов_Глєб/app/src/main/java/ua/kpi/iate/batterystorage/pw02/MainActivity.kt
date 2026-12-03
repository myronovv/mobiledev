package ua.kpi.iate.batterystorage.pw02

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ua.kpi.iate.batterystorage.pw02.data.BatteryStorageDatabase
import ua.kpi.iate.batterystorage.pw02.data.LocalRoomDataSource
import ua.kpi.iate.batterystorage.pw02.data.RemoteFallbackDataSource
import ua.kpi.iate.batterystorage.pw02.data.StorageRepository
import ua.kpi.iate.batterystorage.pw02.ui.MainMenuScreen
import ua.kpi.iate.batterystorage.pw02.ui.Pw02Theme
import ua.kpi.iate.batterystorage.pw02.ui.UnitFormScreen
import ua.kpi.iate.batterystorage.pw02.ui.UnitsListScreen
import ua.kpi.iate.batterystorage.pw02.viewmodel.StorageViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dao = BatteryStorageDatabase.getInstance(applicationContext).batteryUnitDao()
        val repository = StorageRepository(LocalRoomDataSource(dao), RemoteFallbackDataSource())
        val viewModel = StorageViewModel(repository)

        setContent {
            Pw02Theme {
                val navController = rememberNavController()
                var lastActionNote by remember { mutableStateOf("") }

                NavHost(navController = navController, startDestination = "menu") {
                    composable("menu") {
                        MainMenuScreen(
                            viewModel = viewModel,
                            lastActionNote = lastActionNote,
                            onOpenUnits = { navController.navigate("units") },
                            onOpenForm = { id -> navController.navigate("form/$id") }
                        )
                    }
                    composable("units") {
                        UnitsListScreen(
                            viewModel = viewModel,
                            onEditUnit = { id -> navController.navigate("form/$id") },
                            onBackToMenu = { note ->
                                lastActionNote = note
                                navController.popBackStack()
                            }
                        )
                    }
                    composable(
                        route = "form/{unitId}",
                        arguments = listOf(navArgument("unitId") { type = NavType.IntType })
                    ) { backStackEntry ->
                        val unitId = backStackEntry.arguments?.getInt("unitId") ?: 0
                        UnitFormScreen(
                            viewModel = viewModel,
                            unitId = unitId,
                            onSaved = { note ->
                                lastActionNote = note
                                navController.popBackStack("menu", inclusive = false)
                            },
                            onCancel = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
