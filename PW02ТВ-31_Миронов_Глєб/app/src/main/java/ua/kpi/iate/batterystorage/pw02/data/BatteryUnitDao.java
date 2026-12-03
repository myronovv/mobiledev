package ua.kpi.iate.batterystorage.pw02.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;
import java.util.List;

@Dao
public interface BatteryUnitDao {
    @Query("SELECT * FROM battery_units ORDER BY id DESC")
    List<BatteryUnitEntity> getAll();

    @Query("SELECT * FROM battery_units WHERE name LIKE '%' || :query || '%' OR operatorEmail LIKE '%' || :query || '%' ORDER BY id DESC")
    List<BatteryUnitEntity> search(String query);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(BatteryUnitEntity unit);

    @Update
    void update(BatteryUnitEntity unit);

    @Delete
    void delete(BatteryUnitEntity unit);
}
