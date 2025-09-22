package rockfall.example.rockfall

import android.app.Application
import android.content.Intent
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RockfallViewModel(application: Application) : AndroidViewModel(application) {

    // Repository
    private val repository = RockfallRepository()

    // Exposed repository state
    val locations = repository.locations
    val isLoading = repository.isLoading
    val error = repository.error

    // UI state
    private val _selectedLocation = MutableStateFlow<LocationData?>(null)
    val selectedLocation: StateFlow<LocationData?> = _selectedLocation.asStateFlow()

    private val _prediction = MutableStateFlow<PredictionResponse?>(null)
    val prediction: StateFlow<PredictionResponse?> = _prediction.asStateFlow()

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _lastUpdateTime = MutableStateFlow(System.currentTimeMillis())
    private val _isPredicting = MutableStateFlow(false)
    val isPredicting: StateFlow<Boolean> = _isPredicting.asStateFlow()

    // Alert system
    private var alertService: Intent? = null

    // To prevent overlapping prediction calls
    private var predictJob: Job? = null

    init {
        Log.d("ViewModel", "🎯 ViewModel initialized")
        initializeAlertSystem()
        fetchLocations()
    }

    fun initializeAlertSystem() {
        try {
            alertService = Intent(getApplication(), RockfallAlertService::class.java)
            getApplication<Application>().startService(alertService)
            Log.d("ViewModel", "✅ Alert system initialized")
        } catch (e: Exception) {
            Log.e("ViewModel", "❌ Failed to initialize alert system: ${e.message}")
        }
    }

    fun fetchLocations() {
        Log.d("ViewModel", "📞 fetchLocations()")
        viewModelScope.launch {
            try {
                repository.fetchLocations()
                _isConnected.value = true
                _lastUpdateTime.value = System.currentTimeMillis()

                // Check for sensor threshold violations after fetching new data
                checkAllSensorThresholds()

                Log.d("ViewModel", "✅ Locations fetched")
            } catch (e: Exception) {
                _isConnected.value = false
                Log.e("ViewModel", "❌ fetchLocations() error: ${e.message}")
            }
        }
    }

    fun selectLocation(location: LocationData?) {
        _selectedLocation.value = location
        _prediction.value = null // reset old prediction
        if (location != null) {
            // Check sensor thresholds for selected location
            checkSensorThresholds(location)
            predictSelected()
        }
    }

    fun predictSelected() {
        val loc = _selectedLocation.value ?: return
        predictJob?.cancel()
        predictJob = viewModelScope.launch {
            try {
                _isPredicting.value = true
                Log.d("ViewModel", "🤖 Predicting for ${loc.name}")
                val pr: PredictionResponse = repository.predictRockfall(loc)
                _prediction.value = pr

                // Trigger alert if high risk detected
                if (pr.riskLevel.lowercase() in listOf("high", "critical")) {
                    triggerPredictionAlert(pr, loc)
                }

                Log.d("ViewModel", "✅ Prediction: ${pr.riskLevel} (${pr.confidence})")
            } catch (e: Exception) {
                Log.e("ViewModel", "❌ Prediction error: ${e.message}")
                _prediction.value = PredictionResponse(
                    riskLevel = "unknown",
                    confidence = 0.0,
                    recommendations = listOf("Prediction failed: ${e.message ?: "Unknown error"}")
                )
            } finally {
                _isPredicting.value = false
            }
        }
    }

    fun forceRefresh() {
        fetchLocations()
        _selectedLocation.value?.let { predictSelected() }
    }

    fun clearError() {
        repository.clearError()
    }

    fun getTimeSinceLastUpdate(): Long {
        val now = System.currentTimeMillis()
        return (now - _lastUpdateTime.value) / (60 * 1000)
    }

    // Alert system methods
    fun triggerSensorAlert(sensorType: String, value: Double, location: LocationData) {
        try {
            val alertIntent = Intent(getApplication(), RockfallAlertService::class.java).apply {
                action = "PROCESS_SENSOR_ALERT"
                putExtra("sensor_type", sensorType)
                putExtra("sensor_value", value)
                putExtra("location_id", location.id)
                putExtra("location_name", location.name)
            }
            getApplication<Application>().startService(alertIntent)
            Log.d("ViewModel", "🚨 Triggered sensor alert: $sensorType = $value at ${location.name}")
        } catch (e: Exception) {
            Log.e("ViewModel", "❌ Failed to trigger sensor alert: ${e.message}")
        }
    }

    fun triggerPredictionAlert(prediction: PredictionResponse, location: LocationData) {
        try {
            val alertIntent = Intent(getApplication(), RockfallAlertService::class.java).apply {
                action = "PROCESS_PREDICTION_ALERT"
                putExtra("risk_level", prediction.riskLevel)
                putExtra("confidence", prediction.confidence)
                putExtra("location_id", location.id)
                putExtra("location_name", location.name)
            }
            getApplication<Application>().startService(alertIntent)
            Log.d("ViewModel", "🚨 Triggered prediction alert: ${prediction.riskLevel} at ${location.name}")
        } catch (e: Exception) {
            Log.e("ViewModel", "❌ Failed to trigger prediction alert: ${e.message}")
        }
    }

    fun checkSensorThresholds(location: LocationData) {
        // Check vibration threshold
        if (location.vibrationLevel > 3.5) {
            triggerSensorAlert("vibration", location.vibrationLevel, location)
        }

        // Check rainfall threshold
        if (location.rainfall > 150.0) {
            triggerSensorAlert("rainfall", location.rainfall, location)
        }

        // Check slope angle threshold
        if (location.slopeAngle > 50.0) {
            triggerSensorAlert("slope_angle", location.slopeAngle, location)
        }

        // Check soil moisture threshold
        if (location.soilMoisture > 70.0) {
            triggerSensorAlert("soil_moisture", location.soilMoisture, location)
        }

        // Check temperature threshold (extreme heat can affect slope stability)
        if (location.temperature > 40.0) {
            triggerSensorAlert("temperature", location.temperature, location)
        }

        Log.d("ViewModel", "✅ Sensor thresholds checked for ${location.name}")
    }

    private fun checkAllSensorThresholds() {
        locations.value.forEach { location ->
            checkSensorThresholds(location)
        }
    }

    // Manual alert testing methods for debugging
    fun testCriticalAlert() {
        _selectedLocation.value?.let { location ->
            triggerSensorAlert("vibration", 6.0, location)
        }
    }

    fun testHighAlert() {
        _selectedLocation.value?.let { location ->
            triggerSensorAlert("rainfall", 180.0, location)
        }
    }

    fun testPredictionAlert() {
        _selectedLocation.value?.let { location ->
            val testPrediction = PredictionResponse(
                riskLevel = "high",
                confidence = 85.0,
                recommendations = listOf("Test alert - evacuate immediately")
            )
            triggerPredictionAlert(testPrediction, location)
        }
    }

    // Monitoring methods
    fun startContinuousMonitoring() {
        viewModelScope.launch {
            while (true) {
                try {
                    kotlinx.coroutines.delay(30000) // Check every 30 seconds
                    if (_isConnected.value) {
                        fetchLocations() // This will trigger threshold checks
                    }
                } catch (e: Exception) {
                    Log.e("ViewModel", "❌ Continuous monitoring error: ${e.message}")
                }
            }
        }
    }

    fun stopContinuousMonitoring() {
        try {
            alertService?.let {
                getApplication<Application>().stopService(it)
            }
            Log.d("ViewModel", "🛑 Stopped continuous monitoring")
        } catch (e: Exception) {
            Log.e("ViewModel", "❌ Error stopping monitoring: ${e.message}")
        }
    }

    override fun onCleared() {
        super.onCleared()
        predictJob?.cancel()
        stopContinuousMonitoring()
        Log.d("ViewModel", "🧹 ViewModel cleared")
    }
}
