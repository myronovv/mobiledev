package ua.kpi.batterystorage.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import ua.kpi.batterystorage.domain.model.AlarmType
import ua.kpi.batterystorage.domain.model.Severity

/** Перетворення enum ↔ рядок для збереження в SQLite. */
class Converters {
    @TypeConverter fun alarmTypeToString(t: AlarmType): String = t.name
    @TypeConverter fun stringToAlarmType(s: String): AlarmType = AlarmType.valueOf(s)
    @TypeConverter fun severityToString(s: Severity): String = s.name
    @TypeConverter fun stringToSeverity(s: String): Severity = Severity.valueOf(s)
}

@Database(
    entities = [BatteryReadingEntity::class, AlarmEntity::class, BatteryConfigEntity::class, TariffPriceEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun readingDao(): ReadingDao
    abstract fun alarmDao(): AlarmDao
    abstract fun configDao(): ConfigDao
    abstract fun tariffDao(): TariffDao

    companion object {
        const val NAME = "battery_storage.db"

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, NAME).build()
    }
}
