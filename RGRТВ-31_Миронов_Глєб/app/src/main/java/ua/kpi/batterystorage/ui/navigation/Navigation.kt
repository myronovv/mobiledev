package ua.kpi.batterystorage.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import ua.kpi.batterystorage.domain.repository.AlarmRepository
import ua.kpi.batterystorage.ui.AppViewModelFactory
import ua.kpi.batterystorage.ui.alarms.AlarmsScreen
import ua.kpi.batterystorage.ui.calculator.CalculatorScreen
import ua.kpi.batterystorage.ui.history.HistoryScreen
import ua.kpi.batterystorage.ui.monitor.MonitorScreen
import ua.kpi.batterystorage.ui.schedule.ScheduleScreen
import ua.kpi.batterystorage.ui.settings.SettingsScreen

/** Маршрути навігації. Перші п'ять — вкладки нижньої панелі (по одній на кожне завдання варіанту). */
enum class Screen(val route: String, val title: String, val label: String, val icon: ImageVector) {
    Monitor("monitor", "Моніторинг BESS", "Монітор", Icons.Filled.Home),
    Calculator("calculator", "Калькулятор параметрів", "Розрах.", Icons.Filled.Build),
    History("history", "Журнал і аналітика", "Журнал", Icons.AutoMirrored.Filled.List),
    Schedule("schedule", "Графік заряду за цінами", "Графік", Icons.Filled.DateRange),
    Alarms("alarms", "Тривоги та стан батареї", "Тривоги", Icons.Filled.Notifications),
    Settings("settings", "Налаштування", "Налаштування", Icons.Filled.Settings);

    companion object {
        val bottomTabs = listOf(Monitor, Calculator, History, Schedule, Alarms)
        fun fromRoute(route: String?) = entries.firstOrNull { it.route == route } ?: Monitor
    }
}

/** Кількість непідтверджених тривог для бейджа на вкладці. */
class RootViewModel(alarmRepository: AlarmRepository) : ViewModel() {
    val activeAlarms: StateFlow<Int> = alarmRepository.observeAlarms()
        .map { list -> list.count { !it.acknowledged } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
}

@Composable
fun BatteryStorageRoot(rootViewModel: RootViewModel = viewModel(factory = AppViewModelFactory.Factory)) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val current = Screen.fromRoute(backStack?.destination?.route)
    val alarms by rootViewModel.activeAlarms.collectAsStateWithLifecycle()

    AppScaffold(
        current = current,
        activeAlarms = alarms,
        onTabSelected = { navController.navigateToTab(it) },
        onOpenSettings = { navController.navigate(Screen.Settings.route) },
        onBack = { navController.popBackStack() }
    ) { padding ->
        NavHost(navController, startDestination = Screen.Monitor.route, modifier = Modifier.padding(padding)) {
            composable(Screen.Monitor.route) { MonitorScreen(onOpenAlarms = { navController.navigateToTab(Screen.Alarms) }) }
            composable(Screen.Calculator.route) { CalculatorScreen() }
            composable(Screen.History.route) { HistoryScreen() }
            composable(Screen.Schedule.route) { ScheduleScreen() }
            composable(Screen.Alarms.route) { AlarmsScreen() }
            composable(Screen.Settings.route) { SettingsScreen() }
        }
    }
}

/** Каркас застосунку: верхня панель із заголовком екрана та нижня навігаційна панель із вкладками. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScaffold(
    current: Screen,
    activeAlarms: Int,
    onTabSelected: (Screen) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
    content: @Composable (androidx.compose.foundation.layout.PaddingValues) -> Unit
) {
    val alarms = activeAlarms
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(current.title) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                navigationIcon = {
                    if (current == Screen.Settings) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                        }
                    }
                },
                actions = {
                    if (current != Screen.Settings) {
                        IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("open_settings")) {
                            Icon(Icons.Filled.Settings, contentDescription = "Налаштування")
                        }
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                Screen.bottomTabs.forEach { screen ->
                    NavigationBarItem(
                        selected = current == screen,
                        onClick = { onTabSelected(screen) },
                        icon = {
                            if (screen == Screen.Alarms && alarms > 0) {
                                BadgedBox(badge = { Badge { Text(alarms.toString()) } }) { Icon(screen.icon, contentDescription = null) }
                            } else {
                                Icon(screen.icon, contentDescription = null)
                            }
                        },
                        label = { Text(screen.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                        modifier = Modifier.testTag("tab_${screen.route}")
                    )
                }
            }
        }
    ) { padding -> content(padding) }
}

/** Перехід між вкладками без накопичення копій екранів у стеку зі збереженням їхнього стану. */
private fun NavHostController.navigateToTab(screen: Screen) = navigate(screen.route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}
