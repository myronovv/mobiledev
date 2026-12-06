package ua.kpi.batterystorage.data

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import ua.kpi.batterystorage.data.local.AppDatabase
import ua.kpi.batterystorage.data.local.TariffPriceEntity
import ua.kpi.batterystorage.data.repository.AlarmRepositoryImpl
import ua.kpi.batterystorage.data.repository.BatteryRepositoryImpl
import ua.kpi.batterystorage.domain.model.Alarm
import ua.kpi.batterystorage.domain.model.AlarmType
import ua.kpi.batterystorage.domain.model.BatteryConfig
import ua.kpi.batterystorage.domain.model.Severity
import ua.kpi.batterystorage.testutil.SampleData.reading

/** Інтеграційні тести Room (DAO + Repository) на базі в оперативній пам'яті (Robolectric). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class DatabaseTest {

    private lateinit var db: AppDatabase
    private lateinit var batteryRepo: BatteryRepositoryImpl
    private lateinit var alarmRepo: AlarmRepositoryImpl

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        batteryRepo = BatteryRepositoryImpl(db.readingDao(), db.configDao())
        alarmRepo = AlarmRepositoryImpl(db.alarmDao())
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun readings_areStoredAndFilteredByTime() = runTest {
        batteryRepo.addReadings((0..9).map { reading(1000L * it, 50.0 + it, 1.0) })
        assertEquals(10, batteryRepo.count())
        val since = batteryRepo.observeReadingsSince(5000).first()
        assertEquals(listOf(5000L, 6000L, 7000L, 8000L, 9000L), since.map { it.timestamp })
        assertEquals(59.0, batteryRepo.getLatest()!!.socPercent, 1e-9)
        assertEquals(9000L, batteryRepo.observeLatest().first()!!.timestamp)
    }

    @Test
    fun retention_deletesOldReadings() = runTest {
        batteryRepo.addReadings((0..9).map { reading(1000L * it, 50.0, 0.0) })
        batteryRepo.deleteOlderThan(7000)
        assertEquals(3, batteryRepo.count())
        batteryRepo.clearHistory()
        assertNull(batteryRepo.getLatest())
    }

    @Test
    fun config_defaultsUntilSaved_thenPersisted() = runTest {
        assertEquals(BatteryConfig(), batteryRepo.getConfig())
        val custom = BatteryConfig(name = "BESS-2", capacityKwh = 40.0)
        batteryRepo.saveConfig(custom)
        assertEquals(custom, batteryRepo.observeConfig().first())
        batteryRepo.saveConfig(custom.copy(maxTemperatureC = 50.0)) // upsert, а не другий рядок
        assertEquals(50.0, batteryRepo.getConfig().maxTemperatureC, 1e-9)
    }

    @Test(expected = IllegalArgumentException::class)
    fun config_invalidIsRejected() = runTest {
        batteryRepo.saveConfig(BatteryConfig(minSocPercent = 90.0, maxSocPercent = 80.0))
    }

    @Test
    fun alarms_activeTypesAndAcknowledge() = runTest {
        alarmRepo.add(Alarm(timestamp = 1, type = AlarmType.SOC_LOW, severity = Severity.WARNING, message = "a", value = 9.0))
        alarmRepo.add(Alarm(timestamp = 2, type = AlarmType.OVER_TEMPERATURE, severity = Severity.CRITICAL, message = "b", value = 47.0))
        assertEquals(setOf(AlarmType.SOC_LOW, AlarmType.OVER_TEMPERATURE), alarmRepo.activeTypes())

        val first = alarmRepo.observeAlarms().first().first { it.type == AlarmType.SOC_LOW }
        alarmRepo.acknowledge(first.id)
        assertEquals(setOf(AlarmType.OVER_TEMPERATURE), alarmRepo.activeTypes())

        alarmRepo.acknowledgeAll()
        assertTrue(alarmRepo.activeTypes().isEmpty())
        // Непідтверджені — вгорі списку, далі за часом у зворотному порядку.
        assertEquals(2, alarmRepo.observeAlarms().first().size)
    }

    @Test
    fun tariff_upsertReplacesByCompositeKey() = runTest {
        val dao = db.tariffDao()
        dao.upsertAll(listOf(TariffPriceEntity("PL", 0, 100.0, 1), TariffPriceEntity("PL", 3_600_000, 120.0, 1)))
        dao.upsertAll(listOf(TariffPriceEntity("PL", 0, 90.0, 2), TariffPriceEntity("HU", 0, 50.0, 2)))
        val pl = dao.range("PL", 0, 7_200_000)
        assertEquals(listOf(90.0, 120.0), pl.map { it.priceEurMwh })
        assertEquals(1, dao.range("HU", 0, 7_200_000).size)
    }
}
