package rockfall.example.rockfall

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.NotificationImportant
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import kotlinx.coroutines.launch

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
                            text = "RockRadar",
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
            // Debug/Connectivity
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

            // Location selector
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

            // Live data header + cards
            item {
                SectionHeader(
                    title = selectedLocation?.let { "Live Data - ${it.name}" }
                        ?: "Live Data - All Locations"
                )
            }
            item {
                LiveDataSection(selectedLocation = selectedLocation)
            }

            // Risk Status Card
            item {
                RiskStatusCard(selectedLocation = selectedLocation)
            }

            // Alert system status
            item {
                AlertStatusIndicator(isConnected = isConnected, selectedLocation = selectedLocation)
            }

            // Sensor threshold status
            item {
                SensorThresholdStatus(selectedLocation = selectedLocation)
            }

            // Alerts list
            item { SectionHeader(title = "Active Alerts") }
            item { ActiveAlertsSection() }

            // Alert testing panel
            item { AlertTestingPanel(viewModel = viewModel, selectedLocation = selectedLocation) }

            // Last updated
            item {
                LastUpdateInfo(viewModel = viewModel) {
                    coroutineScope.launch { viewModel.forceRefresh() }
                }
            }
        }
    }
}

/* -------------------- Risk Status Card Component -------------------- */

