package rockfall.example.rockfall

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RockfallViewModel : ViewModel() {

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

    // To prevent overlapping prediction calls
    private var predictJob: Job? = null

    init {
        Log.d("ViewModel", "🎯 ViewModel initialized")
        fetchLocations()
    }

    fun fetchLocations() {
        Log.d("ViewModel", "📞 fetchLocations()")
        viewModelScope.launch {
            try {
                repository.fetchLocations()
                _isConnected.value = true
                _lastUpdateTime.value = System.currentTimeMillis()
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
}
