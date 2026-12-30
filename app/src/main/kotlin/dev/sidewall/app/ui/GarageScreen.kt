package dev.sidewall.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.sidewall.core.BikePhotoKind
import dev.sidewall.core.BikePhotoRecord
import dev.sidewall.core.BikeProfile
import dev.sidewall.core.ValveType
import dev.sidewall.core.WheelSpecRecord
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GarageScreen(
    bikes: List<BikeProfile>,
    photoFiles: Map<String, File>,
    statusToast: String?,
    onBack: () -> Unit,
    onOpenBike: (BikeProfile) -> Unit = {},
    onOpenHelp: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onShowMechanic: (BikeProfile, WheelSpecRecord) -> Unit,
    onAddPhotoToBike: (BikeProfile, BikePhotoKind) -> Unit,
    onExportSample: (BikeProfile, BikePhotoRecord) -> Unit,
    onRenameBike: (BikeProfile, String) -> Unit = { _, _ -> },
    onDeleteBike: (BikeProfile) -> Unit = {},
    onRenameWheel: (BikeProfile, String, String) -> Unit = { _, _, _ -> },
    onDeleteWheel: (BikeProfile, String) -> Unit = { _, _ -> },
    onUpdateWheelValve: (BikeProfile, WheelSpecRecord, ValveType) -> Unit = { _, _, _ -> }
) {
    var valvePickerBikeId by rememberSaveable { mutableStateOf<String?>(null) }
    var valvePickerWheelKey by rememberSaveable { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = { Text("My Bikes (${bikes.size})", fontWeight = FontWeight.Bold) },
                actions = {
                    TextButton(
                        onClick = onOpenHelp,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                    ) {
                        Text("Help")
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                    }
                }
            )
        },
        floatingActionButton = {
            if (bikes.isNotEmpty()) {
                // Single deliberate Material You primary action on Home, thumb-reachable at bottom-right
                ExtendedFloatingActionButton(
                    onClick = onBack,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    icon = { Icon(Icons.Rounded.CameraAlt, contentDescription = null) },
                    text = { Text("Scan Tire") }
                )
            }
        }
    ) { padding ->
        if (bikes.isEmpty()) {
            ResponsiveContentBox(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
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
                        text = "Scan a tire or rim to save your bike's sizes.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(20.dp))
                    Button(onClick = onBack) {
                        Text("Scan a Tire Now")
                    }
                }
            }
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                val useTwoColumns = maxWidth >= 600.dp
                if (useTwoColumns) {
                    ResponsiveContentBox(maxWidth = 960.dp, modifier = Modifier.fillMaxSize()) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (statusToast != null) {
                                item(span = { GridItemSpan(2) }) {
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
                            gridItems(bikes, key = { it.id }) { bike ->
                                BikeProfileCard(
                                    bike = bike,
                                    photoFiles = photoFiles,
                                    onOpenBike = { onOpenBike(bike) },
                                    onShowMechanic = { wheel -> onShowMechanic(bike, wheel) },
                                    onEditWheelValve = { wheel ->
                                        valvePickerBikeId = bike.id
                                        valvePickerWheelKey = wheel.id.ifBlank { "${wheel.position.name}_${wheel.sourceMarking}" }
                                    },
                                    onExportSample = { photo -> onExportSample(bike, photo) }
                                )
                            }
                            item(span = { GridItemSpan(2) }) { Spacer(Modifier.height(88.dp)) }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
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
                                onOpenBike = { onOpenBike(bike) },
                                onShowMechanic = { wheel -> onShowMechanic(bike, wheel) },
                                onEditWheelValve = { wheel ->
                                    valvePickerBikeId = bike.id
                                    valvePickerWheelKey = wheel.id.ifBlank { "${wheel.position.name}_${wheel.sourceMarking}" }
                                },
                                onExportSample = { photo -> onExportSample(bike, photo) }
                            )
                        }
                        item { Spacer(Modifier.height(88.dp)) }
                    }
                }
            }
        }
    }

    val targetBikeForValve = valvePickerBikeId?.let { id -> bikes.firstOrNull { it.id == id } }
    val targetWheelForValve = targetBikeForValve?.wheels?.firstOrNull { w ->
        val key = w.id.ifBlank { "${w.position.name}_${w.sourceMarking}" }
        key == valvePickerWheelKey || w.id == valvePickerWheelKey
    }
    if (targetBikeForValve != null && targetWheelForValve != null) {
        ValvePickerSheet(
            selectedValve = targetWheelForValve.valveType,
            onSelectValve = { picked -> onUpdateWheelValve(targetBikeForValve, targetWheelForValve, picked) },
            onPickValvePhoto = { onAddPhotoToBike(targetBikeForValve, BikePhotoKind.VALVE) },
            onDismiss = {
                valvePickerBikeId = null
                valvePickerWheelKey = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BikeProfileCard(
    bike: BikeProfile,
    photoFiles: Map<String, File>,
    onOpenBike: () -> Unit,
    onShowMechanic: (WheelSpecRecord) -> Unit,
    onEditWheelValve: (WheelSpecRecord) -> Unit,
    onExportSample: (BikePhotoRecord) -> Unit
) {
    Card(
        onClick = onOpenBike,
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
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Open ${bike.name} details",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Clean, tappable wheel/tire rows — tap bike header for bike details/rename, or wheelset for Shop Card
            for (wheel in bike.wheels) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { onShowMechanic(wheel) }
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
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Open ${wheel.displayHeading} shop card",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        wheel.etrtoCode?.let { code ->
                            PartBadge(kind = PartKind.TIRE, text = "Tire $code")
                        }
                        if (wheel.valveType == ValveType.UNKNOWN) {
                            Surface(
                                onClick = { onEditWheelValve(wheel) },
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Set valve",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Set valve type",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        } else {
                            val friendlyValve = wheel.valveType.displayName.substringBefore(" (")
                            PartBadge(
                                kind = PartKind.INNER_TUBE,
                                text = friendlyValve
                            )
                        }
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
