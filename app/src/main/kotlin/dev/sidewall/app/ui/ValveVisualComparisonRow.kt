package dev.sidewall.app.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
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
        Triple(ValveType.PRESTA, "Presta", "Thin · tip nut"),
        Triple(ValveType.SCHRADER, "Schrader", "Like a car tire")
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items.forEach { (type, title, caption) ->
            val isSelected = selectedValve == type
            val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
            val bgColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(bgColor)
                    .border(if (isSelected) 2.dp else 1.dp, borderColor, RoundedCornerShape(16.dp))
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
                    .padding(vertical = 14.dp, horizontal = 10.dp)
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(18.dp)
                    )
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ValveSilhouette(valveType = type, highlight = isSelected)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Guided bottom sheet for picking a bike's valve stem with two large visual choices
 * and an optional photo shortcut for the bike shop.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ValvePickerSheet(
    selectedValve: ValveType,
    valveBitmap: Bitmap? = null,
    onSelectValve: (ValveType) -> Unit,
    onSnapValvePhoto: (() -> Unit)? = null,
    onPickValvePhoto: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val palette = SidewallTheme.palette
    val neutralOutlined = ButtonDefaults.outlinedButtonColors(
        contentColor = MaterialTheme.colorScheme.onSurface
    )

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Pick your valve stem",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Tap the one that matches your wheel.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            ValveVisualComparisonRow(
                selectedValve = selectedValve,
                onSelectValve = { picked ->
                    onSelectValve(picked)
                    onDismiss()
                }
            )

            if (selectedValve == ValveType.PRESTA) {
                Text(
                    text = "Presta stem length by rim depth",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                RimDepthComparisonRow()
            }

            if (onSnapValvePhoto != null || onPickValvePhoto != null) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text(
                    text = "Not sure? Snap a photo for the shop",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (valveBitmap != null) {
                    Image(
                        bitmap = valveBitmap.asImageBitmap(),
                        contentDescription = "Valve stem photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.mediaBackdrop)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (onSnapValvePhoto != null) {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onSnapValvePhoto()
                            },
                            colors = neutralOutlined,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (valveBitmap == null) "Take Photo" else "Retake")
                        }
                    }
                    if (onPickValvePhoto != null) {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onPickValvePhoto()
                            },
                            colors = neutralOutlined,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Gallery")
                        }
                    }
                }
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

    Canvas(modifier = Modifier.size(width = 64.dp, height = 72.dp)) {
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
