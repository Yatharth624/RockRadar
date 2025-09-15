package rockfall.example.rockfall

import com.google.gson.annotations.SerializedName

// GET /locations -> List<ApiLocationResponse>
// GET /locations/{loc_id} -> ApiLocationResponse
data class ApiLocationResponse(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String,
    @SerializedName("lat") val lat: Double,
    @SerializedName("lng") val lng: Double,
    @SerializedName("slope_angle") val slopeAngle: Double,
    @SerializedName("rainfall") val rainfall: Double,
    @SerializedName("vibration_level") val vibrationLevel: Double,
    @SerializedName("rock_size") val rockSize: Double,
    @SerializedName("soil_moisture") val soilMoisture: Double,
    @SerializedName("temperature") val temperature: Double,

    // Optional fields: include only if your backend returns them in /locations
    @SerializedName("risk_level") val riskLevel: String? = null,
    @SerializedName("confidence_level") val confidenceLevel: String? = null
)

// POST /predict -> PredictionResponse
data class PredictionRequest(
    @SerializedName("location_id") val locationId: String,
    @SerializedName("slope_angle") val slopeAngle: Double,
    @SerializedName("rainfall") val rainfall: Double,
    @SerializedName("vibration_level") val vibrationLevel: Double,
    @SerializedName("rock_size") val rockSize: Double,
    @SerializedName("soil_moisture") val soilMoisture: Double,
    @SerializedName("temperature") val temperature: Double
)

data class PredictionResponse(
    // If server returns snake_case, keep @SerializedName
    @SerializedName("risk_level") val riskLevel: String,
    @SerializedName("confidence") val confidence: Double,
    @SerializedName("recommendations") val recommendations: List<String>? = null
)
