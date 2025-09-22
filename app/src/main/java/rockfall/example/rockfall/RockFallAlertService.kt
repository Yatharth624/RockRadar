package rockfall.example.rockfall

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.util.Log
import kotlinx.coroutines.*
import java.text.SimpleDateFormat
import java.util.*

class RockfallAlertService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private lateinit var notificationManager: RockfallNotificationManager
    private lateinit var cameraManager: RockfallCameraManager

    companion object {
        private const val TAG = "AlertService"
    }

    override fun onCreate() {
        super.onCreate()
        notificationManager = RockfallNotificationManager(this)
        cameraManager = RockfallCameraManager(this)
        Log.d(TAG, "Alert service created")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        intent?.let {
            when (it.action) {
                "PROCESS_SENSOR_ALERT" -> processSensorAlert(it)
                "PROCESS_PREDICTION_ALERT" -> processPredictionAlert(it)
            }
        }
        return START_STICKY
    }

    private fun processSensorAlert(intent: Intent) {
        serviceScope.launch {
            try {
                val sensorType = intent.getStringExtra("sensor_type") ?: return@launch
                val sensorValue = intent.getDoubleExtra("sensor_value", 0.0)
                val locationId = intent.getStringExtra("location_id") ?: return@launch
                val locationName = intent.getStringExtra("location_name") ?: "Unknown Location"

                val severity = determineSeverity(sensorType, sensorValue)
                val alert = createSensorAlert(sensorType, sensorValue, locationId, locationName, severity)

                // Capture photo automatically for high severity alerts
                if (severity in listOf(AlertSeverity.CRITICAL, AlertSeverity.HIGH)) {
                    val photoPath = cameraManager.capturePhotoAutomatically(locationId, sensorType)
                    val alertWithPhoto = alert.copy(photoPath = photoPath)
                    notificationManager.sendAlert(alertWithPhoto)
                } else {
                    notificationManager.sendAlert(alert)
                }

                Log.d(TAG, "Processed sensor alert: $sensorType = $sensorValue")
            } catch (e: Exception) {
                Log.e(TAG, "Error processing sensor alert", e)
            }
        }
    }

    // ADD THIS MISSING METHOD
    private fun processPredictionAlert(intent: Intent) {
        serviceScope.launch {
            try {
                val riskLevel = intent.getStringExtra("risk_level") ?: return@launch
                val confidence = intent.getDoubleExtra("confidence", 0.0)
                val locationId = intent.getStringExtra("location_id") ?: return@launch
                val locationName = intent.getStringExtra("location_name") ?: "Unknown Location"

                // Only send alerts for high-risk predictions
                if (riskLevel.lowercase() in listOf("high", "critical")) {
                    val severity = when (riskLevel.lowercase()) {
                        "critical" -> AlertSeverity.CRITICAL
                        "high" -> AlertSeverity.HIGH
                        else -> AlertSeverity.MEDIUM
                    }

                    val alert = createPredictionAlert(riskLevel, confidence, locationId, locationName, severity)

                    // Capture verification photo for high-risk predictions
                    val photoPath = cameraManager.capturePhotoAutomatically(locationId, "prediction")
                    val alertWithPhoto = alert.copy(photoPath = photoPath)
                    notificationManager.sendAlert(alertWithPhoto)

                    Log.d(TAG, "Processed prediction alert: $riskLevel (${confidence}%)")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error processing prediction alert", e)
            }
        }
    }

    private fun determineSeverity(sensorType: String, value: Double): AlertSeverity {
        return when (sensorType.lowercase()) {
            "vibration" -> when {
                value >= 5.0 -> AlertSeverity.CRITICAL
                value >= 3.5 -> AlertSeverity.HIGH
                value >= 2.0 -> AlertSeverity.MEDIUM
                else -> AlertSeverity.LOW
            }
            "rainfall" -> when {
                value >= 200.0 -> AlertSeverity.CRITICAL
                value >= 150.0 -> AlertSeverity.HIGH
                value >= 100.0 -> AlertSeverity.MEDIUM
                else -> AlertSeverity.LOW
            }
            "slope_angle" -> when {
                value >= 60.0 -> AlertSeverity.CRITICAL
                value >= 50.0 -> AlertSeverity.HIGH
                value >= 40.0 -> AlertSeverity.MEDIUM
                else -> AlertSeverity.LOW
            }
            "soil_moisture" -> when {
                value >= 80.0 -> AlertSeverity.HIGH
                value >= 70.0 -> AlertSeverity.MEDIUM
                else -> AlertSeverity.LOW
            }
            else -> AlertSeverity.MEDIUM
        }
    }

    private fun createSensorAlert(
        sensorType: String,
        value: Double,
        locationId: String,
        locationName: String,
        severity: AlertSeverity
    ): RockfallAlert {
        val timestamp = SimpleDateFormat("MMM dd, yyyy HH:mm:ss", Locale.getDefault()).format(Date())
        val (title, message) = getSensorAlertText(sensorType, value, severity)

        return RockfallAlert(
            id = "sensor_${sensorType}_${System.currentTimeMillis()}",
            title = title,
            message = message,
            severity = severity,
            locationName = locationName,
            locationId = locationId,
            timestamp = timestamp,
            sensorReadings = mapOf(sensorType to value)
        )
    }

    // ADD THIS MISSING METHOD
    private fun createPredictionAlert(
        riskLevel: String,
        confidence: Double,
        locationId: String,
        locationName: String,
        severity: AlertSeverity
    ): RockfallAlert {
        val timestamp = SimpleDateFormat("MMM dd, yyyy HH:mm:ss", Locale.getDefault()).format(Date())

        val urgencyText = when (severity) {
            AlertSeverity.CRITICAL -> "🚨 CRITICAL"
            AlertSeverity.HIGH -> "⚠️ HIGH"
            AlertSeverity.MEDIUM -> "⚡ MODERATE"
            AlertSeverity.LOW -> "ℹ️ LOW"
        }

        return RockfallAlert(
            id = "prediction_${System.currentTimeMillis()}",
            title = "$urgencyText AI Rockfall Prediction",
            message = "AI model predicts ${riskLevel.uppercase()} rockfall risk at $locationName with ${confidence.toInt()}% confidence. Take immediate precautions.",
            severity = severity,
            locationName = locationName,
            locationId = locationId,
            timestamp = timestamp,
            sensorReadings = mapOf("confidence" to confidence, "risk_level" to riskLevel)
        )
    }

    private fun getSensorAlertText(sensorType: String, value: Double, severity: AlertSeverity): Pair<String, String> {
        val urgencyText = when (severity) {
            AlertSeverity.CRITICAL -> "🚨 CRITICAL"
            AlertSeverity.HIGH -> "⚠️ HIGH"
            AlertSeverity.MEDIUM -> "⚡ MODERATE"
            AlertSeverity.LOW -> "ℹ️ LOW"
        }

        return when (sensorType.lowercase()) {
            "vibration" -> Pair(
                "$urgencyText Vibration Alert",
                "Ground vibration: ${value}g detected at sensor location."
            )
            "rainfall" -> Pair(
                "$urgencyText Rainfall Alert",
                "Heavy rainfall: ${value}mm recorded. Slope stability risk increased."
            )
            "slope_angle" -> Pair(
                "$urgencyText Slope Movement",
                "Slope angle changed to ${value}°. Potential slope failure detected."
            )
            "soil_moisture" -> Pair(
                "$urgencyText Soil Saturation",
                "Soil moisture at ${value}%. High saturation increases rockfall risk."
            )
            else -> Pair(
                "$urgencyText Sensor Alert",
                "Sensor reading: $value detected."
            )
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
        Log.d(TAG, "Alert service destroyed")
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
