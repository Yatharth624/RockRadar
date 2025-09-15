package rockfall.example.rockfall

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SignalWifiOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SensorsScreen(navController: NavHostController) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Sensor Management",
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.navigateUp() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { navController.navigate("settings") }) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                }
            )
        },
        bottomBar = {
            BottomNavigationBar(navController = navController)
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFFF9FAFB)),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
            }

            item {
                // All Sensors Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "All Sensors (12)",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF111827)
                    )
                }
            }

            items(getSensorList()) { sensor ->
                SensorCard(
                    sensor = sensor,
                    onClick = { /* Handle sensor click */ }
                )
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
fun SensorCard(
    sensor: SensorData,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(12.dp))
            .background(Color.White, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(sensor.backgroundColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = sensor.icon,
                contentDescription = sensor.status,
                modifier = Modifier.size(24.dp),
                tint = sensor.iconColor
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = sensor.name,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF111827)
            )
            Text(
                text = sensor.status,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = sensor.statusColor
            )
        }

        IconButton(
            onClick = { /* Handle menu click */ }
        ) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "More options",
                modifier = Modifier.size(20.dp),
                tint = Color(0xFF9CA3AF)
            )
        }
    }
}

data class SensorData(
    val name: String,
    val status: String,
    val icon: ImageVector,
    val iconColor: Color,
    val backgroundColor: Color,
    val statusColor: Color
)

fun getSensorList(): List<SensorData> {
    return listOf(
        SensorData(
            name = "Sensor 01A",
            status = "Working",
            icon = Icons.Default.Sensors,
            iconColor = Color.White,
            backgroundColor = Color(0xFF10B981),
            statusColor = Color(0xFF059669)
        ),
        SensorData(
            name = "Sensor 02B",
            status = "Needs Maintenance",
            icon = Icons.Default.Build,
            iconColor = Color.White,
            backgroundColor = Color(0xFFF59E0B),
            statusColor = Color(0xFFEA580C)
        ),
        SensorData(
            name = "Sensor 03C",
            status = "Offline",
            icon = Icons.Default.SignalWifiOff,
            iconColor = Color.White,
            backgroundColor = Color(0xFFEF4444),
            statusColor = Color(0xFFDC2626)
        ),
        SensorData(
            name = "Sensor 04D",
            status = "Working",
            icon = Icons.Default.Sensors,
            iconColor = Color.White,
            backgroundColor = Color(0xFF10B981),
            statusColor = Color(0xFF059669)
        ),
        SensorData(
            name = "Sensor 05E",
            status = "Working",
            icon = Icons.Default.Sensors,
            iconColor = Color.White,
            backgroundColor = Color(0xFF10B981),
            statusColor = Color(0xFF059669)
        ),
        SensorData(
            name = "Sensor 06F",
            status = "Offline",
            icon = Icons.Default.SignalWifiOff,
            iconColor = Color.White,
            backgroundColor = Color(0xFFEF4444),
            statusColor = Color(0xFFDC2626)
        ),
        SensorData(
            name = "Sensor 07G",
            status = "Working",
            icon = Icons.Default.Sensors,
            iconColor = Color.White,
            backgroundColor = Color(0xFF10B981),
            statusColor = Color(0xFF059669)
        ),
        SensorData(
            name = "Sensor 08H",
            status = "Needs Maintenance",
            icon = Icons.Default.Build,
            iconColor = Color.White,
            backgroundColor = Color(0xFFF59E0B),
            statusColor = Color(0xFFEA580C)
        ),
        SensorData(
            name = "Sensor 09I",
            status = "Working",
            icon = Icons.Default.Sensors,
            iconColor = Color.White,
            backgroundColor = Color(0xFF10B981),
            statusColor = Color(0xFF059669)
        ),
        SensorData(
            name = "Sensor 10J",
            status = "Working",
            icon = Icons.Default.Sensors,
            iconColor = Color.White,
            backgroundColor = Color(0xFF10B981),
            statusColor = Color(0xFF059669)
        ),
        SensorData(
            name = "Sensor 11K",
            status = "Offline",
            icon = Icons.Default.SignalWifiOff,
            iconColor = Color.White,
            backgroundColor = Color(0xFFEF4444),
            statusColor = Color(0xFFDC2626)
        ),
        SensorData(
            name = "Sensor 12L",
            status = "Working",
            icon = Icons.Default.Sensors,
            iconColor = Color.White,
            backgroundColor = Color(0xFF10B981),
            statusColor = Color(0xFF059669)
        )
    )
}


