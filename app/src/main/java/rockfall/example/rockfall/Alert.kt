package rockfall.example.rockfall

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

data class Alert(
    val id: String,
    val title: String,
    val subtitle: String,
    val timestamp: String,
    val severity: String,
    val icon: ImageVector,
    val iconColor: Color,
    val backgroundColor: Color
)


