package dev.sidewall.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.sidewall.core.BikeProfile
import dev.sidewall.core.WheelSpecRecord

@Composable
fun MoveWheelToBikeDialog(
    sourceBike: BikeProfile,
    wheel: WheelSpecRecord,
    otherBikes: List<BikeProfile>,
    onConfirm: (targetBikeId: String, movePhotos: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTargetBikeId by rememberSaveable(sourceBike.id, wheel.id) {
        mutableStateOf(otherBikes.singleOrNull()?.id)
    }
    var movePhotos by rememberSaveable(sourceBike.id, wheel.id) {
        mutableStateOf(sourceBike.photos.isNotEmpty() && sourceBike.wheels.size == 1)
    }

    val selectedTarget = otherBikes.firstOrNull { it.id == selectedTargetBikeId }
    val sizeSummary = wheel.etrtoCode ?: wheel.sourceMarking

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Move to Another Bike") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Move ${wheel.displayHeading} ($sizeSummary) from ${sourceBike.name} to:",
                    style = MaterialTheme.typography.bodyMedium
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (bike in otherBikes) {
                        val isSelected = bike.id == selectedTargetBikeId
                        val wheelCountLabel = when (bike.wheels.size) {
                            0 -> "No wheelsets yet"
                            1 -> "1 wheelset"
                            else -> "${bike.wheels.size} wheelsets"
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.RadioButton) {
                                    selectedTargetBikeId = bike.id
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = null
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = bike.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = wheelCountLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                if (selectedTarget != null && selectedTarget.wheels.isNotEmpty()) {
                    Text(
                        text = "Added alongside ${selectedTarget.name}'s existing wheelset(s).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (sourceBike.photos.isNotEmpty()) {
                    val photoWord = if (sourceBike.photos.size == 1) "photo" else "photos"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Checkbox) { movePhotos = !movePhotos }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = movePhotos,
                            onCheckedChange = null
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Also move ${sourceBike.photos.size} saved $photoWord",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))
            }
        },
        confirmButton = {
            Button(
                enabled = selectedTargetBikeId != null,
                onClick = {
                    val targetId = selectedTargetBikeId ?: return@Button
                    onConfirm(targetId, movePhotos && sourceBike.photos.isNotEmpty())
                }
            ) {
                Text("Move")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
