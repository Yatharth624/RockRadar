package rockfall.example.rockfall

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface RockfallApiService {

    @GET("locations")
    suspend fun getLocations(): List<ApiLocationResponse>

    @GET("locations/{loc_id}")
    suspend fun getLocation(
        @Path("loc_id") locationId: String
    ): ApiLocationResponse



    @POST("predict")
    suspend fun predict(
        @Body request: PredictionRequest
    ): PredictionResponse
}
