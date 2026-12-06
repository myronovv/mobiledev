package ua.kpi.batterystorage

import android.app.Application
import ua.kpi.batterystorage.di.AppContainer

class BatteryStorageApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.telemetryController.start()
    }
}
