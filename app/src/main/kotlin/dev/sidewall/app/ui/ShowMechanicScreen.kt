package dev.sidewall.app.ui

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.sidewall.core.BikeProfile
import dev.sidewall.core.GarageStateEngine
import dev.sidewall.core.MeasurementSystem
import dev.sidewall.core.MechanicCardModel
import dev.sidewall.core.PhotoZoomState
import dev.sidewall.core.PhotoZoomTransform
import dev.sidewall.core.SidewallParser
import dev.sidewall.core.TireClearanceCalculator
import dev.sidewall.core.TubeBuyingGuideBuilder
import dev.sidewall.core.ValveType
import dev.sidewall.core.WarningSeverity
import dev.sidewall.core.WheelSpecRecord
import java.io.File

data class MechanicPhotoItem(
    val label: String,
    val bitmap: Bitmap? = null,
    val file: File? = null
)

/**
 * Unified, calm, low-text screen ordered consistently:
 * **Bike → Wheelset → Tire → Inner Tube**
 *
 * Works identically for a quick 1-photo scan (with 1-tap Save to My Bikes) and for
 * saved multi-bike / multi-wheelset setups (with a wheelset switcher and expandos).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShowMechanicScreen(
    card: MechanicCardModel,
    photos: List<MechanicPhotoItem>,
    onBack: () -> Unit,
    onGoHome: () -> Unit = onBack,
    onOpenHelp: () -> Unit = {},
    onOpenValveStemHelp: (() -> Unit)? = null,
    onOpenRimWidthHelp: (() -> Unit)? = null,
    onOpenClearanceHelp: (() -> Unit)? = null,
    savedBike: BikeProfile? = null,
    savedWheel: WheelSpecRecord? = null,
    onSelectWheel: ((WheelSpecRecord) -> Unit)? = null,
    onSaveUnsavedToBike: (() -> Unit)? = null,
    onScanAnotherWheel: (() -> Unit)? = null,
    onRenameBike: ((String) -> Unit)? = null,
    onRenameWheel: ((String) -> Unit)? = null,
    onUpdateValve: ((ValveType) -> Unit)? = null,
    onUpdateValveAndStem: ((ValveType, Int?, Int?) -> Unit)? = null,
    onSnapValvePhoto: (() -> Unit)? = null,
    onPickValvePhoto: (() -> Unit)? = null,
    hasCapableVlm: Boolean = false,
    isClassifyingValve: Boolean = false,
    valveAiHint: String? = null,
    onUpdateTireWidth: ((Int) -> Unit)? = null,
    onUpdateTireSize: ((String) -> Unit)? = null,
    onUpdateWheelRim: ((innerRimWidthMm: Int?, rimDepthMm: Int?) -> Unit)? = null,
    onScanRimPhoto: (() -> Unit)? = null,
    onAddRimPhoto: (() -> Unit)? = null,
    onUpdateWheelClearance: ((Int?, Boolean) -> Unit)? = null,
    onUpdateFrameClearance: ((Int?) -> Unit)? = null,
    onFixSize: (() -> Unit)? = null,
    onDeleteWheel: (() -> Unit)? = null,
    onDeleteBike: (() -> Unit)? = null,
    otherBikes: List<BikeProfile> = emptyList(),
    onMoveWheelToBike: ((targetBikeId: String, movePhotos: Boolean) -> Unit)? = null,
    statusToast: String? = null,
    onSelectMeasurementSystem: ((MeasurementSystem) -> Unit)? = null,
    onShareCard: (() -> Unit)? = null
) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    var copiedMessage by remember { mutableStateOf<String?>(null) }
    var zoomedPhotoIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }
    var showValvePicker by rememberSaveable { mutableStateOf(false) }
    var showShopSheet by rememberSaveable { mutableStateOf(false) }
    var showSizeExplainer by rememberSaveable { mutableStateOf(false) }
    var showEditTireDialog by rememberSaveable { mutableStateOf(false) }
    var showRimDialog by rememberSaveable { mutableStateOf(false) }
    var showClearanceDialog by rememberSaveable { mutableStateOf(false) }
    var showRenameBikeDialog by rememberSaveable { mutableStateOf(false) }
    var showRenameWheelDialog by rememberSaveable { mutableStateOf(false) }
    var showMoveWheelDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteWheelDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteBikeDialog by rememberSaveable { mutableStateOf(false) }

    // Collapsible expandos — start collapsed so screen stays calm and uncluttered
    var expandMoreTubes by rememberSaveable { mutableStateOf(false) }
    var expandPhotos by rememberSaveable { mutableStateOf(false) }

    val palette = SidewallTheme.palette
    val cardBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    val neutralOutlined = ButtonDefaults.outlinedButtonColors(
        contentColor = MaterialTheme.colorScheme.onSurface
    )

    val topTitle = savedBike?.name ?: "Your Setup"
    val canEditValve = onUpdateValveAndStem != null || onUpdateValve != null
    val canEditTire = onUpdateTireSize != null || onUpdateTireWidth != null || onFixSize != null
    val primaryPhoto = photos.firstOrNull()
    val sizeCodeForExplainer = savedWheel?.etrtoCode
        ?: card.secondaryLabel.split('·', '•').firstOrNull()?.trim()?.takeIf { it.contains('-') }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = topTitle,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (onShareCard != null) {
                        IconButton(onClick = onShareCard) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share shop card")
                        }
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "More options")
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            if (onScanAnotherWheel != null) {
                                DropdownMenuItem(
                                    text = { Text("Scan another tire") },
                                    onClick = {
                                        menuExpanded = false
                                        onScanAnotherWheel()
                                    }
                                )
                            }
                            if (onRenameWheel != null && savedWheel != null) {
                                DropdownMenuItem(
                                    text = { Text("Label wheelset") },
                                    onClick = {
                                        menuExpanded = false
                                        showRenameWheelDialog = true
                                    }
                                )
                            }
                            if (onMoveWheelToBike != null && savedWheel != null && otherBikes.isNotEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("Move wheelset to another bike") },
                                    onClick = {
                                        menuExpanded = false
                                        showMoveWheelDialog = true
                                    }
                                )
                            }
                            if (onRenameBike != null && savedBike != null) {
                                DropdownMenuItem(
                                    text = { Text("Rename bike") },
                                    onClick = {
                                        menuExpanded = false
                                        showRenameBikeDialog = true
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Sizing guide") },
                                onClick = {
                                    menuExpanded = false
                                    onOpenHelp()
                                }
                            )
                            if (onDeleteWheel != null && savedWheel != null) {
                                DropdownMenuItem(
                                    text = { Text("Remove this wheelset") },
                                    onClick = {
                                        menuExpanded = false
                                        showDeleteWheelDialog = true
                                    }
                                )
                            }
                            if (onDeleteBike != null && savedBike != null) {
                                DropdownMenuItem(
                                    text = { Text("Delete bike", color = MaterialTheme.colorScheme.error) },
                                    onClick = {
                                        menuExpanded = false
                                        showDeleteBikeDialog = true
                                    }
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { padding ->
        ResponsiveContentBox(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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

                // ── 1. BIKE ───────────────────────────────────────────────────────────
                if (savedBike != null) {
                    // Multi-wheelset selector (shown only when a bike has 2+ wheelsets)
                    if (savedBike.wheels.size > 1 && onSelectWheel != null) {
                        val activeKey = savedWheel?.let { GarageStateEngine.wheelKey(it) }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(savedBike.wheels, key = { GarageStateEngine.wheelKey(it) }) { wheel ->
                                val isSelected = GarageStateEngine.wheelKey(wheel) == activeKey
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onSelectWheel(wheel) },
                                    colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    label = { Text(wheel.label.trim().ifBlank { wheel.position.displayName }) }
                                )
                            }
                        }
                    }
                } else if (onSaveUnsavedToBike != null) {
                    // Quick 1-photo scan: subtle 1-line save bar
                    Surface(
                        onClick = onSaveUnsavedToBike,
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BookmarkAdd,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Save to My Bikes",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // ── 2. WHEELSET (Valve + Stem + Rim) ──────────────────────────────────
                val valveSummary = when {
                    card.valveType == ValveType.UNKNOWN -> "Not set · tap to pick"
                    card.valveType == ValveType.PRESTA -> {
                        val stemLabel = TubeBuyingGuideBuilder.recommendedPrestaStemLabel(
                            card.rimDepthMm,
                            card.preferredStemLengthMm
                        )
                        "Presta · $stemLabel"
                    }
                    else -> card.valveType.displayName.substringBefore(" (")
                }

                val hasMeasuredRim = card.innerRimWidthMm != null || card.rimDepthMm != null
                val inferredRim = card.inferredRimInfo
                val rimLine = if (hasMeasuredRim) {
                    buildList {
                        card.bsdMm?.let { add("$it mm diameter") }
                        card.innerRimWidthMm?.let { add("$it mm inside width") }
                        card.rimDepthMm?.let { add("$it mm rim height") }
                    }.joinToString(" · ")
                } else {
                    inferredRim?.summaryLine ?: "Not added"
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = cardBorder,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = savedWheel?.displayHeading?.let { "WHEELSET · ${it.uppercase()}" } ?: "WHEELSET",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))

                        // Valve & stem row — always tappable to edit BOTH valve type and stem length!
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = canEditValve) { showValvePicker = true }
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Valve & stem",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = valveSummary,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (card.valveType == ValveType.UNKNOWN) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                            if (canEditValve) {
                                Text(
                                    text = if (card.valveType == ValveType.UNKNOWN) "Pick" else "Edit",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )

                        // Rim row — shows measured rim info, or known diameter inferred from tire + nudge
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = onUpdateWheelRim != null) { showRimDialog = true }
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Rim",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = rimLine,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (!hasMeasuredRim && inferredRim != null) {
                                    Text(
                                        text = inferredRim.addDetailsSuggestion,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            if (onUpdateWheelRim != null) {
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (!hasMeasuredRim) "Add" else "Edit",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        val canEditClearance = onUpdateWheelClearance != null || onUpdateFrameClearance != null
                        if (canEditClearance || card.maxFrameClearanceMm != null) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 8.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            val clearanceLine = card.maxFrameClearanceMm?.let { gap ->
                                val eval = TireClearanceCalculator.evaluate(gap, card.hasFendersOrRack)
                                val fenderTag = if (card.hasFendersOrRack) " · fenders/rack" else ""
                                if (eval != null) {
                                    "$gap mm gap$fenderTag · max ~${eval.maxDryTireWidthMm} mm"
                                } else {
                                    "$gap mm gap$fenderTag"
                                }
                            } ?: "Not measured"

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = canEditClearance) { showClearanceDialog = true }
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Frame clearance (this wheel size)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = clearanceLine,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (canEditClearance) {
                                    Text(
                                        text = if (card.maxFrameClearanceMm == null) "Add" else "Edit",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                // ── 3. TIRE ───────────────────────────────────────────────────────────
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = cardBorder,
                    modifier = Modifier.fillMaxWidth()
                ) {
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
                                text = if (card.isRimOnly) "TIRE · WIDTH NEEDED" else "TIRE",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (!card.widthConfirmed) palette.cautionInk else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (canEditTire) {
                                Text(
                                    text = if (!card.widthConfirmed) "Set width" else "Edit",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable {
                                            if (onUpdateTireSize != null || onUpdateTireWidth != null) {
                                                showEditTireDialog = true
                                            } else {
                                                onFixSize?.invoke()
                                            }
                                        }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = card.primaryHeadline,
                                    style = MaterialTheme.typography.headlineLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (sizeCodeForExplainer != null) {
                                    TappableSizeLabel(
                                        sizeCode = sizeCodeForExplainer,
                                        onExplainSize = { showSizeExplainer = true }
                                    )
                                } else if (card.secondaryLabel.isNotBlank()) {
                                    Text(
                                        text = card.secondaryLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                card.pressureLabel?.let { pressure ->
                                    Text(
                                        text = "Pressure: $pressure",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (primaryPhoto != null) {
                                val thumbBmp = primaryPhoto.bitmap ?: rememberDecodedFileBitmap(primaryPhoto.file, maxEdgePx = 240)
                                Surface(
                                    onClick = { zoomedPhotoIndex = 0 },
                                    shape = RoundedCornerShape(12.dp),
                                    color = palette.mediaBackdrop,
                                    border = cardBorder,
                                    modifier = Modifier.size(68.dp)
                                ) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        if (thumbBmp != null) {
                                            Image(
                                                bitmap = thumbBmp.asImageBitmap(),
                                                contentDescription = "${primaryPhoto.label} photo — tap to zoom",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(topStart = 8.dp),
                                            color = Color.Black.copy(alpha = 0.65f),
                                            modifier = Modifier.align(Alignment.BottomEnd)
                                        ) {
                                            Text(
                                                text = "Zoom",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Compact warnings inline when present
                        for (warning in card.warnings) {
                            val isCaution = warning.severity == WarningSeverity.CAUTION
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isCaution) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        if (isCaution) Icons.Rounded.Warning else Icons.Rounded.Info,
                                        contentDescription = null,
                                        tint = if (isCaution) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "${warning.title}: ${warning.detail}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isCaution) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }
                }

                // ── 4. INNER TUBE (Crisp Buying Answer + Expandos) ────────────────────
                val guide = card.tubeBuyingGuide
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "INNER TUBE TO BUY",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.tubeBadgeInk
                        )

                        if (guide != null) {
                            Text(
                                text = guide.askForLine,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            val bestOption = guide.options.firstOrNull()
                            if (bestOption != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = palette.confirmedInk,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${bestOption.fitBadge}: ${bestOption.primaryBoxLabel}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            // Expando for all secondary details (alternate sizes, box rule, brand codes)
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            ExpandableDetailsToggle(
                                label = "More tube options & shop codes",
                                expanded = expandMoreTubes,
                                onToggle = { expandMoreTubes = !expandMoreTubes }
                            )
                            AnimatedVisibility(visible = expandMoreTubes) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    guide.options.forEach { option ->
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "${option.primaryBoxLabel} · ${option.fitBadge}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Size ${option.etrtoRange} · ${option.fitReason}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(
                                        text = guide.anyBoxRule,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (guide.commonCodes.isNotEmpty()) {
                                        Text(
                                            text = "Shop codes: ${guide.commonCodes.joinToString(" · ")}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    guide.buyingCaution?.let { caution ->
                                        Text(
                                            text = caution,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.cautionInk
                                        )
                                    }
                                }
                            }
                        } else if (card.tubeBoxLabels.isNotEmpty()) {
                            card.tubeBoxLabels.forEach { label ->
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Collapsible Photos expando when multiple photos are attached
                if (photos.size > 1) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = cardBorder,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            ExpandableDetailsToggle(
                                label = "Saved photos (${photos.size})",
                                expanded = expandPhotos,
                                onToggle = { expandPhotos = !expandPhotos }
                            )
                            AnimatedVisibility(visible = expandPhotos) {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(bottom = 8.dp)
                                ) {
                                    itemsIndexed(photos, key = { index, item -> "${index}_${item.label}" }) { index, item ->
                                        MechanicPhotoTile(
                                            item = item,
                                            onZoom = { zoomedPhotoIndex = index }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                copiedMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }

                // Primary CTA + Copy & Search Online
                if (onShareCard != null) {
                    Button(
                        onClick = onShareCard,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Share Shop Card")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(card.shopChecklistLines.joinToString("\n")))
                            copiedMessage = "Copied shop details to clipboard"
                        },
                        colors = neutralOutlined,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy")
                    }
                    OutlinedButton(
                        onClick = { showShopSheet = true },
                        colors = neutralOutlined,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Shop Online")
                    }
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }

    // ── Dialogs & Sheets ──────────────────────────────────────────────────────────

    if (showShopSheet) {
        ShopOnlineSheet(
            card = card,
            onDismiss = { showShopSheet = false }
        )
    }

    if (showSizeExplainer) {
        SizeExplainerSheet(
            exampleCode = sizeCodeForExplainer,
            onOpenFullGuide = onOpenHelp,
            onDismiss = { showSizeExplainer = false }
        )
    }

    if (showValvePicker && canEditValve) {
        ValvePickerSheet(
            selectedValve = card.valveType,
            selectedRimDepthMm = card.rimDepthMm,
            selectedStemLengthMm = card.preferredStemLengthMm,
            hasCapableVlm = hasCapableVlm,
            isClassifyingValve = isClassifyingValve,
            valveAiHint = valveAiHint,
            onSelectValve = { picked -> onUpdateValve?.invoke(picked) },
            onSaveValveAndStem = { valve, depthMm, stemMm ->
                if (onUpdateValveAndStem != null) {
                    onUpdateValveAndStem(valve, depthMm, stemMm)
                } else {
                    onUpdateValve?.invoke(valve)
                }
            },
            onSnapValvePhoto = onSnapValvePhoto,
            onPickValvePhoto = onPickValvePhoto,
            onDismiss = { showValvePicker = false }
        )
    }

    if (showEditTireDialog && (onUpdateTireSize != null || onUpdateTireWidth != null)) {
        val defaultText = savedWheel?.etrtoCode ?: savedWheel?.sourceMarking ?: card.primaryHeadline
        var draft by rememberSaveable(defaultText) { mutableStateOf(defaultText) }
        val parsedAnalysis = remember(draft) { SidewallParser.analyze(draft) }
        val parsedWidthOnly = draft.trim().toIntOrNull()?.takeIf { it in 18..150 }
        val canSave = parsedAnalysis.hasTireSize || (parsedWidthOnly != null && onUpdateTireWidth != null)
        AlertDialog(
            onDismissRequest = { showEditTireDialog = false },
            title = { Text("Edit Tire Size") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Type the size on your tire (e.g. 37-622 or 700x35C) or just the width in mm.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        label = { Text("Tire size", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        placeholder = { Text("e.g. 37-622 or 700x35C", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = canSave,
                    onClick = {
                        when {
                            parsedAnalysis.hasTireSize && onUpdateTireSize != null -> onUpdateTireSize(draft.trim())
                            parsedWidthOnly != null && onUpdateTireWidth != null -> onUpdateTireWidth(parsedWidthOnly)
                            parsedAnalysis.primaryTire != null && onUpdateTireWidth != null -> onUpdateTireWidth(parsedAnalysis.primaryTire!!.widthMm)
                        }
                        showEditTireDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditTireDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showRimDialog && onUpdateWheelRim != null) {
        var innerDraft by rememberSaveable(card.innerRimWidthMm) {
            mutableStateOf(card.innerRimWidthMm?.toString().orEmpty())
        }
        var depthDraft by rememberSaveable(card.rimDepthMm) {
            mutableStateOf(card.rimDepthMm?.toString().orEmpty())
        }
        val parsedInner = innerDraft.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
        val parsedDepth = depthDraft.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
        val innerValid = innerDraft.isBlank() || (parsedInner != null && parsedInner in 8..100)
        val depthValid = depthDraft.isBlank() || (parsedDepth != null && parsedDepth in 10..120)

        AlertDialog(
            onDismissRequest = { showRimDialog = false },
            title = { Text("Wheel Rim Details") },
            text = {
                WheelRimDetailsDialogContent(
                    inferredRimInfo = card.inferredRimInfo,
                    innerDraft = innerDraft,
                    depthDraft = depthDraft,
                    innerValid = innerValid,
                    depthValid = depthValid,
                    parsedDepth = parsedDepth,
                    onInnerDraftChange = { innerDraft = it },
                    onDepthDraftChange = { depthDraft = it },
                    onScanRimPhoto = onScanRimPhoto?.let { cb ->
                        {
                            showRimDialog = false
                            cb()
                        }
                    },
                    onAddRimPhoto = onAddRimPhoto?.let { cb ->
                        {
                            showRimDialog = false
                            cb()
                        }
                    }
                )
            },
            confirmButton = {
                Button(
                    enabled = innerValid && depthValid,
                    onClick = {
                        onUpdateWheelRim(parsedInner, parsedDepth)
                        showRimDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (card.innerRimWidthMm != null || card.rimDepthMm != null) {
                        TextButton(
                            onClick = {
                                onUpdateWheelRim(null, null)
                                showRimDialog = false
                            }
                        ) { Text("Clear") }
                    }
                    TextButton(onClick = { showRimDialog = false }) { Text("Cancel") }
                }
            }
        )
    }

    if (showClearanceDialog && (onUpdateWheelClearance != null || onUpdateFrameClearance != null)) {
        val initialGap = card.maxFrameClearanceMm
        val initialFenders = card.hasFendersOrRack
        var draft by rememberSaveable(savedWheel?.id, initialGap) {
            mutableStateOf(initialGap?.toString().orEmpty())
        }
        var hasFenders by rememberSaveable(savedWheel?.id, initialFenders) {
            mutableStateOf(initialFenders)
        }
        val parsed = draft.trim().toIntOrNull()
        val isValid = parsed != null && parsed in TireClearanceCalculator.MIN_VALID_GAP_MM..TireClearanceCalculator.MAX_VALID_GAP_MM
        val previewEval = TireClearanceCalculator.evaluate(parsed, hasFenders)
        AlertDialog(
            onDismissRequest = { showClearanceDialog = false },
            title = { Text("Frame Clearance") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Measure the narrowest inside gap where this wheel size sits (frame, fork, and inside fenders or rack stays if installed).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { next ->
                            if (next.length <= 3 && next.all { it.isDigit() }) draft = next
                        },
                        label = { Text("Narrowest gap (mm)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        placeholder = { Text("e.g. 64", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        supportingText = previewEval?.let { eval ->
                            {
                                Text("Up to ~${eval.maxDryTireWidthMm} mm (dry) · ~${eval.maxMudTireWidthMm} mm (mud)")
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FilterChip(
                        selected = hasFenders,
                        onClick = { hasFenders = !hasFenders },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        label = { Text("Fenders or rack installed") }
                    )
                    if (onOpenClearanceHelp != null) {
                        Text(
                            text = "Where to measure (See pictures) ›",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    showClearanceDialog = false
                                    onOpenClearanceHelp()
                                }
                                .padding(vertical = 2.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = isValid,
                    onClick = {
                        if (onUpdateWheelClearance != null) {
                            onUpdateWheelClearance(parsed, hasFenders)
                        } else {
                            onUpdateFrameClearance?.invoke(parsed)
                        }
                        showClearanceDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (initialGap != null) {
                        TextButton(
                            onClick = {
                                if (onUpdateWheelClearance != null) {
                                    onUpdateWheelClearance(null, false)
                                } else {
                                    onUpdateFrameClearance?.invoke(null)
                                }
                                showClearanceDialog = false
                            }
                        ) { Text("Clear") }
                    }
                    TextButton(onClick = { showClearanceDialog = false }) { Text("Cancel") }
                }
            }
        )
    }

    if (showRenameBikeDialog && savedBike != null && onRenameBike != null) {
        var draft by rememberSaveable(savedBike.id) { mutableStateOf(savedBike.name) }
        AlertDialog(
            onDismissRequest = { showRenameBikeDialog = false },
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
                        showRenameBikeDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameBikeDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showRenameWheelDialog && savedWheel != null && onRenameWheel != null) {
        var draftLabel by rememberSaveable(savedWheel.id, savedWheel.label) { mutableStateOf(savedWheel.label) }
        AlertDialog(
            onDismissRequest = { showRenameWheelDialog = false },
            title = { Text("Label Wheelset") },
            text = {
                OutlinedTextField(
                    value = draftLabel,
                    onValueChange = { draftLabel = it },
                    label = { Text("Wheelset label", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    placeholder = { Text("e.g. Gravel wheels", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameWheel(draftLabel.trim())
                        showRenameWheelDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameWheelDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteWheelDialog && savedBike != null && savedWheel != null && onDeleteWheel != null) {
        AlertDialog(
            onDismissRequest = { showDeleteWheelDialog = false },
            title = { Text("Remove ${savedWheel.displayHeading}?") },
            text = { Text("Removes this wheelset from ${savedBike.name}.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    onClick = {
                        showDeleteWheelDialog = false
                        onDeleteWheel()
                    }
                ) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteWheelDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteBikeDialog && savedBike != null && onDeleteBike != null) {
        AlertDialog(
            onDismissRequest = { showDeleteBikeDialog = false },
            title = { Text("Delete ${savedBike.name}?") },
            text = { Text("Removes ${savedBike.name} and its saved photos from this phone.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    onClick = {
                        showDeleteBikeDialog = false
                        onDeleteBike()
                    }
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteBikeDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showMoveWheelDialog && savedBike != null && savedWheel != null && onMoveWheelToBike != null && otherBikes.isNotEmpty()) {
        MoveWheelToBikeDialog(
            sourceBike = savedBike,
            wheel = savedWheel,
            otherBikes = otherBikes,
            onConfirm = { targetBikeId, movePhotos ->
                showMoveWheelDialog = false
                onMoveWheelToBike(targetBikeId, movePhotos)
            },
            onDismiss = { showMoveWheelDialog = false }
        )
    }

    zoomedPhotoIndex?.let { index ->
        val zoomedItem = photos.getOrNull(index)
        ZoomablePhotoDialog(
            label = zoomedItem?.label.orEmpty(),
            bitmap = zoomedItem?.bitmap,
            file = zoomedItem?.file,
            onDismiss = { zoomedPhotoIndex = null }
        )
    }
}

@Composable
internal fun ZoomablePhotoDialog(
    label: String,
    bitmap: Bitmap?,
    file: File?,
    onDismiss: () -> Unit
) {
    val bmp = bitmap ?: rememberDecodedFileBitmap(file, maxEdgePx = 2048)
    var zoomState by remember(label, bitmap, file) { mutableStateOf(PhotoZoomState()) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
                    .onSizeChanged { viewportSize = it }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = { tapOffset ->
                                if (viewportSize.width > 0 && viewportSize.height > 0) {
                                    zoomState = PhotoZoomTransform.toggleDoubleTap(
                                        current = zoomState,
                                        tapX = tapOffset.x,
                                        tapY = tapOffset.y,
                                        viewportWidth = viewportSize.width.toFloat(),
                                        viewportHeight = viewportSize.height.toFloat()
                                    )
                                }
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        detectTransformGestures { centroid, pan, zoom, _ ->
                            if (viewportSize.width > 0 && viewportSize.height > 0) {
                                zoomState = PhotoZoomTransform.applyTransform(
                                    current = zoomState,
                                    zoomChange = zoom,
                                    panX = pan.x,
                                    panY = pan.y,
                                    centroidX = centroid.x,
                                    centroidY = centroid.y,
                                    viewportWidth = viewportSize.width.toFloat(),
                                    viewportHeight = viewportSize.height.toFloat()
                                )
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Enlarged $label photo — pinch or double-tap to zoom",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 72.dp, horizontal = 12.dp)
                            .graphicsLayer {
                                scaleX = zoomState.scale
                                scaleY = zoomState.scale
                                translationX = zoomState.offsetX
                                translationY = zoomState.offsetY
                            }
                    )
                }
            }
            Surface(
                onClick = onDismiss,
                shape = RoundedCornerShape(999.dp),
                color = Color(0xDD181A1F),
                contentColor = Color.White,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Close", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                }
            }
            val hintText = if (zoomState.isZoomed) {
                "${String.format(java.util.Locale.US, "%.1f", zoomState.scale)}× · Tap to reset"
            } else if (label.isNotBlank()) {
                "$label · Pinch or double-tap to zoom"
            } else {
                "Pinch or double-tap to zoom"
            }
            Surface(
                onClick = { if (zoomState.isZoomed) zoomState = PhotoZoomState() },
                enabled = zoomState.isZoomed,
                shape = RoundedCornerShape(999.dp),
                color = Color(0xCC181A1F),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = hintText,
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun MechanicPhotoTile(
    item: MechanicPhotoItem,
    onZoom: () -> Unit
) {
    val fileBitmap = rememberDecodedFileBitmap(item.file, maxEdgePx = 1024)
    val decoded = item.bitmap ?: fileBitmap
    if (decoded != null) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .width(156.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable { onZoom() }
                .padding(8.dp)
        ) {
            Image(
                bitmap = decoded.asImageBitmap(),
                contentDescription = "${item.label} — tap to enlarge",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(108.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = item.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
internal fun WheelRimDetailsDialogContent(
    inferredRimInfo: dev.sidewall.core.InferredRimInfo?,
    innerDraft: String,
    depthDraft: String,
    innerValid: Boolean,
    depthValid: Boolean,
    parsedDepth: Int?,
    onInnerDraftChange: (String) -> Unit,
    onDepthDraftChange: (String) -> Unit,
    onScanRimPhoto: (() -> Unit)? = null,
    onAddRimPhoto: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        inferredRimInfo?.let { info ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Known from tire: ${info.bsdMm} mm (${info.wheelClass})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = info.addDetailsSuggestion,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } ?: Text(
            text = "Optional — leave either field blank if you haven't checked it.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (onScanRimPhoto != null) {
            OutlinedButton(
                onClick = onScanRimPhoto,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Scan Rim Sticker")
            }
        }
        if (onAddRimPhoto != null) {
            OutlinedButton(
                onClick = onAddRimPhoto,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Rim Photo")
            }
        }
        OutlinedTextField(
            value = innerDraft,
            onValueChange = { onInnerDraftChange(it.filter { ch -> ch.isDigit() }.take(3)) },
            label = { Text("Inside rim width (mm)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            placeholder = { Text("e.g. 19", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            singleLine = true,
            isError = !innerValid,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = depthDraft,
            onValueChange = { onDepthDraftChange(it.filter { ch -> ch.isDigit() }.take(3)) },
            label = { Text("Rim height (mm)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            placeholder = { Text("e.g. 22 standard", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            singleLine = true,
            isError = !depthValid,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )
        if (parsedDepth != null && parsedDepth in 10..120) {
            Text(
                text = "Presta stem: ${TubeBuyingGuideBuilder.recommendedPrestaStemLabel(parsedDepth)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
