package ua.kpi.iate.batterystorage.pw02.data;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(entities = {BatteryUnitEntity.class}, version = 1, exportSchema = false)
public abstract class BatteryStorageDatabase extends RoomDatabase {
    private static volatile BatteryStorageDatabase INSTANCE;

    public abstract BatteryUnitDao batteryUnitDao();

    public static BatteryStorageDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (BatteryStorageDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                        context.getApplicationContext(),
                        BatteryStorageDatabase.class,
                        "battery_storage_pw02.db"
                    ).allowMainThreadQueries().build();
                }
            }
        }
        return INSTANCE;
    }
}