@Composable
fun RiskStatusCard(selectedLocation: LocationData?) {
    if (selectedLocation == null) return

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Icon(
                    Icons.Default.Assessment,
                    contentDescription = "Risk Assessment",
                    tint = getRiskColor(selectedLocation.riskLevel),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "🤖 AI Risk Assessment",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Risk Level",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = selectedLocation.riskLevel.uppercase(),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = getRiskColor(selectedLocation.riskLevel)
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Confidence",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = selectedLocation.confidenceLevel,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Risk level indicator bar
            LinearProgressIndicator(
                progress = getRiskProgress(selectedLocation.riskLevel),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = getRiskColor(selectedLocation.riskLevel),
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = getRiskDescription(selectedLocation.riskLevel),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/* -------------------- Alert Testing Panel -------------------- */

@Composable
fun AlertTestingPanel(
    viewModel: RockfallViewModel,
    selectedLocation: LocationData?
) {
    var isMonitoring by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Icon(
                    Icons.Default.BugReport,
                    contentDescription = "Alert Testing",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Alert System Testing",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (selectedLocation != null) {
                Text(
                    text = "Testing alerts for: ${selectedLocation.name}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Alert testing buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { viewModel.testCriticalAlert() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = Color.White
                            )
                            Text(
                                "Critical",
                                fontSize = 11.sp,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }

                    Button(
                        onClick = { viewModel.testHighAlert() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEA580C)),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                Icons.Default.NotificationImportant,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = Color.White
                            )
                            Text(
                                "High",
                                fontSize = 11.sp,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }

                    Button(
                        onClick = { viewModel.testPredictionAlert() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            "AI Alert",
                            fontSize = 11.sp,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Monitoring control
                Button(
                    onClick = {
                        if (isMonitoring) {
                            viewModel.stopContinuousMonitoring()
                            isMonitoring = false
                        } else {
                            viewModel.startContinuousMonitoring()
                            isMonitoring = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isMonitoring) Color(0xFFDC2626) else Color(0xFF059669)
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            if (isMonitoring) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (isMonitoring) "Stop Monitoring" else "Start Monitoring",
                            fontSize = 14.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            } else {
                Text(
                    text = "Select a location to test alerts",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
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

                                // Create custom marker based on risk level
                                icon = createCustomMarker(ctx, location.riskLevel, selectedLocation?.id == location.id)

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

                            // Use the same custom marker function
                            icon = createCustomMarker(ctx, location.riskLevel, selectedLocation?.id == location.id)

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
        ) { Icon(Icons.Default.Close, contentDescription = "Close") }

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

/* -------------------- Selector & Live Data -------------------- */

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
                ) { Text(location.name.split(" ").first(), fontSize = 12.sp) }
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
    ) { items(cards) { DataCard(it) } }
}

/* -------------------- Status, Thresholds -------------------- */

@Composable
fun AlertStatusIndicator(
    isConnected: Boolean,
    selectedLocation: LocationData?
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isConnected) Color(0xFF065F46) else Color(0xFF991B1B)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.MonitorHeart,
                    contentDescription = "System Status",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = if (isConnected) "Alert System Active" else "System Offline",
                        color = Color.White,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp
                    )
                    selectedLocation?.let {
                        Text(
                            text = "Monitoring: ${it.name}",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 12.sp
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(if (isConnected) Color(0xFF10B981) else Color(0xFFEF4444))
            )
        }
    }
}

@Composable
fun SensorThresholdStatus(selectedLocation: LocationData?) {
    if (selectedLocation == null) return
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = "⚠️ Sensor Threshold Status",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            val thresholds = listOf(
                ThresholdStatus("Vibration", selectedLocation.vibrationLevel, 3.5, "g"),
                ThresholdStatus("Rainfall", selectedLocation.rainfall, 150.0, "mm"),
                ThresholdStatus("Slope Angle", selectedLocation.slopeAngle, 50.0, "°"),
                ThresholdStatus("Soil Moisture", selectedLocation.soilMoisture, 70.0, "%"),
                ThresholdStatus("Temperature", selectedLocation.temperature, 40.0, "°C")
            )
            thresholds.forEach { threshold ->
                ThresholdIndicatorRow(threshold)
                if (threshold != thresholds.last()) Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
fun ThresholdIndicatorRow(threshold: ThresholdStatus) {
    val isExceeded = threshold.currentValue > threshold.thresholdValue
    val alertColor = when {
        threshold.currentValue > threshold.thresholdValue * 1.2 -> Color(0xFFDC2626) // Critical
        threshold.currentValue > threshold.thresholdValue -> Color(0xFFEA580C) // High
        threshold.currentValue > threshold.thresholdValue * 0.8 -> Color(0xFFF59E0B) // Medium
        else -> Color(0xFF10B981) // Safe
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(threshold.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text("${String.format("%.1f", threshold.currentValue)}${threshold.unit}", fontWeight = FontWeight.Medium, color = alertColor)
        Spacer(Modifier.width(8.dp))
        if (isExceeded) {
            Icon(Icons.Default.Warning, contentDescription = "Exceeded", tint = alertColor, modifier = Modifier.size(16.dp))
        } else {
            Icon(Icons.Default.CheckCircle, contentDescription = "OK", tint = alertColor, modifier = Modifier.size(16.dp))
        }
    }
}

/* -------------------- UI Components -------------------- */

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
            Text("Loading : True")
            Text("API Status: ${if (isConnected) "Connected ✅" else "Disconnected ❌"}")
            Text("Locations: ${locations.size}")
            Text("Error: None")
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

@Composable
fun ActiveAlertsSection() {
    val alerts = listOf(
        SimpleAlert("a1", "High Vibration", "Abnormal vibration detected", "High", Icons.Default.Vibration, Color(0xFFFF7043)),
        SimpleAlert("a2", "Heavy Rainfall", "Rain intensity increasing", "Medium", Icons.Default.WaterDrop, Color(0xFFFFA726))
    )
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .height(200.dp)
            .padding(horizontal = 16.dp)
    ) { items(alerts) { alert -> AlertCard(alert) } }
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

/* -------------------- Helper Functions -------------------- */

// Helper functions for risk display
fun getRiskColor(riskLevel: String): Color {
    return when (riskLevel.lowercase()) {
        "critical" -> Color(0xFFDC2626)
        "high" -> Color(0xFFEA580C)
        "medium", "moderate" -> Color(0xFFF59E0B)
        "low" -> Color(0xFF10B981)
        else -> Color(0xFF6B7280)
    }
}

fun getRiskProgress(riskLevel: String): Float {
    return when (riskLevel.lowercase()) {
        "critical" -> 1.0f
        "high" -> 0.75f
        "medium", "moderate" -> 0.5f
        "low" -> 0.25f
        else -> 0.0f
    }
}

fun getRiskDescription(riskLevel: String): String {
    return when (riskLevel.lowercase()) {
        "critical" -> "Immediate evacuation required. Extreme danger."
        "high" -> "High probability of rockfall. Avoid this area."
        "medium", "moderate" -> "Moderate risk detected. Exercise caution."
        "low" -> "Low risk. Normal operations may continue."
        else -> "Risk assessment unavailable."
    }
}

// Custom marker creation function - MOVED TO TOP LEVEL
fun createCustomMarker(context: Context, riskLevel: String, isSelected: Boolean): Drawable? {
    return try {
        // Create a bitmap for the custom marker
        val size = if (isSelected) 80 else 60
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Get color based on risk level
        val color = when (riskLevel.lowercase()) {
            "critical" -> android.graphics.Color.parseColor("#DC2626") // Red
            "high" -> android.graphics.Color.parseColor("#EA580C")      // Orange
            "medium", "moderate" -> android.graphics.Color.parseColor("#F59E0B") // Yellow
            "low" -> android.graphics.Color.parseColor("#10B981")       // Green
            else -> android.graphics.Color.parseColor("#6B7280")        // Gray
        }

        // Create paint for the marker
        val paint = android.graphics.Paint().apply {
            this.color = color
            isAntiAlias = true
            style = android.graphics.Paint.Style.FILL
        }

        val strokePaint = android.graphics.Paint().apply {
            this.color = if (isSelected) android.graphics.Color.WHITE else android.graphics.Color.BLACK
            isAntiAlias = true
            style = android.graphics.Paint.Style.STROKE
            strokeWidth = if (isSelected) 6f else 3f
        }

        val textPaint = android.graphics.Paint().apply {
            this.color = android.graphics.Color.WHITE
            textSize = if (isSelected) 28f else 20f
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            isFakeBoldText = true
        }

        val centerX = size / 2f
        val centerY = size / 2f
        val radius = (size / 2f) - 5f

        // Draw the circle
        canvas.drawCircle(centerX, centerY, radius, paint)
        canvas.drawCircle(centerX, centerY, radius, strokePaint)

        // Draw the mining symbol (M for Mine)
        val symbol = "M"
        canvas.drawText(symbol, centerX, centerY + textPaint.textSize / 3, textPaint)

        // Convert bitmap to drawable
        android.graphics.drawable.BitmapDrawable(context.resources, bitmap)
    } catch (e: Exception) {
        // Fallback to default marker if creation fails
        ContextCompat.getDrawable(context, android.R.drawable.ic_menu_mylocation)
    }
}

/* -------------------- Data Classes -------------------- */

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

data class ThresholdStatus(
    val name: String,
    val currentValue: Double,
    val thresholdValue: Double,
    val unit: String
)
