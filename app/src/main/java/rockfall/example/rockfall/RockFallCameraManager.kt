package rockfall.example.rockfall

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.activity.result.ActivityResultLauncher
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

class RockfallCameraManager(private val context: Context) {

    companion object {
        private const val TAG = "RockfallCamera"
    }

    suspend fun capturePhotoAutomatically(locationId: String, sensorType: String): String? {
        return withContext(Dispatchers.IO) {
            try {
                if (!hasPermissions()) {
                    Log.w(TAG, "Camera permissions not granted")
                    return@withContext null
                }

                // Create a simplified automatic capture by taking a screenshot or placeholder
                // In a real implementation, you would integrate with Camera2 API
                val photoPath = createPlaceholderImage(locationId, sensorType)
                Log.d(TAG, "Photo captured automatically for location: $locationId, sensor: $sensorType")
                photoPath

            } catch (e: Exception) {
                Log.e(TAG, "Error capturing photo", e)
                null
            }
        }
    }

    private fun hasPermissions(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.CAMERA
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    private fun createPlaceholderImage(locationId: String, sensorType: String): String? {
        return try {
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val fileName = "rockfall_${locationId}_$timestamp.jpg"

            val directory = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "RockfallCaptures")
            if (!directory.exists()) {
                directory.mkdirs()
            }

            val file = File(directory, fileName)

            // Create a simple colored bitmap as placeholder
            val bitmap = Bitmap.createBitmap(640, 480, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bitmap)
            canvas.drawColor(android.graphics.Color.GRAY)

            val paint = android.graphics.Paint().apply {
                color = android.graphics.Color.WHITE
                textSize = 24f
                textAlign = android.graphics.Paint.Align.CENTER
            }

            canvas.drawText("Rockfall Detection", 320f, 200f, paint)
            canvas.drawText("Location: $locationId", 320f, 240f, paint)
            canvas.drawText("Sensor: $sensorType", 320f, 280f, paint)
            canvas.drawText(timestamp, 320f, 320f, paint)

            val outputStream = FileOutputStream(file)
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, outputStream)
            outputStream.close()
            bitmap.recycle()

            Log.d(TAG, "Placeholder photo saved: ${file.absolutePath}")
            file.absolutePath
        } catch (e: Exception) {
            Log.e(TAG, "Error creating placeholder image", e)
            null
        }
    }
}
