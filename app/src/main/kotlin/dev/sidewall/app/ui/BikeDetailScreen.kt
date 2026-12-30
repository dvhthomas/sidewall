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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.sidewall.core.BikePhotoKind
import dev.sidewall.core.BikePhotoRecord
import dev.sidewall.core.BikeProfile
import dev.sidewall.core.ClearanceUnit
import dev.sidewall.core.RescanComparison
import dev.sidewall.core.RescanComparisonBuilder
import dev.sidewall.core.TireClearanceCalculator
import dev.sidewall.core.ValveType
import dev.sidewall.core.WheelSpecRecord
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BikeDetailScreen(
    bike: BikeProfile,
    photoFiles: Map<String, File>,
    statusToast: String?,
    onBack: () -> Unit,
    onOpenHelp: () -> Unit = {},
    onRenameBike: (String) -> Unit,
    onDeleteBike: () -> Unit,
    onShowMechanic: (WheelSpecRecord) -> Unit,
    onAddPhoto: (BikePhotoKind) -> Unit,
    onExportSample: (BikePhotoRecord) -> Unit,
    onUpdateFrameClearance: (Int?) -> Unit = {},
    onUpdateWheelValve: (WheelSpecRecord, ValveType) -> Unit = { _, _ -> },
    onSnapValvePhoto: (() -> Unit)? = null,
    onScanTire: () -> Unit = {},
    onShareWheel: ((WheelSpecRecord) -> Unit)? = null,
    onRescanPhoto: ((BikePhotoRecord) -> Unit)? = null,
    rescanningPhotoId: String? = null,
    rescanComparison: RescanComparison? = null,
    onSelectRescanTargetWheel: (String) -> Unit = {},
    onConfirmRescanUpdate: () -> Unit = {},
    onDismissRescanComparison: () -> Unit = {}
) {
    var showRenameDialog by rememberSaveable(bike.id) { mutableStateOf(false) }
    var showDeleteDialog by rememberSaveable(bike.id) { mutableStateOf(false) }
    var showPhotoKindDialog by rememberSaveable(bike.id) { mutableStateOf(false) }
    var showClearanceDialog by rememberSaveable(bike.id) { mutableStateOf(false) }
    var valvePickerWheelKey by rememberSaveable(bike.id) { mutableStateOf<String?>(null) }
    var zoomedPhotoIndex by rememberSaveable(bike.id) { mutableStateOf<Int?>(null) }

    val cardBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    val neutralOutlined = ButtonDefaults.outlinedButtonColors(
        contentColor = MaterialTheme.colorScheme.onSurface
    )

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = bike.name,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to My Bikes")
                    }
                },
                actions = {
                    HomePillButton(
                        onClick = onBack,
                        modifier = Modifier.padding(end = 2.dp)
                    )
                    IconButton(onClick = onOpenHelp) {
                        Icon(
                            Icons.AutoMirrored.Rounded.HelpOutline,
                            contentDescription = "Help"
                        )
                    }
                    IconButton(onClick = { showRenameDialog = true }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Rename ${bike.name}")
                    }
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete ${bike.name}")
                    }
                }
            )
        }
    ) { padding ->
        val wheelsetsAndClearance: @Composable () -> Unit = {
            // Saved wheelsets / tire sets
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = cardBorder,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Wheelsets & Tires",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (bike.wheels.isEmpty()) {
                        Text(
                            text = "No wheelsets saved on this bike yet. Scan a tire and tap \"Save to Bike\" to add one.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = onScanTire,
                            colors = neutralOutlined,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Scan Tire")
                        }
                    } else {
                        for (wheel in bike.wheels) {
                            val wheelKey = wheel.id.ifBlank { "${wheel.position.name}_${wheel.sourceMarking}" }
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
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (onShareWheel != null) {
                                        IconButton(
                                            onClick = { onShareWheel(wheel) }
                                        ) {
                                            Icon(
                                                Icons.Rounded.Share,
                                                contentDescription = "Share ${wheel.displayHeading} shop card",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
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
                                    val isUnknownValve = wheel.valveType == ValveType.UNKNOWN
                                    val friendlyValve = if (isUnknownValve) {
                                        "Set valve"
                                    } else {
                                        wheel.valveType.displayName.substringBefore(" (")
                                    }
                                    Surface(
                                        onClick = { valvePickerWheelKey = wheelKey },
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (isUnknownValve) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            PartKind.INNER_TUBE.badgeContainerColor()
                                        },
                                        border = if (isUnknownValve) {
                                            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                                        } else {
                                            null
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = friendlyValve,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isUnknownValve) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    PartKind.INNER_TUBE.badgeContentColor()
                                                }
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = if (isUnknownValve) "Set valve type" else "Change valve type",
                                                tint = if (isUnknownValve) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    PartKind.INNER_TUBE.badgeContentColor()
                                                },
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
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
                    }
                }
            }

            // Optional Frame & Fork Clearance measurement (caps rim-fit replacement tire widths)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = cardBorder,
                modifier = Modifier.fillMaxWidth()
            ) {
                val clearance = TireClearanceCalculator.evaluate(bike.maxFrameClearanceMm)
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Frame & Fork Clearance",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { showClearanceDialog = true },
                            colors = neutralOutlined
                        ) {
                            Text(if (clearance != null) "Edit" else "Add")
                        }
                    }
                    if (clearance != null) {
                        Text(
                            text = "${clearance.measuredGapMm} mm narrowest gap",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Max tire width: ~${clearance.maxDryTireWidthMm} mm (dry road/path) or ~${clearance.maxMudTireWidthMm} mm (gravel/mud).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "Optional: measure the narrowest gap between your fork blades or rear stays with a ruler so replacement tire recommendations stay within what fits your frame.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        val savedPhotosCard: @Composable () -> Unit = {
            // Saved original photos (stored locally for mechanics)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = cardBorder,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Saved Photos (${bike.photos.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (bike.photos.isEmpty()) {
                        Text(
                            text = "Keep original tire, rim, or valve photos right here on your phone so a mechanic can inspect them.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            itemsIndexed(bike.photos, key = { _, photo -> photo.id }) { idx, photo ->
                                val file = photoFiles[photo.id]
                                val bmp = rememberDecodedFileBitmap(file, maxEdgePx = 320)
                                Column(
                                    modifier = Modifier
                                        .width(140.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable { zoomedPhotoIndex = idx }
                                        .padding(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = "${photo.kind.displayName} (tap to zoom)",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(92.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(SidewallTheme.palette.mediaBackdrop)
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(photo.kind.displayName, style = MaterialTheme.typography.labelSmall)
                                    val rescanCallback = onRescanPhoto
                                    val canRescan = rescanCallback != null &&
                                        (photo.kind == BikePhotoKind.SIDEWALL || photo.kind == BikePhotoKind.RIM)
                                    if (canRescan) {
                                        val isThisRescanning = rescanningPhotoId == photo.id
                                        TextButton(
                                            enabled = rescanningPhotoId == null,
                                            onClick = { rescanCallback(photo) },
                                            modifier = Modifier.semantics {
                                                contentDescription = "Re-scan ${photo.kind.displayName} photo with active AI model"
                                            }
                                        ) {
                                            if (isThisRescanning) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(14.dp),
                                                    strokeWidth = 2.dp
                                                )
                                            } else {
                                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                                            }
                                            Spacer(Modifier.width(4.dp))
                                            Text("Re-scan", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    TextButton(
                                        onClick = { onExportSample(photo) },
                                        colors = ButtonDefaults.textButtonColors(
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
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
                        }
                    }

                    // Single deliberate Material You primary CTA on Bike Detail
                    Button(
                        onClick = { showPhotoKindDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Add Photo")
                    }
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            val useTwoPane = maxWidth >= 700.dp
            ResponsiveContentBox(
                maxWidth = if (useTwoPane) 960.dp else 680.dp,
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (statusToast != null) {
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

                    if (useTwoPane) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1.1f),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                wheelsetsAndClearance()
                            }
                            Column(
                                modifier = Modifier.weight(0.9f),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                savedPhotosCard()
                            }
                        }
                    } else {
                        wheelsetsAndClearance()
                        savedPhotosCard()
                    }

                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }

    if (showRenameDialog) {
        var draft by rememberSaveable(bike.id, bike.name) { mutableStateOf(bike.name) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename Bike") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text("Bike name", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = draft.isNotBlank(),
                    onClick = {
                        onRenameBike(draft.trim())
                        showRenameDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Cancel") }
            }
        )
    }

    rescanComparison?.takeIf { it.bikeId == bike.id }?.let { comp ->
        AlertDialog(
            onDismissRequest = onDismissRescanComparison,
            title = { Text("Re-scan Result (${comp.engineLabel})") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (bike.wheels.size > 1) {
                        Text("Compare against wheelset:", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            bike.wheels.forEach { wheel ->
                                val key = RescanComparisonBuilder.wheelKey(wheel)
                                FilterChip(
                                    selected = comp.targetWheelId == key,
                                    onClick = { onSelectRescanTargetWheel(key) },
                                    label = { Text(wheel.displayHeading) }
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "CURRENT SAVED",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = comp.currentHeadline,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = comp.currentDetails,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val positiveScan = comp.hasNewMatch && !comp.isLikelyDowngrade
                    val newScanBg = if (positiveScan) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    }
                    val newScanInk = if (positiveScan) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onErrorContainer
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = newScanBg,
                        contentColor = newScanInk,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "NEW SCAN (${comp.engineLabel.uppercase()})",
                                style = MaterialTheme.typography.labelSmall,
                                color = newScanInk
                            )
                            Text(
                                text = comp.newHeadline,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = newScanInk
                            )
                            Text(
                                text = comp.newDetails,
                                style = MaterialTheme.typography.bodySmall,
                                color = newScanInk
                            )
                        }
                    }

                    if (comp.isLikelyDowngrade) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "This scan has less confirmed detail than your saved record. Consider keeping your existing record.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    } else if (!comp.hasChanges && comp.hasNewMatch) {
                        Text(
                            text = "Matches your saved record — no changes needed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = comp.hasNewMatch && comp.proposedWheel != null,
                    onClick = onConfirmRescanUpdate
                ) {
                    Text(if (comp.targetWheelId == null) "Add to Bike" else "Update Record")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissRescanComparison) {
                    Text("Keep Existing")
                }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete ${bike.name}?") },
            text = {
                Text("This removes ${bike.name} and its ${bike.photos.size} saved photo(s) from this phone. This cannot be undone.")
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    onClick = {
                        showDeleteDialog = false
                        onDeleteBike()
                    }
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showPhotoKindDialog) {
        AlertDialog(
            onDismissRequest = { showPhotoKindDialog = false },
            title = { Text("Attach Photo to ${bike.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pick a photo from your gallery for:", style = MaterialTheme.typography.bodyMedium)
                    BikePhotoKind.entries.forEach { kind ->
                        OutlinedButton(
                            onClick = {
                                showPhotoKindDialog = false
                                onAddPhoto(kind)
                            },
                            colors = neutralOutlined,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(kind.displayName)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPhotoKindDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showClearanceDialog) {
        var selectedUnit by rememberSaveable(bike.id) { mutableStateOf(ClearanceUnit.MM) }
        var draft by rememberSaveable(bike.id, bike.maxFrameClearanceMm) {
            mutableStateOf(bike.maxFrameClearanceMm?.toString().orEmpty())
        }
        val parsedMm = TireClearanceCalculator.parseGapToMm(draft, selectedUnit)
        val previewClearance = TireClearanceCalculator.evaluate(parsedMm)
        val isValid = previewClearance != null
        AlertDialog(
            onDismissRequest = { showClearanceDialog = false },
            title = { Text("Frame & Fork Clearance") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Measure the narrowest inside opening in the rear frame (near the seat tube) and the front fork, then enter the smaller measurement.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = selectedUnit == ClearanceUnit.MM,
                            onClick = {
                                if (selectedUnit != ClearanceUnit.MM) {
                                    selectedUnit = ClearanceUnit.MM
                                    draft = parsedMm?.toString().orEmpty()
                                }
                            },
                            label = { Text("Millimeters (mm)") }
                        )
                        FilterChip(
                            selected = selectedUnit == ClearanceUnit.INCHES,
                            onClick = {
                                if (selectedUnit != ClearanceUnit.INCHES) {
                                    selectedUnit = ClearanceUnit.INCHES
                                    draft = ""
                                }
                            },
                            label = { Text("Inches (in)") }
                        )
                    }
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { next ->
                            val maxLen = if (selectedUnit == ClearanceUnit.MM) 5 else 10
                            val allowed = if (selectedUnit == ClearanceUnit.MM) {
                                next.all { it.isDigit() || it == '.' }
                            } else {
                                next.all { it.isDigit() || it == '.' || it == '/' || it == ' ' || it == '-' || it == '"' }
                            }
                            if (next.length <= maxLen && allowed) {
                                draft = next
                            }
                        },
                        label = {
                            Text(
                                if (selectedUnit == ClearanceUnit.MM) "Narrowest gap (mm)" else "Narrowest gap (in)"
                            )
                        },
                        placeholder = {
                            Text(
                                if (selectedUnit == ClearanceUnit.MM) "e.g. 46" else "e.g. 1.75 or 1 3/4"
                            )
                        },
                        supportingText = {
                            if (previewClearance != null) {
                                val prefix = if (selectedUnit == ClearanceUnit.INCHES) {
                                    "≈ ${previewClearance.measuredGapMm} mm → "
                                } else {
                                    ""
                                }
                                Text("${prefix}up to ~${previewClearance.maxDryTireWidthMm} mm (dry) or ~${previewClearance.maxMudTireWidthMm} mm (mud)")
                            } else {
                                Text(
                                    if (selectedUnit == ClearanceUnit.MM) {
                                        "Valid range: ${TireClearanceCalculator.MIN_VALID_GAP_MM}–${TireClearanceCalculator.MAX_VALID_GAP_MM} mm"
                                    } else {
                                        "Enter decimals (1.75) or fractions (1 3/4). Valid: 0.8–5.5 in"
                                    }
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (selectedUnit == ClearanceUnit.MM) KeyboardType.Decimal else KeyboardType.Text
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = isValid,
                    onClick = {
                        onUpdateFrameClearance(parsedMm)
                        showClearanceDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (bike.maxFrameClearanceMm != null) {
                        TextButton(
                            onClick = {
                                onUpdateFrameClearance(null)
                                showClearanceDialog = false
                            }
                        ) { Text("Clear") }
                    }
                    TextButton(onClick = { showClearanceDialog = false }) { Text("Cancel") }
                }
            }
        )
    }

    valvePickerWheelKey?.let { wheelKey ->
        val targetWheel = bike.wheels.firstOrNull { w ->
            val key = w.id.ifBlank { "${w.position.name}_${w.sourceMarking}" }
            key == wheelKey || w.id == wheelKey
        }
        if (targetWheel != null) {
            ValvePickerSheet(
                selectedValve = targetWheel.valveType,
                onSelectValve = { picked -> onUpdateWheelValve(targetWheel, picked) },
                onSnapValvePhoto = onSnapValvePhoto,
                onPickValvePhoto = { onAddPhoto(BikePhotoKind.VALVE) },
                onDismiss = { valvePickerWheelKey = null }
            )
        } else {
            valvePickerWheelKey = null
        }
    }

    zoomedPhotoIndex?.let { index ->
        val photo = bike.photos.getOrNull(index)
        val file = photo?.let { photoFiles[it.id] }
        ZoomablePhotoDialog(
            label = photo?.kind?.displayName.orEmpty(),
            bitmap = null,
            file = file,
            onDismiss = { zoomedPhotoIndex = null }
        )
    }
}
