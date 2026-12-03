package ua.kpi.iate.batterystorage.pw06.monitor

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import kotlin.random.Random

data class DeviceResourceSnapshot(
    val cpuPercent: Int,
    val memoryUsedPercent: Int,
    val batteryPercent: Int
)

class DeviceResourceMonitor(private val context: Context) {
    fun readSnapshot(): DeviceResourceSnapshot {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val usedMemPct = if (memInfo.totalMem > 0L) {
            (((memInfo.totalMem - memInfo.availMem).toDouble() / memInfo.totalMem) * 100.0).toInt()
        } else {
            42
        }

        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 85) ?: 85
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (scale > 0) (level * 100) / scale else 85

        val cpuSim = Random.nextInt(14, 48)
        return DeviceResourceSnapshot(
            cpuPercent = cpuSim,
            memoryUsedPercent = usedMemPct.coerceIn(5, 98),
            batteryPercent = batteryPct.coerceIn(1, 100)
        )
    }
}
