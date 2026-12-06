package ua.kpi.batterystorage.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import ua.kpi.batterystorage.domain.model.AlarmType

@Dao
interface ReadingDao {
    @Insert
    suspend fun insert(reading: BatteryReadingEntity): Long

    @Insert
    suspend fun insertAll(readings: List<BatteryReadingEntity>)

    @Query("SELECT * FROM battery_readings WHERE timestamp >= :fromMs ORDER BY timestamp ASC")
    fun observeSince(fromMs: Long): Flow<List<BatteryReadingEntity>>

    @Query("SELECT * FROM battery_readings ORDER BY timestamp DESC LIMIT 1")
    fun observeLatest(): Flow<BatteryReadingEntity?>

    @Query("SELECT * FROM battery_readings ORDER BY timestamp DESC LIMIT 1")
    suspend fun latest(): BatteryReadingEntity?

    @Query("DELETE FROM battery_readings WHERE timestamp < :timestampMs")
    suspend fun deleteOlderThan(timestampMs: Long): Int

    @Query("DELETE FROM battery_readings")
    suspend fun clear()

    @Query("SELECT COUNT(*) FROM battery_readings")
    suspend fun count(): Int
}

@Dao
interface AlarmDao {
    @Insert
    suspend fun insert(alarm: AlarmEntity): Long

    @Query("SELECT * FROM alarms ORDER BY acknowledged ASC, timestamp DESC LIMIT 200")
    fun observeAll(): Flow<List<AlarmEntity>>

    @Query("SELECT DISTINCT type FROM alarms WHERE acknowledged = 0")
    suspend fun activeTypes(): List<AlarmType>

    @Query("UPDATE alarms SET acknowledged = 1 WHERE id = :id")
    suspend fun acknowledge(id: Long)

    @Query("UPDATE alarms SET acknowledged = 1 WHERE acknowledged = 0")
    suspend fun acknowledgeAll()

    @Query("DELETE FROM alarms")
    suspend fun clear()
}

@Dao
interface ConfigDao {
    @Query("SELECT * FROM battery_config WHERE id = 1")
    fun observe(): Flow<BatteryConfigEntity?>

    @Query("SELECT * FROM battery_config WHERE id = 1")
    suspend fun get(): BatteryConfigEntity?

    @Upsert
    suspend fun upsert(config: BatteryConfigEntity)
}

@Dao
interface TariffDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(prices: List<TariffPriceEntity>)

    @Query("SELECT * FROM tariff_prices WHERE zone = :zone AND startEpochMs >= :fromMs AND startEpochMs < :toMs ORDER BY startEpochMs")
    suspend fun range(zone: String, fromMs: Long, toMs: Long): List<TariffPriceEntity>
}
