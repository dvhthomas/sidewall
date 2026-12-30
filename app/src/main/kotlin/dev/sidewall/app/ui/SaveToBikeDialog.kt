package dev.sidewall.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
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
        photoKind: BikePhotoKind,
        wheelLabel: String,
        addAsSeparateSet: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedBikeId by rememberSaveable { mutableStateOf<String?>(null) }
    var bikeName by rememberSaveable { mutableStateOf("") }
    var position by rememberSaveable { mutableStateOf(WheelPosition.BOTH) }
    var selectedValve by rememberSaveable(defaultValve) { mutableStateOf(defaultValve) }
    var wheelLabel by rememberSaveable { mutableStateOf("") }
    var addAsSeparateSet by rememberSaveable { mutableStateOf(false) }

    val targetBike = selectedBikeId?.let { id -> existingBikes.firstOrNull { it.id == id } }
        ?: GarageNaming.findBikeByName(existingBikes, bikeName)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save to My Bikes") },
        text = {
            SaveToBikeFormContent(
                existingBikes = existingBikes,
                selectedBikeId = selectedBikeId,
                bikeName = bikeName,
                targetBike = targetBike,
                selectedValve = selectedValve,
                position = position,
                wheelLabel = wheelLabel,
                addAsSeparateSet = addAsSeparateSet,
                onSelectBike = { bike ->
                    selectedBikeId = bike.id
                    bikeName = bike.name
                },
                onBikeNameChange = {
                    bikeName = it
                    selectedBikeId = null
                },
                onSelectValve = { selectedValve = it },
                onSelectPosition = { position = it },
                onWheelLabelChange = { wheelLabel = it },
                onToggleSeparateSet = { addAsSeparateSet = !addAsSeparateSet }
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = bikeName.trim().ifEmpty { "My Bike" }
                    onConfirm(
                        selectedBikeId,
                        clean,
                        position,
                        selectedValve,
                        defaultPhotoKind,
                        wheelLabel.trim(),
                        addAsSeparateSet
                    )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SaveToBikeFormContent(
    existingBikes: List<BikeProfile>,
    selectedBikeId: String?,
    bikeName: String,
    targetBike: BikeProfile?,
    selectedValve: ValveType,
    position: WheelPosition,
    wheelLabel: String,
    addAsSeparateSet: Boolean,
    onSelectBike: (BikeProfile) -> Unit,
    onBikeNameChange: (String) -> Unit,
    onSelectValve: (ValveType) -> Unit,
    onSelectPosition: (WheelPosition) -> Unit,
    onWheelLabelChange: (String) -> Unit,
    onToggleSeparateSet: () -> Unit
) {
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
                        onClick = { onSelectBike(bike) },
                        label = { Text(bike.name) }
                    )
                }
            }
        }

        OutlinedTextField(
            value = bikeName,
            onValueChange = onBikeNameChange,
            label = { Text("Bike name", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            placeholder = { Text("e.g. Green Townie", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            supportingText = { Text("e.g. Peter's bike, My green commuter") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth()
        )

        if (targetBike != null && selectedBikeId == null) {
            Text(
                "Saves to your existing bike \"${targetBike.name}\".",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }

        Text("Valve stem", style = MaterialTheme.typography.labelMedium)
        if (selectedValve == ValveType.UNKNOWN) {
            Text(
                text = "Check while you're by your bike so you have it at the shop (optional).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        ValveVisualComparisonRow(
            selectedValve = selectedValve,
            onSelectValve = onSelectValve
        )

        Text("Which wheel?", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            WheelPosition.entries.forEach { pos ->
                FilterChip(
                    selected = position == pos,
                    onClick = { onSelectPosition(pos) },
                    label = { Text(pos.displayName) }
                )
            }
        }

        OutlinedTextField(
            value = wheelLabel,
            onValueChange = onWheelLabelChange,
            label = { Text("Wheelset label", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            placeholder = { Text("e.g. Gravel wheels", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            supportingText = { Text("Optional — e.g. Winter tires, Commuter set") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth()
        )

        if (targetBike != null && targetBike.wheels.isNotEmpty() && wheelLabel.isBlank()) {
            FilterChip(
                selected = addAsSeparateSet,
                onClick = onToggleSeparateSet,
                label = { Text("Keep existing & add as another set") }
            )
        }

        Spacer(Modifier.height(2.dp))
    }
}
