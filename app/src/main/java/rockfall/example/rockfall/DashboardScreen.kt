package rockfall.example.rockfall

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.annotation.DrawableRes

@OptIn(ExperimentalMaterial3Api::class)
@Composable

fun DashboardScreen(
    navController: NavHostController,
    viewModel: RockfallViewModel = viewModel()
) {
    val context = LocalContext.current
    val locations by viewModel.locations.collectAsState()
    val selectedLocation by viewModel.selectedLocation.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val prediction by viewModel.prediction.collectAsState()
    val isConnected by viewModel.isConnected.collectAsState()

    var mapView by remember { mutableStateOf<MapView?>(null) }
    var isFullScreen by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()

    // Location permission (fine) for future: "my location" or geolocation overlays if needed
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) Toast.makeText(context, "Location permission denied", Toast.LENGTH_SHORT).show()
    }

    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    // First load from API
    LaunchedEffect(Unit) { viewModel.fetchLocations() }

    if (isFullScreen) {
        FullScreenMapView(
            locations = locations,
            selectedLocation = selectedLocation,
            onMarkerClick = { viewModel.selectLocation(it) },
            onClose = { isFullScreen = false },
            onMapViewCreated = { mapView = it }
        )
        return
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Rockfall Detection",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (isConnected) {
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF34C759))
                            )
                        }
                        if (isLoading) {
                            Spacer(Modifier.width(8.dp))
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { coroutineScope.launch { viewModel.forceRefresh() } }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                    IconButton(onClick = { navController.navigate("settings") }) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = { BottomNavigationBar(navController) },
        floatingActionButton = {
            FloatingActionButton(onClick = { isFullScreen = true }) {
                Icon(Icons.Default.Fullscreen, contentDescription = "Full Screen")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                DebugInfoCard(
                    locations = locations,
                    isLoading = isLoading,
                    isConnected = isConnected,
                    error = error,
                    onRefresh = { coroutineScope.launch { viewModel.forceRefresh() } },
                    onClearError = { viewModel.clearError() }
                )
            }

            error?.let { err ->
                item { ErrorCard(err) }
            }

            // Map
            item {
                OpenStreetMapCard(
                    locations = locations,
                    selectedLocation = selectedLocation,
                    onMarkerClick = { loc ->
                        coroutineScope.launch {
                            viewModel.selectLocation(loc)
                            mapView?.controller?.animateTo(GeoPoint(loc.lat, loc.lng), 15.0, 1000L)
                        }
                    },
                    onFullScreen = { isFullScreen = true },
                    onMapViewCreated = { map -> mapView = map }
                )
            }

            // Selector chips
            item {
                LocationSelectorChips(
                    locations = locations,
                    selectedLocation = selectedLocation,
                    onLocationSelected = { loc ->
                        coroutineScope.launch {
                            viewModel.selectLocation(loc)
                            loc?.let {
                                mapView?.controller?.animateTo(GeoPoint(it.lat, it.lng), 15.0, 1000L)
                            }
                        }
                    }
                )
            }

            // Live Data header
            item {
                SectionHeader(
                    title = selectedLocation?.let { "Live Data - ${it.name}" }
                        ?: "Live Data - All Locations"
                )
            }

            // Live Data cards (reads from API via selectedLocation)
            item {
                LiveDataSection(selectedLocation = selectedLocation)
            }

            // Alerts
            item { SectionHeader(title = "Active Alerts") }
            item { ActiveAlertsSection() }

            // Prediction (if you've called predict)
            prediction?.let { pred ->
                item { PredictionCard(prediction = pred) }
            }

            // Last updated
            item {
                LastUpdateInfo(viewModel = viewModel) {
                    coroutineScope.launch { viewModel.forceRefresh() }
                }
            }
        }
    }
}

/* -------------------- Map Components -------------------- */

