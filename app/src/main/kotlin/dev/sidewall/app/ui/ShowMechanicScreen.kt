package dev.sidewall.app.ui

import android.graphics.Bitmap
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
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import dev.sidewall.core.MechanicCardModel
import dev.sidewall.core.ShoppingLinkBuilder
import dev.sidewall.core.WarningSeverity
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
    onBack: () -> Unit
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Show Mechanic") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // High-contrast shop-counter hero card — clearly badged TIRE or WHEEL RIM
            val isRimOnly = !card.widthConfirmed && card.primaryHeadline.contains("×", ignoreCase = true)
            val heroBg = if (card.widthConfirmed) Color(0xFFFAFDF5) else Color(0xFFFFF6E5)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = heroBg,
                contentColor = Color(0xFF111418),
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
                            color = if (card.widthConfirmed) Color(0xFF1B5E20) else Color(0xFFB45309)
                        ) {
                            Text(
                                text = if (card.widthConfirmed) "CONFIRMED" else "CHECK WIDTH",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = card.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFF3E4B24),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = card.primaryHeadline,
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF111418)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = card.secondaryLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color(0xFF2B323A)
                    )
                    card.pressureLabel?.let { pressure ->
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = Color(0x22000000))
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Pressure: $pressure",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF2B323A)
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
                colors = CardDefaults.cardColors(containerColor = PartKind.INNER_TUBE.cardTint),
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
                            fontWeight = FontWeight.Bold,
                            color = PartKind.INNER_TUBE.contentColor
                        )
                    }
                    if (card.tubeBoxLabels.isNotEmpty()) {
                        card.tubeBoxLabels.forEach { label ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // WHEEL RIM & replacement tire guidance card
            Card(
                colors = CardDefaults.cardColors(containerColor = PartKind.WHEEL_RIM.cardTint),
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
                        color = PartKind.WHEEL_RIM.contentColor
                    )
                }
            }

            copiedMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
            }

            // Offline-safe shopping spec copy + browser search buttons
            Button(
                onClick = {
                    clipboard.setText(AnnotatedString(card.shoppingSearchQuery))
                    copiedMessage = "Copied shopping search: ${card.shoppingSearchQuery}"
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Copy Shopping Spec")
            }

            OutlinedButton(
                onClick = { runCatching { uriHandler.openUri(shoppingLink.url) } },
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
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Copy Full Checklist")
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    zoomedPhotoIndex?.let { index ->
        val zoomedItem = photos.getOrNull(index)
        val label = zoomedItem?.label.orEmpty()
        val bmp = zoomedItem?.bitmap ?: rememberDecodedFileBitmap(zoomedItem?.file, maxEdgePx = 2048)
        Dialog(
            onDismissRequest = { zoomedPhotoIndex = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Enlarged $label photo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable { zoomedPhotoIndex = null }
                    )
                }
                FilledTonalIconButton(
                    onClick = { zoomedPhotoIndex = null },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = Color(0xCC181A1F),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .displayCutoutPadding()
                        .padding(16.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close enlarged photo")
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
