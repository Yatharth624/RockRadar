package rockfall.example.rockfall

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.preference.PreferenceManager
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import rockfall.example.rockfall.ui.theme.RockFallTheme

class MainActivity : ComponentActivity() {
    private val rockfallViewModel: RockfallViewModel by viewModels()
    private var isOSMConfigured = false

    // Global exception handler for coroutines
    private val globalExceptionHandler = CoroutineExceptionHandler { _, exception ->
        Log.e("MainActivity", "Uncaught coroutine exception", exception)
        runOnUiThread {
            Toast.makeText(this, "An error occurred. Please try again.", Toast.LENGTH_SHORT).show()
        }
    }

    // Permission launcher
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val locationGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val coarseLocationGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false

        if (locationGranted || coarseLocationGranted) {
            Log.d("MainActivity", "Location permission granted")
            initializeApp()
        } else {
            Log.w("MainActivity", "Location permission denied")
            Toast.makeText(this, "Location permission is required for full functionality", Toast.LENGTH_LONG).show()
            initializeApp()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Set up global exception handler
        Thread.setDefaultUncaughtExceptionHandler { thread, exception ->
            Log.e("UncaughtException", "Thread: ${thread.name}", exception)
            handleCrash(exception)
            Thread.getDefaultUncaughtExceptionHandler()?.uncaughtException(thread, exception)
        }

        try {
            initializeOSMDroid()
            checkAndRequestPermissions()
            enableEdgeToEdge()

            setContent {
                RockFallTheme {
                    RockfallApp(
                        rockfallViewModel = rockfallViewModel,
                        onError = { error -> handleAppError(error) }
                    )
                }
            }

        } catch (e: Exception) {
            Log.e("MainActivity", "Error in onCreate", e)
            handleAppError("Failed to initialize app: ${e.message}")
        }
    }

    private fun initializeOSMDroid() {
        try {
            if (!isOSMConfigured) {
                Configuration.getInstance().apply {
                    load(this@MainActivity, PreferenceManager.getDefaultSharedPreferences(this@MainActivity))
                    userAgentValue = "${packageName}/${getAppVersion()}"
                    osmdroidBasePath = getExternalFilesDir(null)
                    osmdroidTileCache = getExternalFilesDir("osmdroid")
                }
                isOSMConfigured = true
                Log.d("MainActivity", "OSMDroid configuration successful")
            }
        } catch (e: Exception) {
            Log.e("MainActivity", "Failed to configure OSMDroid", e)
            Toast.makeText(this, "Map initialization failed", Toast.LENGTH_SHORT).show()
        }
    }

    private fun checkAndRequestPermissions() {
        val permissions = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.INTERNET,
            Manifest.permission.ACCESS_NETWORK_STATE,
            Manifest.permission.WRITE_EXTERNAL_STORAGE
        )

        val permissionsToRequest = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (permissionsToRequest.isNotEmpty()) {
            permissionLauncher.launch(permissionsToRequest.toTypedArray())
        } else {
            initializeApp()
        }
    }

    private fun initializeApp() {
        lifecycleScope.launch(globalExceptionHandler) {
            try {
                if (isNetworkAvailable()) {
                    rockfallViewModel.fetchLocations()
                    Log.d("MainActivity", "App initialization successful")
                } else {
                    Log.w("MainActivity", "No network connection available")
                    Toast.makeText(this@MainActivity, "No internet connection", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e("MainActivity", "App initialization failed", e)
                handleAppError("Failed to load data: ${e.message}")
            }
        }
    }

    private fun isNetworkAvailable(): Boolean {
        return try {
            val connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = connectivityManager.activeNetwork ?: return false
            val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false

            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                    capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                    capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        } catch (e: Exception) {
            Log.e("MainActivity", "Error checking network", e)
            false
        }
    }

    private fun getAppVersion(): String {
        return try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "1.0"
        } catch (e: Exception) {
            "1.0"
        }
    }

    private fun handleCrash(exception: Throwable) {
        try {
            Log.e("CrashHandler", "App crashed", exception)
            val prefs = getSharedPreferences("crash_logs", Context.MODE_PRIVATE)
            prefs.edit()
                .putString("last_crash", exception.toString())
                .putLong("crash_time", System.currentTimeMillis())
                .apply()
        } catch (e: Exception) {
            Log.e("CrashHandler", "Failed to handle crash", e)
        }
    }

    private fun handleAppError(error: String) {
        runOnUiThread {
            Toast.makeText(this, error, Toast.LENGTH_LONG).show()
        }
        Log.e("MainActivity", "App error: $error")
    }

    override fun onResume() {
        super.onResume()
        try {
            if (isNetworkAvailable()) {
                lifecycleScope.launch(globalExceptionHandler) {
                    rockfallViewModel.forceRefresh()
                }
            }
        } catch (e: Exception) {
            Log.e("MainActivity", "Error in onResume", e)
        }
    }

    override fun onDestroy() {
        try {
            rockfallViewModel.clearError()
            Log.d("MainActivity", "MainActivity destroyed")
        } catch (e: Exception) {
            Log.e("MainActivity", "Error in onDestroy", e)
        } finally {
            super.onDestroy()
        }
    }
}

@Composable
fun RockfallApp(
    rockfallViewModel: RockfallViewModel,
    onError: (String) -> Unit = {}
) {
    val navController = rememberNavController()
    var appError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        try {
            Log.d("RockfallApp", "App composition started")
        } catch (e: Exception) {
            Log.e("RockfallApp", "Composition error", e)
            appError = "App failed to start properly"
            onError("App failed to start properly")
        }
    }

    // Show error screen if there's an app-level error
    if (appError != null) {
        ErrorScreen(
            message = appError ?: "Unknown error occurred",
            onRetry = { appError = null }
        )
        return
    }

    NavHost(
        navController = navController,
        startDestination = "dashboard"
    ) {
        composable("dashboard") {
            SafeScreen(
                screenName = "Dashboard",
                onError = { error -> appError = error }
            ) {
                DashboardScreen(
                    navController = navController,
                    viewModel = rockfallViewModel
                )
            }
        }

        composable("alerts") {
            SafeScreen(
                screenName = "Alerts",
                onError = { error -> appError = error }
            ) {
                AlertsScreen(navController = navController)
            }
        }

        composable("sensors") {
            SafeScreen(
                screenName = "Sensors",
                onError = { error -> appError = error }
            ) {
                SensorsScreen(navController = navController)
            }
        }

        composable("reports") {
            SafeScreen(
                screenName = "Reports",
                onError = { error -> appError = error }
            ) {
                ReportsScreen(navController = navController)
            }
        }

        composable("settings") {
            SafeScreen(
                screenName = "Settings",
                onError = { error -> appError = error }
            ) {
                SettingsScreen(navController = navController)
            }
        }
    }
}

@Composable
fun SafeScreen(
    screenName: String,
    onError: (String) -> Unit,
    content: @Composable () -> Unit
) {
    var screenError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(screenName) {
        screenError = null // Reset error when screen changes
    }

    if (screenError != null) {
        ErrorScreen(
            message = screenError ?: "Screen failed to load",
            onRetry = { screenError = null }
        )
        return
    }

    // Render content in a safe wrapper
    Box {
        content()
    }
}

@Composable
fun ErrorScreen(
    message: String,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "⚠️ $message",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.error
        )

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            )
        ) {
            Text("Retry")
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "If the problem persists, please restart the app",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Preview(showBackground = true)
@Composable
fun DefaultPreview() {
    RockFallTheme {
        ErrorScreen(
            message = "Preview Mode",
            onRetry = {}
        )
    }
}
