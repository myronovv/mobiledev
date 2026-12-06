package ua.kpi.batterystorage.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ua.kpi.batterystorage.BatteryStorageApp
import ua.kpi.batterystorage.di.AppContainer
import ua.kpi.batterystorage.ui.alarms.AlarmsViewModel
import ua.kpi.batterystorage.ui.calculator.CalculatorViewModel
import ua.kpi.batterystorage.ui.history.HistoryViewModel
import ua.kpi.batterystorage.ui.monitor.MonitorViewModel
import ua.kpi.batterystorage.ui.navigation.RootViewModel
import ua.kpi.batterystorage.ui.schedule.ScheduleViewModel
import ua.kpi.batterystorage.ui.settings.SettingsViewModel

/** Фабрика всіх ViewModel застосунку: бере залежності з [AppContainer]. */
object AppViewModelFactory {
    private fun CreationExtras.container(): AppContainer =
        (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as BatteryStorageApp).container

    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer { RootViewModel(container().alarmRepository) }
        initializer {
            val c = container()
            MonitorViewModel(c.telemetryController, c.batteryRepository, c.alarmRepository)
        }
        initializer { CalculatorViewModel(container().batteryRepository) }
        initializer { HistoryViewModel(container().batteryRepository) }
        initializer {
            val c = container()
            ScheduleViewModel(c.tariffRepository, c.batteryRepository)
        }
        initializer {
            val c = container()
            AlarmsViewModel(c.alarmRepository, c.batteryRepository)
        }
        initializer { SettingsViewModel(container().batteryRepository) }
    }
}
