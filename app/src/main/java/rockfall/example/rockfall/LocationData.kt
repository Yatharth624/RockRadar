package rockfall.example.rockfall

data class LocationData(
    val id: String,
    val name: String,
    val lat: Double,
    val lng: Double,
    val image: String,
    val slopeAngle: Double,
    val rainfall: Double,
    val vibrationLevel: Double,
    val rockSize: Double,
    val soilMoisture: Double,
    val temperature: Double,
    val riskLevel: String = "",
    val confidenceLevel: String = ""
)
