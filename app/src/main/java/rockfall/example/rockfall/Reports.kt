package rockfall.example.rockfall

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(navController: NavHostController) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Historical Data",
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
                .background(Color.White),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
            }

            item {
                MetricSection(
                    title = "Slope Angle",
                    subtitle = "Slope Angle (Degrees)",
                    value = "35°",
                    change = "+2%",
                    isPositive = true,
                    chartType = ChartType.LINE
                )
            }

            item {
                MetricSection(
                    title = "Rainfall",
                    subtitle = "Rainfall (mm)",
                    value = "120 mm",
                    change = "-5%",
                    isPositive = false,
                    chartType = ChartType.BAR
                )
            }

            item {
                MetricSection(
                    title = "Vibration Level",
                    subtitle = "Vibration Level (mm/s)",
                    value = "2.5 mm/s",
                    change = "+10%",
                    isPositive = true,
                    chartType = ChartType.LINE
                )
            }

            item {
                MetricSection(
                    title = "Rock Size",
                    subtitle = "Rock Size (cm)",
                    value = "50 cm",
                    change = "-3%",
                    isPositive = false,
                    chartType = ChartType.HORIZONTAL_BAR
                )
            }

            item {
                MetricSection(
                    title = "Soil Moisture",
                    subtitle = "Soil Moisture (%)",
                    value = "20%",
                    change = "+8%",
                    isPositive = true,
                    chartType = ChartType.LINE
                )
            }

            item {
                MetricSection(
                    title = "Temperature",
                    subtitle = "Temperature (°C)",
                    value = "25°C",
                    change = "+1%",
                    isPositive = true,
                    chartType = ChartType.LINE
                )
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
fun MetricSection(
    title: String,
    subtitle: String,
    value: String,
    change: String,
    isPositive: Boolean,
    chartType: ChartType
) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp)
    ) {
        Text(
            text = title,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF111418),
            modifier = Modifier.padding(bottom = 16.dp)
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = subtitle,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF111418)
            )

            Text(
                text = value,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF111418)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Last 30 Days",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF617589)
                )
                Text(
                    text = change,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isPositive) Color(0xFF078838) else Color(0xFFE73908)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (chartType) {
                ChartType.LINE -> LineChart()
                ChartType.BAR -> BarChart()
                ChartType.HORIZONTAL_BAR -> HorizontalBarChart()
            }

            // Chart labels
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                listOf("1", "5", "10", "15", "20", "25", "30").forEach { label ->
                    Text(
                        text = label,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF617589)
                    )
                }
            }
        }
    }
}

@Composable
fun LineChart() {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
    ) {
        val width = size.width
        val height = size.height
        val strokeWidth = 3.dp.toPx()

        // Sample data points for the line
        val points = listOf(
            Offset(0f, height * 0.7f),
            Offset(width * 0.08f, height * 0.15f),
            Offset(width * 0.16f, height * 0.28f),
            Offset(width * 0.24f, height * 0.62f),
            Offset(width * 0.32f, height * 0.22f),
            Offset(width * 0.40f, height * 0.68f),
            Offset(width * 0.48f, height * 0.41f),
            Offset(width * 0.56f, height * 0.30f),
            Offset(width * 0.64f, height * 0.81f),
            Offset(width * 0.72f, height * 0.99f),
            Offset(width * 0.80f, height * 0.01f),
            Offset(width * 0.88f, height * 0.54f),
            Offset(width * 0.96f, height * 0.86f),
            Offset(width, height * 0.17f)
        )

        // Draw the line
        val path = Path()
        points.forEachIndexed { index, point ->
            if (index == 0) {
                path.moveTo(point.x, point.y)
            } else {
                path.lineTo(point.x, point.y)
            }
        }

        drawPath(
            path = path,
            color = Color(0xFF617589),
            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round
            )
        )
    }
}

@Composable
fun BarChart() {
    val barHeights = listOf(0.4f, 1.0f, 0.8f, 0.8f, 0.2f, 0.8f, 0.0f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        barHeights.forEach { height ->
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .height((148 * height).dp)
                    .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                    .background(Color(0xFFF0F2F4))
            )
        }
    }
}

@Composable
fun HorizontalBarChart() {
    val barWidths = listOf(0.4f, 0.2f, 0.7f, 0.9f, 0.7f, 0.6f, 0.4f)
    val labels = listOf("1", "5", "10", "15", "20", "25", "30")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        barWidths.forEachIndexed { index, width ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = labels[index],
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF617589),
                    modifier = Modifier.width(16.dp)
                )
                Box(
                    modifier = Modifier
                        .height(16.dp)
                        .fillMaxWidth(width)
                        .clip(RoundedCornerShape(topEnd = 2.dp, bottomEnd = 2.dp))
                        .background(Color(0xFFF0F2F4))
                )
            }
        }
    }
}

enum class ChartType {
    LINE,
    BAR,
    HORIZONTAL_BAR
}


