package ua.kpi.batterystorage.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import ua.kpi.batterystorage.data.local.AlarmDao
import ua.kpi.batterystorage.data.local.AlarmEntity
import ua.kpi.batterystorage.data.local.BatteryConfigEntity
import ua.kpi.batterystorage.data.local.BatteryReadingEntity
import ua.kpi.batterystorage.data.local.ConfigDao
import ua.kpi.batterystorage.data.local.ReadingDao
import ua.kpi.batterystorage.domain.model.Alarm
import ua.kpi.batterystorage.domain.model.AlarmType
import ua.kpi.batterystorage.domain.model.BatteryConfig
import ua.kpi.batterystorage.domain.model.BatteryReading
import ua.kpi.batterystorage.domain.repository.AlarmRepository
import ua.kpi.batterystorage.domain.repository.BatteryRepository

class BatteryRepositoryImpl(
    private val readingDao: ReadingDao,
    private val configDao: ConfigDao
) : BatteryRepository {

    override fun observeConfig(): Flow<BatteryConfig> =
        configDao.observe().map { it?.toDomain() ?: BatteryConfig() }.distinctUntilChanged()

    override suspend fun getConfig(): BatteryConfig = configDao.get()?.toDomain() ?: BatteryConfig()

    override suspend fun saveConfig(config: BatteryConfig) {
        val errors = config.validate()
        require(errors.isEmpty()) { errors.joinToString("; ") }
        configDao.upsert(BatteryConfigEntity.from(config))
    }

    override fun observeReadingsSince(fromMs: Long): Flow<List<BatteryReading>> =
        readingDao.observeSince(fromMs).map { list -> list.map { it.toDomain() } }

    override fun observeLatest(): Flow<BatteryReading?> = readingDao.observeLatest().map { it?.toDomain() }

    override suspend fun getLatest(): BatteryReading? = readingDao.latest()?.toDomain()

    override suspend fun addReading(reading: BatteryReading) {
        readingDao.insert(BatteryReadingEntity.from(reading))
    }

    override suspend fun addReadings(readings: List<BatteryReading>) {
        readingDao.insertAll(readings.map(BatteryReadingEntity::from))
    }

    override suspend fun deleteOlderThan(timestampMs: Long) {
        readingDao.deleteOlderThan(timestampMs)
    }

    override suspend fun clearHistory() = readingDao.clear()

    override suspend fun count(): Int = readingDao.count()
}

class AlarmRepositoryImpl(private val dao: AlarmDao) : AlarmRepository {
    override fun observeAlarms(): Flow<List<Alarm>> = dao.observeAll().map { list -> list.map { it.toDomain() } }
    override suspend fun activeTypes(): Set<AlarmType> = dao.activeTypes().toSet()
    override suspend fun add(alarm: Alarm) {
        dao.insert(AlarmEntity.from(alarm))
    }
    override suspend fun acknowledge(id: Long) = dao.acknowledge(id)
    override suspend fun acknowledgeAll() = dao.acknowledgeAll()
    override suspend fun clear() = dao.clear()
}
