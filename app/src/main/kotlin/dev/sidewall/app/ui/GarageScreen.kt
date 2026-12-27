package dev.sidewall.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.sidewall.core.BikePhotoKind
import dev.sidewall.core.BikePhotoRecord
import dev.sidewall.core.BikeProfile
import dev.sidewall.core.WheelSpecRecord
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GarageScreen(
    bikes: List<BikeProfile>,
    photoFiles: Map<String, File>,
    statusToast: String?,
    onBack: () -> Unit,
    onShowMechanic: (BikeProfile, WheelSpecRecord) -> Unit,
    onAddPhotoToBike: (BikeProfile, BikePhotoKind) -> Unit,
    onExportSample: (BikeProfile, BikePhotoRecord) -> Unit,
    onRenameBike: (BikeProfile, String) -> Unit,
    onDeleteBike: (BikeProfile) -> Unit,
    onRenameWheel: (BikeProfile, String, String) -> Unit = { _, _, _ -> },
    onDeleteWheel: (BikeProfile, String) -> Unit = { _, _ -> }
) {
    // Dialog targets are stored by id so they survive rotation; the bike is re-resolved from the list.
    var renamingBikeId by rememberSaveable { mutableStateOf<String?>(null) }
    var deletingBikeId by rememberSaveable { mutableStateOf<String?>(null) }
    var photoKindTargetId by rememberSaveable { mutableStateOf<String?>(null) }
    var renamingWheelBikeId by rememberSaveable { mutableStateOf<String?>(null) }
    var renamingWheelKey by rememberSaveable { mutableStateOf<String?>(null) }
    var deletingWheelBikeId by rememberSaveable { mutableStateOf<String?>(null) }
    var deletingWheelKey by rememberSaveable { mutableStateOf<String?>(null) }

    val renamingBike = bikes.firstOrNull { it.id == renamingBikeId }
    val deletingBike = bikes.firstOrNull { it.id == deletingBikeId }
    val photoKindTarget = bikes.firstOrNull { it.id == photoKindTargetId }
    val renamingWheelBike = bikes.firstOrNull { it.id == renamingWheelBikeId }
    val renamingWheel = renamingWheelBike?.wheels?.firstOrNull { wheelKey(it) == renamingWheelKey }
    val deletingWheelBike = bikes.firstOrNull { it.id == deletingWheelBikeId }
    val deletingWheel = deletingWheelBike?.wheels?.firstOrNull { wheelKey(it) == deletingWheelKey }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = { Text("My Bikes (${bikes.size})") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to camera")
                    }
                },
                actions = {
                    if (bikes.isNotEmpty()) {
                        // Single brand-color primary action on My Bikes
                        Button(
                            onClick = onBack,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Scan")
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (bikes.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.DirectionsBike,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "No bikes saved yet",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Scan any tire or wheel rim and tap \"Save to Bike\" to keep sizes for your bikes, wheelsets, and family ready for the bike shop—100% offline on this phone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(20.dp))
                Button(onClick = onBack) {
                    Text("Scan a Tire Now")
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (statusToast != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = statusToast,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier
                                    .semantics { liveRegion = LiveRegionMode.Polite }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
                items(bikes, key = { it.id }) { bike ->
                    BikeProfileCard(
                        bike = bike,
                        photoFiles = photoFiles,
                        onShowMechanic = { wheel -> onShowMechanic(bike, wheel) },
                        onAddPhoto = { photoKindTargetId = bike.id },
                        onExportSample = { photo -> onExportSample(bike, photo) },
                        onRename = { renamingBikeId = bike.id },
                        onDelete = { deletingBikeId = bike.id },
                        onRenameWheel = { wheel ->
                            renamingWheelBikeId = bike.id
                            renamingWheelKey = wheelKey(wheel)
                        },
                        onDeleteWheel = { wheel ->
                            deletingWheelBikeId = bike.id
                            deletingWheelKey = wheelKey(wheel)
                        }
                    )
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }

    renamingBike?.let { target ->
        var draft by rememberSaveable(target.id) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renamingBikeId = null },
            title = { Text("Rename Bike") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = draft.isNotBlank(),
                    onClick = {
                        onRenameBike(target, draft.trim())
                        renamingBikeId = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renamingBikeId = null }) { Text("Cancel") }
            }
        )
    }

    deletingBike?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingBikeId = null },
            title = { Text("Delete ${target.name}?") },
            text = {
                Text(
                    "This removes ${target.name} and its ${target.photos.size} saved photo(s) from this phone. This cannot be undone."
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    onClick = {
                        onDeleteBike(target)
                        deletingBikeId = null
                    }
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingBikeId = null }) { Text("Cancel") }
            }
        )
    }

    if (renamingWheelBike != null && renamingWheel != null) {
        var draftLabel by rememberSaveable(renamingWheelBike.id, renamingWheelKey) {
            mutableStateOf(renamingWheel.label)
        }
        AlertDialog(
            onDismissRequest = {
                renamingWheelBikeId = null
                renamingWheelKey = null
            },
            title = { Text("Name Wheelset or Tire Set") },
            text = {
                OutlinedTextField(
                    value = draftLabel,
                    onValueChange = { draftLabel = it },
                    label = { Text("Label (leave blank for default)") },
                    placeholder = { Text("e.g. Gravel wheelset, Winter tires") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameWheel(renamingWheelBike, wheelKey(renamingWheel), draftLabel.trim())
                        renamingWheelBikeId = null
                        renamingWheelKey = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        renamingWheelBikeId = null
                        renamingWheelKey = null
                    }
                ) { Text("Cancel") }
            }
        )
    }

    if (deletingWheelBike != null && deletingWheel != null) {
        AlertDialog(
            onDismissRequest = {
                deletingWheelBikeId = null
                deletingWheelKey = null
            },
            title = { Text("Remove ${deletingWheel.displayHeading}?") },
            text = {
                Text("Removes this tire/wheelset entry from ${deletingWheelBike.name}.")
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    onClick = {
                        onDeleteWheel(deletingWheelBike, wheelKey(deletingWheel))
                        deletingWheelBikeId = null
                        deletingWheelKey = null
                    }
                ) { Text("Remove") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        deletingWheelBikeId = null
                        deletingWheelKey = null
                    }
                ) { Text("Cancel") }
            }
        )
    }

    photoKindTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { photoKindTargetId = null },
            title = { Text("Attach Photo to ${target.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pick a photo from your gallery for:", style = MaterialTheme.typography.bodyMedium)
                    BikePhotoKind.entries.forEach { kind ->
                        OutlinedButton(
                            onClick = {
                                photoKindTargetId = null
                                onAddPhotoToBike(target, kind)
                            },
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(kind.displayName)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { photoKindTargetId = null }) { Text("Cancel") }
            }
        )
    }
}

