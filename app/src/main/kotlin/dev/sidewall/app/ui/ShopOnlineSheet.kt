package dev.sidewall.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.sidewall.app.BuildConfig
import dev.sidewall.core.MechanicCardModel
import dev.sidewall.core.ShopDestination
import dev.sidewall.core.ShopPartType
import dev.sidewall.core.ShoppingLinkBuilder
import java.util.Locale

/**
 * Clean, regional bottom sheet letting riders search for either an **Inner Tube**
 * or a **Replacement Tire** across trusted bike-part specialists, Google Shopping,
 * Amazon, or nearby local bike shops on Maps — 100% offline.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopOnlineSheet(
    card: MechanicCardModel,
    initialPartType: ShopPartType = ShopPartType.INNER_TUBE,
    countryCode: String = Locale.getDefault().country,
    onOpenUrl: ((String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        ShopOnlineSheetContent(
            card = card,
            initialPartType = initialPartType,
            countryCode = countryCode,
            onOpenUrl = onOpenUrl,
            onDismiss = onDismiss
        )
    }
}

@Composable
internal fun ShopOnlineSheetContent(
    card: MechanicCardModel,
    initialPartType: ShopPartType = ShopPartType.INNER_TUBE,
    countryCode: String = Locale.getDefault().country,
    onOpenUrl: ((String) -> Unit)? = null,
    onDismiss: () -> Unit = {}
) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    var partType by rememberSaveable { mutableStateOf(initialPartType) }
    var copied by remember(partType) { mutableStateOf(false) }

    val queries = remember(card) { ShoppingLinkBuilder.buildQueries(card) }
    val activeQuery = queries.primaryQuery(partType)
    val destinations = remember(card, partType, countryCode) {
        ShoppingLinkBuilder.buildDestinations(
            card = card,
            partType = partType,
            countryCode = countryCode,
            customStoreName = BuildConfig.SHOPPING_STORE_NAME,
            customUrlTemplate = BuildConfig.SHOPPING_URL_TEMPLATE,
            customIsAffiliate = BuildConfig.SHOPPING_IS_AFFILIATE
        )
    }
    val cardBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Shop Online",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        // Part type toggle: Inner Tube vs Replacement Tire
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ShopPartType.entries.forEach { option ->
                FilterChip(
                    selected = partType == option,
                    onClick = { partType = option },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    label = {
                        Text(
                            text = option.displayName,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Copyable search query preview
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (copied) "COPIED" else "SEARCH QUERY",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (copied) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = activeQuery,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(activeQuery))
                        copied = true
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy search query",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (partType == ShopPartType.TIRE) {
            val tireTip = card.maxFrameClearanceMm?.let { gap ->
                val fenderNote = if (card.hasFendersOrRack) " (with fenders/rack)" else ""
                "Your measured gap: $gap mm$fenderNote — check rim, frame & fender room before going wider."
            } ?: "Going wider? Check frame, fork & fender clearance for this wheel size first."
            Text(
                text = tireTip,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Regional curated store rows
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            destinations.forEach { dest ->
                ShopDestinationRow(
                    destination = dest,
                    border = cardBorder,
                    onClick = {
                        onDismiss()
                        if (onOpenUrl != null) {
                            onOpenUrl(dest.url)
                        } else {
                            runCatching { uriHandler.openUri(dest.url) }
                        }
                    }
                )
            }
        }

        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun ShopDestinationRow(
    destination: ShopDestination,
    border: BorderStroke,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = border,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = destination.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = destination.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = if (destination.isLocalMap) Icons.Rounded.LocationOn else Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = "Open ${destination.name}",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
