package dev.sidewall.app.ui

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.sidewall.app.BuildConfig
import dev.sidewall.core.BikeProfile
import dev.sidewall.core.MechanicCardModel
import dev.sidewall.core.ShoppingLinkBuilder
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
    savedBike: BikeProfile? = null,
    savedWheel: WheelSpecRecord? = null,
    onRenameBike: ((String) -> Unit)? = null,
    onRenameWheel: ((String) -> Unit)? = null,
    onDeleteWheel: (() -> Unit)? = null,
    onDeleteBike: (() -> Unit)? = null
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
    var showRenameBikeDialog by rememberSaveable { mutableStateOf(false) }
    var showRenameWheelDialog by rememberSaveable { mutableStateOf(false) }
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
                    IconButton(onClick = onGoHome) {
                        Icon(androidx.compose.material.icons.Icons.Rounded.Home, contentDescription = "Home")
                    }
                    TextButton(
                        onClick = onOpenHelp,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                    ) {
                        Text("Help")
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
                                if (onRenameWheel != null) {
                                    DropdownMenuItem(
                                        text = { Text("Label wheelset") },
                                        onClick = {
                                            menuExpanded = false
                                            showRenameWheelDialog = true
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
            // High-contrast shop-counter hero card — clearly badged TIRE or WHEEL RIM
            val isRimOnly = !card.widthConfirmed && card.primaryHeadline.contains("×", ignoreCase = true)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = cardBorder,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PartBadge(kind = if (isRimOnly) PartKind.WHEEL_RIM else PartKind.TIRE)
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (card.widthConfirmed) palette.confirmedBg else palette.cautionBg
                        ) {
                            Text(
                                text = if (card.widthConfirmed) "CONFIRMED" else "CHECK WIDTH",
                                color = if (card.widthConfirmed) palette.confirmedInk else palette.cautionInk,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = card.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = card.primaryHeadline,
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = card.secondaryLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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

            // Attached tire / rim / valve / tube-box photos decoded asynchronously off the Main thread
            if (photos.isNotEmpty()) {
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

            // INNER TUBE card: box labels + valve together
            Card(
                colors = CardDefaults.cardColors(containerColor = PartKind.INNER_TUBE.cardContainerColor()),
                border = cardBorder,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PartBadge(kind = PartKind.INNER_TUBE)
                        Text(
                            text = "Valve: ${card.valveLabel}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (card.tubeBoxLabels.isNotEmpty()) {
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

            // WHEEL RIM & replacement tire guidance card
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
                    PartBadge(kind = PartKind.WHEEL_RIM, text = "RIM & REPLACEMENT TIRE")
                    Text(
                        text = card.replacementTireGuidance,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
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

            // Offline-safe shopping spec copy (single brand-color CTA) + calm neutral secondary actions
            Button(
                onClick = {
                    clipboard.setText(AnnotatedString(card.shoppingSearchQuery))
                    copiedMessage = "Copied: ${card.shoppingSearchQuery}"
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Copy Size")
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

            Text(
                text = if (shoppingLink.isAffiliate) {
                    "Affiliate link — helps support Sidewall at no extra cost to you. Opens in your browser."
                } else {
                    "Opens in your browser when online. Sidewall itself stays 100% offline."
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedButton(
                onClick = {
                    clipboard.setText(AnnotatedString(card.shopChecklistLines.joinToString("\n")))
                    copiedMessage = "Copied full mechanic checklist to clipboard"
                },
                colors = neutralOutlined,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Copy Full Checklist")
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
                    singleLine = true,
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
                    label = { Text("Label (leave blank for default)") },
                    placeholder = { Text("e.g. Gravel wheelset, Winter tires") },
                    singleLine = true,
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
                .background(Color.Black.copy(alpha = 0.92f))
                .clickable(onClick = onDismiss)
        ) {
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Enlarged $label photo (tap anywhere to close)",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 72.dp, horizontal = 12.dp)
                )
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
            if (label.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xCC181A1F),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 28.dp)
                ) {
                    Text(
                        text = "$label · Tap anywhere to close",
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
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
