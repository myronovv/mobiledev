package ua.kpi.iate.batterystorage.pw02.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "battery_units")
public class BatteryUnitEntity {
    @PrimaryKey(autoGenerate = true)
    public int id;

    @NonNull
    public String name;

    @NonNull
    public String operatorEmail;

    public double capacityKwh;

    public double powerKw;

    public int socPercent;

    public BatteryUnitEntity(
        @NonNull String name,
        @NonNull String operatorEmail,
        double capacityKwh,
        double powerKw,
        int socPercent
    ) {
        this.name = name;
        this.operatorEmail = operatorEmail;
        this.capacityKwh = capacityKwh;
        this.powerKw = powerKw;
        this.socPercent = socPercent;
    }
}
