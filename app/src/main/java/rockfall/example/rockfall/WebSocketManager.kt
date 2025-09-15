package rockfall.example.rockfall

import android.util.Log
import com.google.gson.Gson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.TimeUnit

class WebSocketManager {
    private val client: OkHttpClient
    private var webSocket: WebSocket? = null
    private val gson = Gson()

    private val _locationUpdates = MutableStateFlow<LocationData?>(null)
    val locationUpdates: StateFlow<LocationData?> = _locationUpdates.asStateFlow()

    private val _connectionStatus = MutableStateFlow(false)
    val connectionStatus: StateFlow<Boolean> = _connectionStatus.asStateFlow()

    private val _allLocationsUpdate = MutableStateFlow<List<LocationData>>(emptyList())
    val allLocationsUpdate: StateFlow<List<LocationData>> = _allLocationsUpdate.asStateFlow()

    init {
        client = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    fun connect(wsUrl: String) {
        Log.d("WebSocket", "🔌 Attempting to connect to $wsUrl")

        val request = Request.Builder()
            .url(wsUrl)
            .build()

        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                Log.d("WebSocket", "🔌 Connected to Rockfall API")
                _connectionStatus.value = true

                // Send subscription message
                val subscribeMessage = """{"action": "subscribe", "type": "location_updates"}"""
                webSocket.send(subscribeMessage)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                Log.d("WebSocket", "📨 Received: $text")

                try {
                    // Try to parse as single location update
                    val locationUpdate = gson.fromJson(text, LocationData::class.java)
                    _locationUpdates.value = locationUpdate
                    Log.d("WebSocket", "✅ Location update parsed: ${locationUpdate.name}")
                } catch (e: Exception) {
                    try {
                        // Try to parse as array of locations
                        val locationsArray = gson.fromJson(text, Array<LocationData>::class.java)
                        _allLocationsUpdate.value = locationsArray.toList()
                        Log.d("WebSocket", "✅ All locations update parsed: ${locationsArray.size} items")
                    } catch (e2: Exception) {
                        Log.e("WebSocket", "❌ Failed to parse message: $text", e2)
                    }
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                Log.e("WebSocket", "❌ Connection failed: ${t.message}")
                _connectionStatus.value = false
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                Log.d("WebSocket", "🔌 Closing connection: $reason")
                _connectionStatus.value = false
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                Log.d("WebSocket", "🔌 Connection closed: $reason")
                _connectionStatus.value = false
            }
        })
    }

    fun disconnect() {
        webSocket?.close(1000, "App closing")
        _connectionStatus.value = false
    }

    fun sendMessage(message: String) {
        if (_connectionStatus.value) {
            webSocket?.send(message)
            Log.d("WebSocket", "📤 Sent: $message")
        } else {
            Log.w("WebSocket", "⚠️ Cannot send message - not connected")
        }
    }
}
