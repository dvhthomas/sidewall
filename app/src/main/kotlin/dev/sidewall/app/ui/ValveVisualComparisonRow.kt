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
 * Clean visual comparison diagram of Presta and Schrader bicycle valves
 * so riders can spot their valve stem immediately (or tap to select it).
 */
@Composable
fun ValveVisualComparisonRow(
    selectedValve: ValveType? = null,
    onSelectValve: ((ValveType) -> Unit)? = null
) {
    val items = listOf(
        Triple(ValveType.PRESTA, "Presta", "Skinny (6mm)\nTip locknut"),
        Triple(ValveType.SCHRADER, "Schrader", "Car-style (8mm)\nCenter pin")
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items.forEach { (type, title, caption) ->
            val isSelected = selectedValve == type
            val borderColor = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
            val bgColor = if (isSelected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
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
                    .padding(vertical = 10.dp, horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ValveSilhouette(valveType = type, highlight = isSelected)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ValveSilhouette(valveType: ValveType, highlight: Boolean) {
    val palette = SidewallTheme.palette
    val metal = if (highlight) palette.valveMetalDark else palette.valveMetalLight
    val rim = palette.valveRim
    val accent = palette.valveAccent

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

        if (valveType == ValveType.PRESTA) {
            // Rim locknut
            drawRect(accent, Offset(cx - 12f, rimY - 7f), Size(24f, 7f))
            // Skinny 6mm stem
            drawRect(metal, Offset(cx - 6f, size.height * 0.28f), Size(12f, rimY - size.height * 0.28f))
            // Narrow threaded tip + tiny locknut at top
            drawRect(metal, Offset(cx - 3f, size.height * 0.14f), Size(6f, size.height * 0.14f))
            drawRoundRect(accent, Offset(cx - 6f, size.height * 0.06f), Size(12f, size.height * 0.10f), CornerRadius(3f, 3f))
        } else {
            // Thick 8mm car-style rubber/metal stem
            drawRoundRect(metal, Offset(cx - 11f, size.height * 0.18f), Size(22f, rimY - size.height * 0.18f), CornerRadius(4f, 4f))
            // Recessed inner bore + center pin
            drawRect(Color(0xFFF3F4F6), Offset(cx - 6f, size.height * 0.18f), Size(12f, size.height * 0.14f))
            drawRect(accent, Offset(cx - 2f, size.height * 0.21f), Size(4f, size.height * 0.11f))
        }
    }
}
