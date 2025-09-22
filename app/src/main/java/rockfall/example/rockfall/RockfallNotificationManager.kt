package rockfall.example.rockfall

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

class RockfallNotificationManager(private val context: Context) {

    companion object {
        private const val CHANNEL_CRITICAL = "rockfall_critical"
        private const val CHANNEL_HIGH = "rockfall_high"
        private const val CHANNEL_MEDIUM = "rockfall_medium"
        private const val CHANNEL_LOW = "rockfall_low"
    }

    init {
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            // Critical Channel - Bypasses DND
            val criticalChannel = NotificationChannel(
                CHANNEL_CRITICAL,
                "Critical Rockfall Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Immediate danger alerts that bypass Do Not Disturb"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 250, 500, 250, 500)
                setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), getAudioAttributes())
                setBypassDnd(true) // This bypasses Do Not Disturb
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }

            // High Priority Channel
            val highChannel = NotificationChannel(
                CHANNEL_HIGH,
                "High Priority Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "High priority rockfall warnings"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 300, 200, 300)
                setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION), getAudioAttributes())
            }

            // Medium Priority Channel
            val mediumChannel = NotificationChannel(
                CHANNEL_MEDIUM,
                "Medium Priority Alerts",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Medium priority notifications"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 200, 100, 200)
            }

            // Low Priority Channel
            val lowChannel = NotificationChannel(
                CHANNEL_LOW,
                "Low Priority Alerts",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Informational notifications"
                enableVibration(false)
            }

            notificationManager.createNotificationChannels(
                listOf(criticalChannel, highChannel, mediumChannel, lowChannel)
            )
        }
    }

    private fun getAudioAttributes(): AudioAttributes {
        return AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
    }

    fun sendAlert(alert: RockfallAlert) {
        val channelId = when (alert.severity) {
            AlertSeverity.CRITICAL -> CHANNEL_CRITICAL
            AlertSeverity.HIGH -> CHANNEL_HIGH
            AlertSeverity.MEDIUM -> CHANNEL_MEDIUM
            AlertSeverity.LOW -> CHANNEL_LOW
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("alert_id", alert.id)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            alert.id.hashCode(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(alert.title)
            .setContentText(alert.message)
            .setStyle(NotificationCompat.BigTextStyle()
                .bigText("${alert.message}\n\nLocation: ${alert.locationName}\nTime: ${alert.timestamp}"))
            .setPriority(getNotificationPriority(alert.severity))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

        // Add photo if available
        alert.photoPath?.let { photoPath ->
            val bitmap = loadBitmapFromPath(photoPath)
            if (bitmap != null) {
                builder.setStyle(NotificationCompat.BigPictureStyle()
                    .bigPicture(bitmap)
                    .bigLargeIcon(null as android.graphics.Bitmap?)
                    .setBigContentTitle(alert.title)
                    .setSummaryText("Photo captured at ${alert.locationName}"))
            }
        }

        with(NotificationManagerCompat.from(context)) {
            if (areNotificationsEnabled()) {
                notify(alert.id.hashCode(), builder.build())
            }
        }
    }

    private fun getNotificationPriority(severity: AlertSeverity): Int {
        return when (severity) {
            AlertSeverity.CRITICAL -> NotificationCompat.PRIORITY_MAX
            AlertSeverity.HIGH -> NotificationCompat.PRIORITY_HIGH
            AlertSeverity.MEDIUM -> NotificationCompat.PRIORITY_DEFAULT
            AlertSeverity.LOW -> NotificationCompat.PRIORITY_LOW
        }
    }

    private fun loadBitmapFromPath(path: String): android.graphics.Bitmap? {
        return try {
            android.graphics.BitmapFactory.decodeFile(path)
        } catch (e: Exception) {
            null
        }
    }
}

enum class AlertSeverity {
    CRITICAL, HIGH, MEDIUM, LOW
}

data class RockfallAlert(
    val id: String,
    val title: String,
    val message: String,
    val severity: AlertSeverity,
    val locationName: String,
    val locationId: String,
    val timestamp: String,
    val photoPath: String? = null,
    val sensorReadings: Map<String, Any> = emptyMap()
)
