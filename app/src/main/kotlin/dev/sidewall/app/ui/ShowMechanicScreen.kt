package dev.sidewall.app.ui

import android.graphics.Bitmap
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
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
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.ui.semantics.semantics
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.sidewall.app.BuildConfig
import dev.sidewall.core.BikeProfile
import dev.sidewall.core.MeasurementSystem
import dev.sidewall.core.PhotoZoomState
import dev.sidewall.core.PhotoZoomTransform
import dev.sidewall.core.MechanicCardModel
import dev.sidewall.core.ShoppingLinkBuilder
import dev.sidewall.core.TireClearanceCalculator
import dev.sidewall.core.ValveType
import dev.sidewall.core.WarningSeverity
import dev.sidewall.core.WheelSpecRecord
import java.io.File

data class MechanicPhotoItem(
    val label: String,
    val bitmap: Bitmap? = null,
    val file: File? = null
)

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
    onRenameBike: ((String) -> Unit)? = null,
    onRenameWheel: ((String) -> Unit)? = null,
    onUpdateValve: ((ValveType) -> Unit)? = null,
    onSnapValvePhoto: (() -> Unit)? = null,
    onPickValvePhoto: (() -> Unit)? = null,
    onUpdateTireWidth: ((Int) -> Unit)? = null,
    onUpdateWheelRim: ((innerRimWidthMm: Int?, rimDepthMm: Int?) -> Unit)? = null,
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
    val uriHandler = LocalUriHandler.current
    val shoppingLink = remember(card.shoppingSearchQuery) {
        ShoppingLinkBuilder.build(
            query = card.shoppingSearchQuery,
            storeName = BuildConfig.SHOPPING_STORE_NAME,
            urlTemplate = BuildConfig.SHOPPING_URL_TEMPLATE,
            isAffiliate = BuildConfig.SHOPPING_IS_AFFILIATE
        )
    }
    var copiedMessage by remember { mutableStateOf<String?>(null) }
    var zoomedPhotoIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }
    var showValvePicker by rememberSaveable { mutableStateOf(false) }
    var showRimDepthGuide by rememberSaveable { mutableStateOf(false) }
    var showConfirmWidthDialog by rememberSaveable { mutableStateOf(false) }
    var showRimDialog by rememberSaveable { mutableStateOf(false) }
    var showClearanceDialog by rememberSaveable { mutableStateOf(false) }
    var showRenameBikeDialog by rememberSaveable { mutableStateOf(false) }
    var showRenameWheelDialog by rememberSaveable { mutableStateOf(false) }
    var showMoveWheelDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteWheelDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteBikeDialog by rememberSaveable { mutableStateOf(false) }

    val palette = SidewallTheme.palette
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
                title = { Text("Show Mechanic") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    HomePillButton(
                        onClick = onGoHome,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                    IconButton(onClick = onOpenHelp) {
                        Icon(
                            Icons.AutoMirrored.Rounded.HelpOutline,
                            contentDescription = "Help"
                        )
                    }
                    if (savedBike != null && savedWheel != null) {
                        Box {
                            IconButton(onClick = { menuExpanded = true }) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "Manage saved bike")
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false }
                            ) {
                                if (onUpdateValve != null) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                if (card.valveType == ValveType.UNKNOWN) "Set valve type" else "Change valve type"
                                            )
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            showValvePicker = true
                                        }
                                    )
                                }
                                if (!card.widthConfirmed && onUpdateTireWidth != null) {
                                    DropdownMenuItem(
                                        text = { Text("Confirm tire width") },
                                        onClick = {
                                            menuExpanded = false
                                            showConfirmWidthDialog = true
                                        }
                                    )
                                }
                                if (onUpdateFrameClearance != null) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                if (savedBike.maxFrameClearanceMm == null) "Add frame clearance" else "Edit frame clearance"
                                            )
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            showClearanceDialog = true
                                        }
                                    )
                                }
                                if (onRenameWheel != null) {
                                    DropdownMenuItem(
                                        text = { Text("Label wheelset") },
                                        onClick = {
                                            menuExpanded = false
                                            showRenameWheelDialog = true
                                        }
                                    )
                                }
                                if (onMoveWheelToBike != null && otherBikes.isNotEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("Move to another bike") },
                                        onClick = {
                                            menuExpanded = false
                                            showMoveWheelDialog = true
                                        }
                                    )
                                }
                                if (onRenameBike != null) {
                                    DropdownMenuItem(
                                        text = { Text("Rename bike") },
                                        onClick = {
                                            menuExpanded = false
                                            showRenameBikeDialog = true
                                        }
                                    )
                                }
                                if (onDeleteWheel != null) {
                                    DropdownMenuItem(
                                        text = { Text("Remove this wheelset") },
                                        onClick = {
                                            menuExpanded = false
                                            showDeleteWheelDialog = true
                                        }
                                    )
                                }
                                if (onDeleteBike != null) {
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

            // Compact, high-contrast verified TIRE (or WHEEL RIM) data card
            val isRimOnly = card.isRimOnly
            val canConfirmWidth = !card.widthConfirmed && (onUpdateTireWidth != null || onFixSize != null)
            val primaryPhoto = photos.firstOrNull()
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = cardBorder,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PartBadge(kind = if (isRimOnly) PartKind.WHEEL_RIM else PartKind.TIRE)
                        if (canConfirmWidth) {
                            Surface(
                                onClick = {
                                    if (onUpdateTireWidth != null) {
                                        showConfirmWidthDialog = true
                                    } else {
                                        onFixSize?.invoke()
                                    }
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = palette.cautionBg
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "CHECK WIDTH · Set",
                                        color = palette.cautionInk,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Set tire width",
                                        tint = palette.cautionInk,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        } else {
                            val badgeLabel = when {
                                card.widthConfirmed && primaryPhoto != null -> "VERIFIED FROM PHOTO"
                                card.widthConfirmed -> "CONFIRMED"
                                else -> "CHECK WIDTH"
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (card.widthConfirmed) palette.confirmedBg else palette.cautionBg
                            ) {
                                Text(
                                    text = badgeLabel,
                                    color = if (card.widthConfirmed) palette.confirmedInk else palette.cautionInk,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = card.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = card.primaryHeadline,
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = card.secondaryLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (primaryPhoto != null) {
                            val thumbBmp = primaryPhoto.bitmap ?: rememberDecodedFileBitmap(primaryPhoto.file, maxEdgePx = 240)
                            Surface(
                                onClick = { zoomedPhotoIndex = 0 },
                                shape = RoundedCornerShape(12.dp),
                                color = palette.mediaBackdrop,
                                border = cardBorder,
                                modifier = Modifier.size(72.dp)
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
                                            text = if (photos.size > 1) "${photos.size}" else "Zoom",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    card.pressureLabel?.let { pressure ->
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Pressure: $pressure",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Warnings appear IMMEDIATELY below the hero card so traps & unconfirmed widths are never missed
            for (warning in card.warnings) {
                val isCaution = warning.severity == WarningSeverity.CAUTION
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isCaution) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        }
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp)) {
                        Icon(
                            if (isCaution) Icons.Rounded.Warning else Icons.Rounded.Info,
                            contentDescription = null,
                            tint = if (isCaution) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            }
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(warning.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(2.dp))
                            Text(warning.detail, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            // INNER TUBE BUYING CARD — front and center right under the verified tire
            val guide = card.tubeBuyingGuide
            Card(
                colors = CardDefaults.cardColors(containerColor = PartKind.INNER_TUBE.cardContainerColor()),
                border = cardBorder,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CardAccentRibbon(color = palette.brand)
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            PartBadge(kind = PartKind.INNER_TUBE, text = "INNER TUBE TO BUY")
                            Text(
                                text = if (isRimOnly) "Possible tubes for this rim" else "Compatible tubes for this tire",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (onUpdateValve != null && card.valveType != ValveType.UNKNOWN) {
                            Surface(
                                onClick = { showValvePicker = true },
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = card.valveLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Change valve type",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        } else if (onUpdateValve == null) {
                            Text(
                                text = "Valve: ${card.valveLabel}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (onUpdateValve != null && card.valveType == ValveType.UNKNOWN) {
                        Surface(
                            onClick = { showValvePicker = true },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Valve: ${card.valveLabel}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Tap to pick Presta or Schrader",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Pick valve type",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (guide != null) {
                        // Crisp "Ask for / Search for" bike-shop ticket box
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            border = cardBorder,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                SubtleWheelWatermark(
                                    tint = palette.brand.copy(alpha = 0.09f),
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                )
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                Text(
                                    text = "ASK FOR OR SEARCH ONLINE",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = guide.askForLine,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = guide.valveStemGuidance,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (card.valveType == ValveType.PRESTA) {
                                    Row(
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                if (onOpenValveStemHelp != null) {
                                                    onOpenValveStemHelp()
                                                } else {
                                                    showRimDepthGuide = true
                                                }
                                            }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "Which stem length do I need? (See pictures)",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        }
                                    }
                                }
                            }
                        }

                        // Ranked compatible box sizes
                        if (guide.options.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                guide.options.forEach { option ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = if (option.isBestFit) {
                                                palette.confirmedInk
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = option.primaryBoxLabel,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = if (option.isBestFit) {
                                                        palette.confirmedBg
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceVariant
                                                    }
                                                ) {
                                                    Text(
                                                        text = option.fitBadge,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (option.isBestFit) {
                                                            palette.confirmedInk
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        },
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            val aliasText = if (option.alternateBoxLabels.isNotEmpty()) {
                                                " · also ${option.alternateBoxLabels.joinToString(", ")}"
                                            } else {
                                                ""
                                            }
                                            Text(
                                                text = "ETRTO ${option.etrtoRange}$aliasText",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = option.fitReason,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Universal "Any box covering ..." rule + common shop codes
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = guide.anyBoxRule,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (guide.commonCodes.isNotEmpty()) {
                                Text(
                                    text = "Common codes: ${guide.commonCodes.joinToString(" · ")}",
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
                    } else if (card.tubeBoxLabels.isNotEmpty()) {
                        card.tubeBoxLabels.forEach { label ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = PartKind.INNER_TUBE.badgeContentColor(),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // WHEEL RIM card — empty until the rider actually scans or enters rim measurements
            val rimSummary = card.rimSummary
            if (savedBike != null || rimSummary != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = PartKind.WHEEL_RIM.cardContainerColor()),
                    border = cardBorder,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PartBadge(kind = PartKind.WHEEL_RIM, text = "WHEEL RIM")
                            if (savedBike != null && savedWheel != null && onUpdateWheelRim != null) {
                                TextButton(
                                    onClick = { showRimDialog = true },
                                    colors = ButtonDefaults.textButtonColors(
                                        contentColor = MaterialTheme.colorScheme.primary
                                    )
                                ) {
                                    Text(
                                        text = if (rimSummary == null) "Add rim" else "Edit rim",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        if (rimSummary != null) {
                            Text(
                                text = rimSummary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        } else {
                            Text(
                                text = "Not recorded yet — add rim inner width (e.g. 19 mm) or rim height if you want compatible tire widths or exact Presta stem length.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // FRAME CLEARANCE card — constant for the bike, empty until measured
            val frameClearanceSummary = card.frameClearanceSummary
            if (savedBike != null || frameClearanceSummary != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = cardBorder,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.frameBadgeBg,
                                contentColor = palette.frameBadgeInk
                            ) {
                                Text(
                                    text = "FRAME CLEARANCE",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            if (savedBike != null && onUpdateFrameClearance != null) {
                                TextButton(
                                    onClick = { showClearanceDialog = true },
                                    colors = ButtonDefaults.textButtonColors(
                                        contentColor = MaterialTheme.colorScheme.primary
                                    )
                                ) {
                                    Text(
                                        text = if (savedBike.maxFrameClearanceMm == null) "Add clearance" else "Edit clearance",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        if (frameClearanceSummary != null) {
                            Text(
                                text = frameClearanceSummary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        } else {
                            Text(
                                text = "Not measured yet — add your narrowest fork or rear-frame gap to know the widest tire this bike can fit.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (onOpenClearanceHelp != null && frameClearanceSummary == null) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onOpenClearanceHelp)
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Where to measure clearance (See pictures)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Additional attached photos (shown below when there are multiple photos; single photo is inline on Tire card)
            if (photos.size > 1) {
                Text(
                    text = "Photos (Tap to zoom)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(photos, key = { index, item -> "${index}_${item.label}" }) { index, item ->
                        MechanicPhotoTile(
                            item = item,
                            onZoom = { zoomedPhotoIndex = index }
                        )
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

            // Primary CTA: Share Shop Card (PNG + copyable details) + secondary Copy & Search Online
            if (onShareCard != null) {
                Button(
                    onClick = onShareCard,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Share Shop Card")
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
                        Text("Copy Text")
                    }
                    OutlinedButton(
                        onClick = { runCatching { uriHandler.openUri(shoppingLink.url) } },
                        colors = neutralOutlined,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(shoppingLink.buttonLabel)
                    }
                }
            } else {
                Button(
                    onClick = {
                        clipboard.setText(AnnotatedString(card.shopChecklistLines.joinToString("\n")))
                        copiedMessage = "Copied shop details to clipboard"
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Copy for Shop")
                }

                OutlinedButton(
                    onClick = { runCatching { uriHandler.openUri(shoppingLink.url) } },
                    colors = neutralOutlined,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(shoppingLink.buttonLabel)
                }
            }

            if (shoppingLink.isAffiliate) {
                Text(
                    text = "Search Online uses an affiliate link.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(24.dp))
        }
        }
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
            title = { Text("Label Wheelset or Tire Set") },
            text = {
                OutlinedTextField(
                    value = draftLabel,
                    onValueChange = { draftLabel = it },
                    label = { Text("Wheelset label", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    placeholder = { Text("e.g. Gravel wheels", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    supportingText = { Text("Leave blank for default. e.g. Winter tires, Commuter set") },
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
            text = { Text("Removes this wheelset entry from ${savedBike.name}.") },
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
            text = {
                Text("This removes ${savedBike.name} and its ${savedBike.photos.size} saved photo(s) from this phone. This cannot be undone.")
            },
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

    if (showValvePicker && onUpdateValve != null) {
        ValvePickerSheet(
            selectedValve = card.valveType,
            onSelectValve = { picked -> onUpdateValve(picked) },
            onSnapValvePhoto = onSnapValvePhoto,
            onPickValvePhoto = onPickValvePhoto,
            onDismiss = { showValvePicker = false }
        )
    }

    if (showRimDepthGuide) {
        RimDepthGuideSheet(onDismiss = { showRimDepthGuide = false })
    }

    if (showConfirmWidthDialog && savedWheel != null && onUpdateTireWidth != null) {
        var draftWidth by rememberSaveable(savedWheel.id, savedWheel.etrtoWidthMm) {
            mutableStateOf(savedWheel.etrtoWidthMm?.toString().orEmpty())
        }
        val parsed = draftWidth.trim().toIntOrNull()
        val isValid = parsed != null && parsed in 18..150
        AlertDialog(
            onDismissRequest = { showConfirmWidthDialog = false },
            title = { Text("Confirm Tire Width") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enter the tire width in millimeters (e.g. the first number in 37-${savedWheel.bsdMm}).",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = draftWidth,
                        onValueChange = { next ->
                            if (next.length <= 3 && next.all { it.isDigit() }) {
                                draftWidth = next
                            }
                        },
                        label = { Text("Tire width (mm)") },
                        placeholder = { Text("e.g. 37") },
                        supportingText = { Text("Valid range: 18–150 mm") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = isValid,
                    onClick = {
                        onUpdateTireWidth(parsed!!)
                        showConfirmWidthDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmWidthDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showClearanceDialog && savedBike != null && onUpdateFrameClearance != null) {
        var draft by rememberSaveable(savedBike.id, savedBike.maxFrameClearanceMm) {
            mutableStateOf(savedBike.maxFrameClearanceMm?.toString().orEmpty())
        }
        val parsed = draft.trim().toIntOrNull()
        val isValid = parsed != null && parsed in TireClearanceCalculator.MIN_VALID_GAP_MM..TireClearanceCalculator.MAX_VALID_GAP_MM
        AlertDialog(
            onDismissRequest = { showClearanceDialog = false },
            title = { Text("Frame & Fork Clearance") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Measure the narrowest opening between your fork blades, chainstays, or brake calipers in millimeters.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { next ->
                            if (next.length <= 3 && next.all { it.isDigit() }) {
                                draft = next
                            }
                        },
                        label = { Text("Narrowest gap (mm)") },
                        placeholder = { Text("e.g. 46") },
                        supportingText = {
                            Text("Valid range: ${TireClearanceCalculator.MIN_VALID_GAP_MM}–${TireClearanceCalculator.MAX_VALID_GAP_MM} mm")
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = isValid,
                    onClick = {
                        onUpdateFrameClearance(parsed)
                        showClearanceDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (savedBike.maxFrameClearanceMm != null) {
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

    if (showRimDialog && savedWheel != null && onUpdateWheelRim != null) {
        var innerDraft by rememberSaveable(savedWheel.id, savedWheel.innerRimWidthMm) {
            mutableStateOf(savedWheel.innerRimWidthMm?.toString().orEmpty())
        }
        var depthDraft by rememberSaveable(savedWheel.id, savedWheel.rimDepthMm) {
            mutableStateOf(savedWheel.rimDepthMm?.toString().orEmpty())
        }
        val parsedInner = innerDraft.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
        val parsedDepth = depthDraft.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
        val innerValid = innerDraft.isBlank() || (parsedInner != null && parsedInner in 8..100)
        val depthValid = depthDraft.isBlank() || (parsedDepth != null && parsedDepth in 10..120)
        val canSave = innerValid && depthValid

        AlertDialog(
            onDismissRequest = { showRimDialog = false },
            title = { Text(if (savedWheel.hasRimDetails) "Edit wheel rim" else "Add wheel rim") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Both fields are optional. Leave either blank if you haven't measured it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = innerDraft,
                        onValueChange = { innerDraft = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text("Inside rim width (mm)") },
                        placeholder = { Text("e.g. 19 (from 622×19)") },
                        singleLine = true,
                        isError = !innerValid,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (onOpenRimWidthHelp != null) {
                        Text(
                            text = "How to find inside rim width ›",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    showRimDialog = false
                                    onOpenRimWidthHelp()
                                }
                                .padding(vertical = 2.dp)
                        )
                    }
                    OutlinedTextField(
                        value = depthDraft,
                        onValueChange = { depthDraft = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text("Rim height / depth (mm)") },
                        placeholder = { Text("e.g. 22 standard · 45–60 tall") },
                        singleLine = true,
                        isError = !depthValid,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (parsedDepth != null && parsedDepth in 10..120) {
                        Text(
                            text = "Presta stem: ${dev.sidewall.core.TubeBuyingGuideBuilder.recommendedPrestaStemLabel(parsedDepth)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (onOpenValveStemHelp != null) {
                        Text(
                            text = "How to measure rim height (See pictures) ›",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    showRimDialog = false
                                    onOpenValveStemHelp()
                                }
                                .padding(vertical = 2.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = canSave,
                    onClick = {
                        onUpdateWheelRim(parsedInner, parsedDepth)
                        showRimDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (savedWheel.hasRimDetails) {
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
                .width(170.dp)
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
                    .height(120.dp)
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
