package ua.kpi.batterystorage.di

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import ua.kpi.batterystorage.data.local.AppDatabase
import ua.kpi.batterystorage.data.remote.EnergyChartsApi
import ua.kpi.batterystorage.data.repository.AlarmRepositoryImpl
import ua.kpi.batterystorage.data.repository.BatteryRepositoryImpl
import ua.kpi.batterystorage.data.repository.TariffRepositoryImpl
import ua.kpi.batterystorage.data.telemetry.SimulatedTelemetryController
import ua.kpi.batterystorage.domain.repository.AlarmRepository
import ua.kpi.batterystorage.domain.repository.BatteryRepository
import ua.kpi.batterystorage.domain.repository.TariffRepository
import ua.kpi.batterystorage.domain.repository.TelemetryController

/**
 * Ручне впровадження залежностей (Service Locator): один контейнер на застосунок.
 * ViewModel отримують залежності через фабрики, тому в тестах їх легко підмінити фейками.
 */
class AppContainer(context: Context) {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val database: AppDatabase = AppDatabase.create(context)

    val batteryRepository: BatteryRepository = BatteryRepositoryImpl(database.readingDao(), database.configDao())
    val alarmRepository: AlarmRepository = AlarmRepositoryImpl(database.alarmDao())
    val tariffRepository: TariffRepository = TariffRepositoryImpl(EnergyChartsApi.create(), database.tariffDao())

    val telemetryController: TelemetryController =
        SimulatedTelemetryController(batteryRepository, alarmRepository, applicationScope)
}
