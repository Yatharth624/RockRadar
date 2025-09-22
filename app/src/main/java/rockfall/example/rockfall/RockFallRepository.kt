package rockfall.example.rockfall

import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class RockfallRepository {
    private val apiService = RockfallApiClient.apiService

    private val _locations = MutableStateFlow<List<LocationData>>(emptyList())
    val locations: StateFlow<List<LocationData>> = _locations.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    suspend fun fetchLocations() {
        Log.d("Repository", "🌐 Fetching mining locations from API...")
        try {
            _isLoading.value = true
            _error.value = null

            val apiLocations = apiService.getLocations()
            Log.d("Repository", "📡 API response: ${apiLocations.size} locations")

            val mapped = apiLocations.map { api ->
                LocationData(
                    id = api.id,
                    name = api.name,
                    lat = api.lat,
                    lng = api.lng,
                    image = "${api.id}.jpg",
                    slopeAngle = api.slopeAngle,
                    rainfall = api.rainfall,
                    vibrationLevel = api.vibrationLevel,
                    rockSize = api.rockSize,
                    soilMoisture = api.soilMoisture,
                    temperature = api.temperature,
                    riskLevel = api.riskLevel ?: "",
                    confidenceLevel = api.confidenceLevel ?: ""
                )
            }

            _locations.value = mapped
            Log.d("Repository", "✅ Updated ${mapped.size} mining locations")
        } catch (e: Exception) {
            Log.e("Repository", "❌ API error: ${e.message}")
            _error.value = "Failed to load data: ${e.message}"
            _locations.value = fallbackMiningLocationsStrict()
        } finally {
            _isLoading.value = false
        }
    }

    /**
     * Predict risk and confidence for a single location.
     * Returns a new LocationData object with updated values.
     */
    suspend fun predictRockfall(location: LocationData): PredictionResponse {
        return try {
            val request = PredictionRequest(
                locationId = location.id,
                slopeAngle = location.slopeAngle,
                rainfall = location.rainfall,
                vibrationLevel = location.vibrationLevel,
                rockSize = location.rockSize,
                soilMoisture = location.soilMoisture,
                temperature = location.temperature
            )
            apiService.predict(request) // <-- this returns PredictionResponse
        } catch (e: Exception) {
            Log.e("Repository", "❌ Prediction failed: ${e.message}")
            PredictionResponse(
                riskLevel = "unknown",
                confidence = 0.0,
                recommendations = listOf("Unable to generate prediction")
            )
        }
    }


    fun clearError() { _error.value = null }
}


/**
 * Strict fallback that contains ONLY predefined six mining locations
 */
private fun fallbackMiningLocationsStrict(): List<LocationData> = listOf(
    LocationData("jharia_mine","Jharia Coalfield",23.7500,86.4200,"jharia.jpg",49.2,130.5,3.8,250.0,60.0,34.0,"Low","85%"),
    LocationData("bailadila_mine","Bailadila Iron Ore Mine",18.6330,81.2500,"bailadila.jpg",58.0,200.0,4.5,320.0,70.0,28.0,"High","90%"),
    LocationData("kolar_mine","Kolar Gold Fields",12.9563,78.2750,"kolar.jpg",40.0,150.0,2.5,180.0,50.0,30.0,"Low","85%"),
    LocationData("singrauli_mine","Singrauli Coalfields",24.2000,82.6500,"singrauli.jpg",47.0,160.0,3.0,210.0,55.0,32.0,"Moderate","70%"),
    LocationData("raniganj_mine","Raniganj Coalfield",23.6200,87.1300,"raniganj.jpg",52.0,175.0,3.6,230.0,62.0,31.0,"High","90%"),
    LocationData("dalli_rajhara_mine","Dalli-Rajhara Iron Ore Mine",20.6000,81.0700,"dalli.jpg",55.0,185.0,4.2,280.0,65.0,29.0,"High","90%")
)