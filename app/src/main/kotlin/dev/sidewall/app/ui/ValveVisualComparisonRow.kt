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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import dev.sidewall.core.RimDepthTier
import dev.sidewall.core.ValveType

/**
 * Clean visual comparison diagram of Presta, Schrader, and Dunlop/Woods bicycle valves
 * so riders can spot their valve stem immediately and tap to select it.
 */
@Composable
fun ValveVisualComparisonRow(
    selectedValve: ValveType? = null,
    onSelectValve: ((ValveType) -> Unit)? = null
) {
    val items = listOf(
        Triple(ValveType.PRESTA, "Presta", "Thin · tip nut"),
        Triple(ValveType.SCHRADER, "Schrader", "Car tire style"),
        Triple(ValveType.DUNLOP, "Dunlop", "Collar nut")
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { (type, title, caption) ->
            val isSelected = selectedValve == type
            val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
            val bgColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f) else MaterialTheme.colorScheme.surface
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(bgColor)
                    .border(if (isSelected) 2.dp else 1.dp, borderColor, RoundedCornerShape(14.dp))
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
                    .padding(vertical = 12.dp, horizontal = 6.dp)
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(16.dp)
                    )
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ValveSilhouette(valveType = type, highlight = isSelected)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Interactive bottom sheet for picking BOTH valve type (Presta / Schrader / Dunlop)
 * AND Presta stem length / rim depth — without prematurely dismissing on first tap.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ValvePickerSheet(
    selectedValve: ValveType,
    selectedRimDepthMm: Int? = null,
    selectedStemLengthMm: Int? = null,
    valveBitmap: Bitmap? = null,
    hasCapableVlm: Boolean = false,
    isClassifyingValve: Boolean = false,
    valveAiHint: String? = null,
    onSelectValve: (ValveType) -> Unit,
    onSaveValveAndStem: ((ValveType, Int?, Int?) -> Unit)? = null,
    onSnapValvePhoto: (() -> Unit)? = null,
    onPickValvePhoto: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val palette = SidewallTheme.palette
    val neutralOutlined = ButtonDefaults.outlinedButtonColors(
        contentColor = MaterialTheme.colorScheme.onSurface
    )

    var draftValve by remember(selectedValve) { mutableStateOf(selectedValve) }
    var draftRimDepthMm by remember(selectedRimDepthMm) { mutableStateOf(selectedRimDepthMm) }
    var draftStemMm by remember(selectedStemLengthMm) { mutableStateOf(selectedStemLengthMm) }
    val activeTier = RimDepthTier.fromRimDepthMm(draftRimDepthMm) ?: RimDepthTier.fromStemLengthMm(draftStemMm)

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Valve & stem length",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Match your wheel's valve. (Presta rims only fit Presta; wider Schrader/Dunlop rims can switch.)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (valveAiHint != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = valveAiHint,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            ValveVisualComparisonRow(
                selectedValve = draftValve,
                onSelectValve = { picked ->
                    draftValve = picked
                    if (picked != ValveType.PRESTA) {
                        draftStemMm = null
                    }
                    if (onSaveValveAndStem == null && picked != ValveType.PRESTA) {
                        onSelectValve(picked)
                        onDismiss()
                    }
                }
            )

            if (draftValve == ValveType.PRESTA) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Pick your rim height (sets stem length)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    RimDepthComparisonRow(
                        selectedTier = activeTier,
                        onSelectTier = { tier ->
                            draftRimDepthMm = tier.representativeDepthMm
                            draftStemMm = tier.recommendedStemMm
                        }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(48, 60, 80).forEach { stemMm ->
                            FilterChip(
                                selected = draftStemMm == stemMm,
                                onClick = {
                                    draftStemMm = stemMm
                                    if (draftRimDepthMm == null) {
                                        draftRimDepthMm = RimDepthTier.fromStemLengthMm(stemMm)?.representativeDepthMm
                                    }
                                },
                                colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                label = {
                                    Text(
                                        text = "$stemMm mm",
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Button(
                enabled = draftValve != ValveType.UNKNOWN,
                onClick = {
                    if (onSaveValveAndStem != null) {
                        onSaveValveAndStem(draftValve, draftRimDepthMm, draftStemMm)
                    } else {
                        onSelectValve(draftValve)
                    }
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                val saveLabel = when {
                    draftValve == ValveType.PRESTA && draftStemMm != null -> "Save Presta (${draftStemMm} mm stem)"
                    draftValve == ValveType.UNKNOWN -> "Pick a valve above"
                    else -> "Save ${draftValve.displayName.substringBefore(" (")}"
                }
                Text(saveLabel)
            }

            if (onSnapValvePhoto != null || onPickValvePhoto != null) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text(
                    text = if (hasCapableVlm) {
                        "Or snap a valve photo to detect on-device"
                    } else {
                        "Not sure? Save a valve photo for the bike shop"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (isClassifyingValve) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(
                            text = "Checking valve photo on-device…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else if (valveBitmap != null) {
                    Image(
                        bitmap = valveBitmap.asImageBitmap(),
                        contentDescription = "Valve stem photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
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

    Canvas(modifier = Modifier.size(width = 56.dp, height = 66.dp)) {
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
                drawRect(accent, Offset(cx - 11f, rimY - 7f), Size(22f, 7f))
                // Skinny 6mm stem
                drawRect(metal, Offset(cx - 5f, size.height * 0.28f), Size(10f, rimY - size.height * 0.28f))
                // Narrow threaded tip + tiny locknut at top
                drawRect(metal, Offset(cx - 2.5f, size.height * 0.14f), Size(5f, size.height * 0.14f))
                drawRoundRect(accent, Offset(cx - 5.5f, size.height * 0.06f), Size(11f, size.height * 0.10f), CornerRadius(3f, 3f))
            }
            ValveType.DUNLOP -> {
                // Wide 8mm base stem
                drawRect(metal, Offset(cx - 9f, size.height * 0.44f), Size(18f, rimY - size.height * 0.44f))
                // Distinctive Dunlop knurled collar nut midway up
                drawRoundRect(accent, Offset(cx - 12f, size.height * 0.32f), Size(24f, size.height * 0.13f), CornerRadius(3f, 3f))
                // Narrow upper tube above collar nut
                drawRect(metal, Offset(cx - 5f, size.height * 0.14f), Size(10f, size.height * 0.18f))
            }
            else -> {
                // Thick 8mm car-style rubber/metal stem (Schrader)
                drawRoundRect(metal, Offset(cx - 10f, size.height * 0.18f), Size(20f, rimY - size.height * 0.18f), CornerRadius(4f, 4f))
                // Recessed inner bore + center pin
                drawRect(Color(0xFFF3F4F6), Offset(cx - 5.5f, size.height * 0.18f), Size(11f, size.height * 0.14f))
                drawRect(accent, Offset(cx - 2f, size.height * 0.21f), Size(4f, size.height * 0.11f))
            }
        }
    }
}
