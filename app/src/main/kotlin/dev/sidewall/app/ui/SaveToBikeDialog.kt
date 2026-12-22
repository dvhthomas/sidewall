package dev.sidewall.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.sidewall.core.BikePhotoKind
import dev.sidewall.core.GarageNaming
import dev.sidewall.core.BikeProfile
import dev.sidewall.core.ValveType
import dev.sidewall.core.WheelPosition

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SaveToBikeDialog(
    existingBikes: List<BikeProfile>,
    defaultPhotoKind: BikePhotoKind,
    defaultValve: ValveType = ValveType.UNKNOWN,
    hasPhoto: Boolean,
    onConfirm: (
        bikeId: String?,
        bikeName: String,
        position: WheelPosition,
        valve: ValveType,
        photoKind: BikePhotoKind
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedBikeId by rememberSaveable { mutableStateOf<String?>(null) }
    var bikeName by rememberSaveable { mutableStateOf("") }
    var position by rememberSaveable { mutableStateOf(WheelPosition.BOTH) }
    var valve by rememberSaveable { mutableStateOf(defaultValve) }
    var photoKind by rememberSaveable { mutableStateOf(defaultPhotoKind) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save to My Bikes") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (existingBikes.isNotEmpty()) {
                    Text("Pick an existing bike or type a new name:", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        existingBikes.forEach { bike ->
                            FilterChip(
                                selected = selectedBikeId == bike.id,
                                onClick = {
                                    selectedBikeId = bike.id
                                    bikeName = bike.name
                                },
                                label = { Text(bike.name) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = bikeName,
                    onValueChange = {
                        bikeName = it
                        selectedBikeId = null
                    },
                    label = { Text("Bike name") },
                    placeholder = { Text("e.g. Peter's bike, My green bike") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                val mergeTarget = GarageNaming.findBikeByName(existingBikes, bikeName)
                if (mergeTarget != null && selectedBikeId == null) {
                    Text(
                        "This adds to your existing bike \"${mergeTarget.name}\".",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }

                Text("Which wheel?", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WheelPosition.entries.forEach { pos ->
                        FilterChip(
                            selected = position == pos,
                            onClick = { position = pos },
                            label = { Text(pos.displayName) }
                        )
                    }
                }

                Text("Valve type", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ValveType.entries.forEach { v ->
                        FilterChip(
                            selected = valve == v,
                            onClick = { valve = v },
                            label = { Text(v.name.lowercase().replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }

                if (hasPhoto) {
                    Text("Attach captured photo as:", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BikePhotoKind.entries.forEach { kind ->
                            FilterChip(
                                selected = photoKind == kind,
                                onClick = { photoKind = kind },
                                label = { Text(kind.displayName) }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = bikeName.trim().ifEmpty { "My Bike" }
                    onConfirm(selectedBikeId, clean, position, valve, photoKind)
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
