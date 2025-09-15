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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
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
fun AlertsScreen(navController: NavHostController) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Alert Areas",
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
                // High Risk Section
                RiskSectionHeader(title = "High Risk")
            }

            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AlertAreaCard(
                        icon = Icons.Default.Warning,
                        iconColor = Color.White,
                        iconBackgroundColor = Color(0xFFDC2626),
                        borderColor = Color(0xFFDC2626),
                        title = "Area A - North Face",
                        riskLevel = "High Risk",
                        riskColor = Color(0xFFDC2626),
                        description = "Frequent rockfall activity detected. Recent heavy rainfall has increased instability. Avoid this area."
                    )

                    AlertAreaCard(
                        icon = Icons.Default.Warning,
                        iconColor = Color.White,
                        iconBackgroundColor = Color(0xFFDC2626),
                        borderColor = Color(0xFFDC2626),
                        title = "Area C - Eagle's Pass",
                        riskLevel = "High Risk",
                        riskColor = Color(0xFFDC2626),
                        description = "Multiple sensors triggered. Significant seismic activity recorded in the last 24 hours. Immediate hazard."
                    )
                }
            }

            item {
                // Moderate Risk Section
                RiskSectionHeader(title = "Moderate Risk")
            }

            item {
                AlertAreaCard(
                    icon = Icons.Default.Warning,
                    iconColor = Color.White,
                    iconBackgroundColor = Color(0xFFEA580C),
                    borderColor = Color(0xFFFED7AA),
                    title = "Area B - West Ridge",
                    riskLevel = "Moderate Risk",
                    riskColor = Color(0xFFEA580C),
                    description = "Minor rockfalls detected. Soil moisture is high. Caution is advised, monitor for changes."
                )
            }

            item {
                // Low Risk Section
                RiskSectionHeader(title = "Low Risk")
            }

            item {
                AlertAreaCard(
                    icon = Icons.Default.CheckCircle,
                    iconColor = Color.White,
                    iconBackgroundColor = Color(0xFF059669),
                    borderColor = Color(0xFFBBF7D0),
                    title = "Area D - South Gully",
                    riskLevel = "Low Risk",
                    riskColor = Color(0xFF059669),
                    description = "No significant activity detected. Conditions are stable. Normal precautions apply."
                )
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
fun RiskSectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF111827),
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
fun AlertAreaCard(
    icon: ImageVector,
    iconColor: Color,
    iconBackgroundColor: Color,
    borderColor: Color,
    title: String,
    riskLevel: String,
    riskColor: Color,
    description: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .background(Color.White, RoundedCornerShape(12.dp))
            .clickable { /* Handle area click */ }
            .padding(16.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(iconBackgroundColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                modifier = Modifier.size(24.dp),
                tint = iconColor
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF111827)
            )
            Text(
                text = riskLevel,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = riskColor
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = description,
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                color = Color(0xFF6B7280),
                lineHeight = 20.sp
            )
        }

        Icon(
            imageVector = Icons.Default.ArrowBack,
            contentDescription = "View details",
            modifier = Modifier
                .size(16.dp)
                .padding(top = 4.dp),
            tint = Color(0xFF9CA3AF)
        )
    }
}