@Composable
fun OpenStreetMapCard(
    locations: List<LocationData>,
    selectedLocation: LocationData?,
    onMarkerClick: (LocationData) -> Unit,
    onFullScreen: () -> Unit,
    onMapViewCreated: (MapView) -> Unit
) {
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(220.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Box(Modifier.fillMaxSize()) {
            AndroidView(
                factory = { ctx ->
                    Configuration.getInstance().load(
                        ctx,
                        ctx.getSharedPreferences("osmdroid", Context.MODE_PRIVATE)
                    )
                    MapView(ctx).apply {
                        setTileSource(TileSourceFactory.MAPNIK)
                        setMultiTouchControls(true)
                        controller.setZoom(5.0)
                        controller.setCenter(GeoPoint(20.0, 83.0))
                        overlays.clear()

                        locations.forEach { location ->
                            val marker = Marker(this).apply {
                                position = GeoPoint(location.lat, location.lng)
                                title = location.name
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                icon = ContextCompat.getDrawable(ctx, android.R.drawable.ic_menu_mylocation)

                                // IMPORTANT: osmdroid listener expects (marker, mapView) -> Boolean
                                setOnMarkerClickListener { clickedMarker, mapView ->
                                    onMarkerClick(location)
                                    mapView.controller.animateTo(clickedMarker.position, 12.0, 1200L)
                                    true
                                }
                            }
                            overlays.add(marker)
                        }
                        onMapViewCreated(this)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            IconButton(
                onClick = onFullScreen,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
            ) {
                Icon(Icons.Default.Fullscreen, contentDescription = "Full Screen")
            }

            selectedLocation?.let {
                Card(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                ) {
                    Text(
                        text = "📍 ${it.name}",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
fun FullScreenMapView(
    locations: List<LocationData>,
    selectedLocation: LocationData?,
    onMarkerClick: (LocationData) -> Unit,
    onClose: () -> Unit,
    onMapViewCreated: (MapView) -> Unit
) {
    val context = LocalContext.current

    Box(Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                Configuration.getInstance().load(
                    ctx,
                    ctx.getSharedPreferences("osmdroid", Context.MODE_PRIVATE)
                )
                MapView(ctx).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    controller.setZoom(6.0)
                    controller.setCenter(GeoPoint(20.0, 83.0))
                    overlays.clear()

                    locations.forEach { location ->
                        val marker = Marker(this).apply {
                            position = GeoPoint(location.lat, location.lng)
                            title = location.name
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                            icon = ContextCompat.getDrawable(ctx, android.R.drawable.ic_menu_mylocation)
                            setOnMarkerClickListener { clickedMarker, mapView ->
                                onMarkerClick(location)
                                mapView.controller.animateTo(clickedMarker.position, 15.0, 1500L)
                                true
                            }
                        }
                        overlays.add(marker)
                    }
                    onMapViewCreated(this)
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        IconButton(
            onClick = onClose,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.95f))
                .size(44.dp)
        ) {
            Icon(Icons.Default.Close, contentDescription = "Close")
        }

        selectedLocation?.let { loc ->
            Card(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(16.dp),
                colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surface.copy(alpha = 0.95f))
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(loc.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Slope: ${"%.1f".format(loc.slopeAngle)}°", fontSize = 14.sp)
                            Text("Rainfall: ${"%.1f".format(loc.rainfall)}mm", fontSize = 14.sp)
                            Text("Vibration: ${"%.1f".format(loc.vibrationLevel)}g", fontSize = 14.sp)
                        }
                        Column {
                            Text("Rock Size: ${loc.rockSize.toInt()}cm", fontSize = 14.sp)
                            Text("Soil Moisture: ${loc.soilMoisture.toInt()}%", fontSize = 14.sp)
                            Text("Temp: ${loc.temperature.toInt()}°C", fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }
}

/* -------------------- Live Data and UI -------------------- */

@Composable
fun LocationSelectorChips(
    locations: List<LocationData>,
    selectedLocation: LocationData?,
    onLocationSelected: (LocationData?) -> Unit
) {
    Column(Modifier.padding(horizontal = 16.dp)) {
        Text(
            text = "Select Mining Location:",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(10.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(locations) { location ->
                val selected = selectedLocation?.id == location.id
                Button(
                    onClick = {
                        if (selected) onLocationSelected(null) else onLocationSelected(location)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.height(42.dp),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Text(location.name.split(" ").first(), fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun LiveDataSection(selectedLocation: LocationData?) {
    val cards = if (selectedLocation != null) {
        listOf(
            DataItem(Icons.Default.Landscape, MaterialTheme.colorScheme.primary, "Slope Angle", "${"%.1f".format(selectedLocation.slopeAngle)}°"),
            DataItem(Icons.Default.WaterDrop, Color(0xFF00BCD4), "Rainfall", "${"%.1f".format(selectedLocation.rainfall)}mm"),
            DataItem(Icons.Default.Vibration, Color(0xFF9C27B0), "Vibration", "${"%.1f".format(selectedLocation.vibrationLevel)}g"),
            DataItem(Icons.Default.Sensors, Color(0xFF9E9E9E), "Rock Size", "${selectedLocation.rockSize.toInt()}cm"),
            DataItem(Icons.Default.Grass, Color(0xFF4CAF50), "Soil Moisture", "${selectedLocation.soilMoisture.toInt()}%"),
            DataItem(Icons.Default.Thermostat, Color(0xFFF44336), "Temperature", "${selectedLocation.temperature.toInt()}°C")
        )
    } else {
        // Placeholder when none selected
        listOf(
            DataItem(Icons.Default.Landscape, MaterialTheme.colorScheme.primary, "Slope Angle", "--"),
            DataItem(Icons.Default.WaterDrop, Color(0xFF00BCD4), "Rainfall", "--"),
            DataItem(Icons.Default.Vibration, Color(0xFF9C27B0), "Vibration", "--"),
            DataItem(Icons.Default.Sensors, Color(0xFF9E9E9E), "Rock Size", "--"),
            DataItem(Icons.Default.Grass, Color(0xFF4CAF50), "Soil Moisture", "--"),
            DataItem(Icons.Default.Thermostat, Color(0xFFF44336), "Temperature", "--")
        )
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .height(220.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(cards) { DataCard(it) }
    }
}
@Composable
fun markerBitmap(@DrawableRes drawableId: Int): Bitmap? {
    val ctx = LocalContext.current
    val d: Drawable = ContextCompat.getDrawable(ctx, drawableId) ?: return null
    if (d is BitmapDrawable) return d.bitmap
    val bmp = Bitmap.createBitmap(d.intrinsicWidth.coerceAtLeast(1), d.intrinsicHeight.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    d.setBounds(0, 0, canvas.width, canvas.height)
    d.draw(canvas)
    return bmp
}

@Composable
fun DataCard(item: DataItem) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            Icon(item.icon, contentDescription = item.title, tint = item.color, modifier = Modifier.size(22.dp))
            Text(item.title, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(item.value, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

@Composable
fun DebugInfoCard(
    locations: List<LocationData>,
    isLoading: Boolean,
    isConnected: Boolean,
    error: String?,
    onRefresh: () -> Unit,
    onClearError: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("🔍 Debug Info", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Loading: $isLoading")
            Text("API Status: ${if (isConnected) "Connected ✅" else "Disconnected ❌"}")
            Text("Locations: ${locations.size}")
            Text("Error: ${error ?: "None"}")
            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(onClick = onRefresh) { Text("Fetch Live Data") }
                Button(onClick = onClearError, colors = ButtonDefaults.buttonColors(MaterialTheme.colorScheme.secondary)) {
                    Text("Clear Error")
                }
            }
        }
    }
}

@Composable
fun ErrorCard(errorMsg: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(Color(0x33F44336))
    ) {
        Text(
            text = "❌ API Error: $errorMsg",
            modifier = Modifier.padding(16.dp),
            color = Color(0xFFE53935),
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
fun LastUpdateInfo(viewModel: RockfallViewModel, onRefresh: () -> Unit) {
    val m = viewModel.getTimeSinceLastUpdate()
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Last updated: ${if (m < 1) "Just now" else "$m min ago"}", fontSize = 12.sp)
            Button(onClick = onRefresh, modifier = Modifier.height(32.dp)) {
                Text("Refresh Now", fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun BottomNavigationBar(navController: NavHostController) {
    val items = listOf(
        NavItem(Icons.Default.Home, "Dashboard", "dashboard"),
        NavItem(Icons.Default.Notifications, "Alerts", "alerts"),
        NavItem(Icons.Default.Sensors, "Sensors", "sensors"),
        NavItem(Icons.Default.Description, "Report", "reports")
    )
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 0.dp, topEnd = 0.dp),
        colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            items.forEach { item ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clickable { navController.navigate(item.route) }
                        .padding(8.dp)
                ) {
                    Icon(item.icon, contentDescription = item.label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                    Text(item.label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

/* -------------------- Small models for UI -------------------- */

data class DataItem(
    val icon: ImageVector,
    val color: Color,
    val title: String,
    val value: String
)

data class NavItem(
    val icon: ImageVector,
    val label: String,
    val route: String
)

data class SimpleAlert(
    val id: String,
    val title: String,
    val subtitle: String,
    val severity: String,
    val icon: ImageVector,
    val backgroundColor: Color
)

@Composable
fun ActiveAlertsSection() {
    val alerts = listOf(
        SimpleAlert(
            id = "a1",
            title = "High Vibration",
            subtitle = "Abnormal vibration detected",
            severity = "High",
            icon = Icons.Default.Vibration,
            backgroundColor = Color(0xFFFF7043)
        ),
        SimpleAlert(
            id = "a2",
            title = "Heavy Rainfall",
            subtitle = "Rain intensity increasing",
            severity = "Medium",
            icon = Icons.Default.WaterDrop,
            backgroundColor = Color(0xFFFFA726)
        )
    )
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .height(200.dp)
            .padding(horizontal = 16.dp)
    ) {
        items(alerts) { alert -> AlertCard(alert) }
    }
}
@Composable
fun PredictionCard(prediction: PredictionResponse) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "🤖 AI Rockfall Prediction",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Risk Level: ${prediction.riskLevel.uppercase()}",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = when (prediction.riskLevel.lowercase()) {
                    "high" -> Color(0xFFEF4444)
                    "medium" -> Color(0xFFFF9800)
                    else -> Color(0xFF10B981)
                }
            )
            Text(
                text = "Confidence: ${(prediction.confidence * 100).toInt()}%",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Optional list of recommendations, if your API returns them
            prediction.recommendations?.takeIf { it.isNotEmpty() }?.let { recs ->
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Recommendations",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    recs.forEach { tip ->
                        Text(
                            text = "• $tip",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}


@Composable
fun AlertCard(alert: SimpleAlert) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(alert.backgroundColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(alert.icon, contentDescription = alert.title, tint = Color.White)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(alert.title, fontWeight = FontWeight.SemiBold)
                Text(alert.subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            }
        }
    }
}
