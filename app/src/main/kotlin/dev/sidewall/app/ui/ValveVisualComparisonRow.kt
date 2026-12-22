package dev.sidewall.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.sidewall.core.ValveType

/**
 * Clean visual comparison diagram of Presta, Schrader, and Dunlop bicycle valves
 * so riders can spot their valve stem immediately (or tap to select it).
 */
@Composable
fun ValveVisualComparisonRow(
    selectedValve: ValveType? = null,
    onSelectValve: ((ValveType) -> Unit)? = null
) {
    val items = listOf(
        Triple(ValveType.PRESTA, "Presta", "Skinny (6mm)\nTip locknut"),
        Triple(ValveType.SCHRADER, "Schrader", "Car-style (8mm)\nCenter pin"),
        Triple(ValveType.DUNLOP, "Dunlop", "Collar nut\nDutch / city")
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { (type, title, caption) ->
            val isSelected = selectedValve == type
            val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else Color(0x33FFFFFF)
            val bgColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bgColor)
                    .border(if (isSelected) 2.dp else 1.dp, borderColor, RoundedCornerShape(12.dp))
                    .then(
                        if (onSelectValve != null) {
                            Modifier.selectable(
                                selected = isSelected,
                                role = Role.RadioButton,
                                onClick = { onSelectValve(type) }
                            )
                        } else {
                            Modifier
                        }
                    )
                    .padding(vertical = 10.dp, horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ValveSilhouette(valveType = type, highlight = isSelected)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}

@Composable
private fun ValveSilhouette(valveType: ValveType, highlight: Boolean) {
    val metal = if (highlight) Color(0xFFD9F95B) else Color(0xFFD0D7E2)
    val rim = Color(0xFF4B5565)
    val accent = Color(0xFF7FD4FF)

    Canvas(modifier = Modifier.size(width = 56.dp, height = 64.dp)) {
        val cx = size.width / 2f
        val rimY = size.height * 0.80f
        // Rim cross-section bar at bottom
        drawRoundRect(
            color = rim,
            topLeft = Offset(4f, rimY),
            size = Size(size.width - 8f, size.height * 0.16f),
            cornerRadius = CornerRadius(6f, 6f)
        )

        when (valveType) {
            ValveType.PRESTA -> {
                // Rim locknut
                drawRect(accent, Offset(cx - 12f, rimY - 7f), Size(24f, 7f))
                // Skinny 6mm stem
                drawRect(metal, Offset(cx - 6f, size.height * 0.28f), Size(12f, rimY - size.height * 0.28f))
                // Narrow threaded tip + tiny locknut at top
                drawRect(metal, Offset(cx - 3f, size.height * 0.14f), Size(6f, size.height * 0.14f))
                drawRoundRect(accent, Offset(cx - 6f, size.height * 0.06f), Size(12f, size.height * 0.10f), CornerRadius(3f, 3f))
            }
            ValveType.SCHRADER -> {
                // Thick 8mm car-style rubber/metal stem
                drawRoundRect(metal, Offset(cx - 11f, size.height * 0.18f), Size(22f, rimY - size.height * 0.18f), CornerRadius(4f, 4f))
                // Recessed inner bore + center pin
                drawRect(Color(0xFF15181F), Offset(cx - 6f, size.height * 0.18f), Size(12f, size.height * 0.14f))
                drawRect(accent, Offset(cx - 2f, size.height * 0.21f), Size(4f, size.height * 0.11f))
            }
            else -> {
                // Dunlop: thick base + knurled collar nut + narrow top neck
                drawRect(metal, Offset(cx - 10f, size.height * 0.44f), Size(20f, rimY - size.height * 0.44f))
                drawRoundRect(accent, Offset(cx - 13f, size.height * 0.32f), Size(26f, size.height * 0.12f), CornerRadius(3f, 3f))
                drawRect(metal, Offset(cx - 5f, size.height * 0.12f), Size(10f, size.height * 0.20f))
            }
        }
    }
}
