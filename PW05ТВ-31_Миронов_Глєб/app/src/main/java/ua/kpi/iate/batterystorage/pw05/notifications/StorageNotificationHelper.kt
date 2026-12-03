package ua.kpi.iate.batterystorage.pw05.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat

enum class AlertCategory(val channelId: String, val label: String, val importance: Int) {
    TEMPERATURE("sne_temp_alerts", "Перегрів СНЕ", NotificationManager.IMPORTANCE_HIGH),
    LOW_SOC("sne_soc_alerts", "Низький заряд SoC", NotificationManager.IMPORTANCE_DEFAULT),
    MAINTENANCE("sne_maint_alerts", "Нагадування про ТО", NotificationManager.IMPORTANCE_LOW)
}

data class ScheduledAlert(
    val id: Int,
    val category: AlertCategory,
    val title: String,
    val body: String
)

class StorageNotificationHelper(private val context: Context) {
    private val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    fun ensureChannels() {
        AlertCategory.entries.forEach { cat ->
            val channel = NotificationChannel(cat.channelId, cat.label, cat.importance)
            manager.createNotificationChannel(channel)
        }
    }

    fun sendNotification(alert: ScheduledAlert) {
        ensureChannels()
        val notification = NotificationCompat.Builder(context, alert.category.channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(alert.title)
            .setContentText(alert.body)
            .setAutoCancel(true)
            .build()
        try {
            manager.notify(alert.id, notification)
        } catch (_: SecurityException) {
        }
    }
}