private fun wheelKey(wheel: WheelSpecRecord): String =
    wheel.id.ifBlank { "${wheel.position.name}_${wheel.sourceMarking}" }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BikeProfileCard(
    bike: BikeProfile,
    photoFiles: Map<String, File>,
    onShowMechanic: (WheelSpecRecord) -> Unit,
    onAddPhoto: () -> Unit,
    onExportSample: (BikePhotoRecord) -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onRenameWheel: (WheelSpecRecord) -> Unit,
    onDeleteWheel: (WheelSpecRecord) -> Unit
) {
    val neutralOutlined = ButtonDefaults.outlinedButtonColors(
        contentColor = MaterialTheme.colorScheme.onSurface
    )

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        Icons.AutoMirrored.Rounded.DirectionsBike,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = bike.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row {
                    IconButton(onClick = onRename) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = "Rename ${bike.name}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = "Delete ${bike.name}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Wheel / tire sets with clear Tire / Tube / Rim pills and lightweight CRUD
            for (wheel in bike.wheels) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = wheel.displayHeading,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onRenameWheel(wheel) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = "Label ${wheel.displayHeading}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = { onDeleteWheel(wheel) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Remove ${wheel.displayHeading}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                            OutlinedButton(
                                onClick = { onShowMechanic(wheel) },
                                colors = neutralOutlined,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.Badge, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Shop Card")
                            }
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        wheel.etrtoCode?.let { code ->
                            PartBadge(kind = PartKind.TIRE, text = "Tire $code")
                        }
                        val friendlyValve = wheel.valveType.displayName.substringBefore(" (")
                        PartBadge(
                            kind = PartKind.INNER_TUBE,
                            text = friendlyValve
                        )
                        val rimText = if (wheel.innerRimWidthMm != null) {
                            "Rim ${wheel.bsdMm}×${wheel.innerRimWidthMm}"
                        } else {
                            "Rim ${wheel.bsdMm} mm"
                        }
                        PartBadge(kind = PartKind.WHEEL_RIM, text = rimText)
                    }
                }
            }

            // Saved photos decoded asynchronously off the Main thread
            if (bike.photos.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(bike.photos, key = { it.id }) { photo ->
                        GaragePhotoTile(
                            photo = photo,
                            file = photoFiles[photo.id],
                            onExport = { onExportSample(photo) }
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onAddPhoto,
                colors = neutralOutlined,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Photo")
            }
        }
    }
}

@Composable
private fun GaragePhotoTile(
    photo: BikePhotoRecord,
    file: File?,
    onExport: () -> Unit
) {
    val bmp = rememberDecodedFileBitmap(file, maxEdgePx = 320)
    Column(
        modifier = Modifier
            .width(136.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = photo.kind.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(SidewallTheme.palette.mediaBackdrop)
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(photo.kind.displayName, style = MaterialTheme.typography.labelSmall)
        TextButton(
            onClick = onExport,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
            modifier = Modifier.semantics {
                contentDescription = "Export EXIF-free ${photo.kind.displayName} sample"
            }
        ) {
            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text("Export", style = MaterialTheme.typography.labelSmall)
        }
    }
}
