package dev.sidewall.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.sidewall.core.BeadSeatStandard
import dev.sidewall.core.BikePhotoKind
import dev.sidewall.core.BikePhotoRecord
import dev.sidewall.core.BikeProfile
import dev.sidewall.core.BikeSearchHit
import dev.sidewall.core.GarageSearchEngine
import dev.sidewall.core.GarageSearchResults
import dev.sidewall.core.SizingGuideTopic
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
    onOpenHelpTopic: (String) -> Unit = { onOpenHelp() },
    onOpenSettings: () -> Unit = {},
    onShowMechanic: (BikeProfile, WheelSpecRecord) -> Unit,
    onAddPhotoToBike: (BikeProfile, BikePhotoKind) -> Unit,
    onExportSample: (BikeProfile, BikePhotoRecord) -> Unit,
    onRenameBike: (BikeProfile, String) -> Unit = { _, _ -> },
    onDeleteBike: (BikeProfile) -> Unit = {},
    onRenameWheel: (BikeProfile, String, String) -> Unit = { _, _, _ -> },
    onDeleteWheel: (BikeProfile, String) -> Unit = { _, _ -> },
    onUpdateWheelValve: (BikeProfile, WheelSpecRecord, ValveType) -> Unit = { _, _, _ -> },
    onUpdateWheelValveAndStem: ((BikeProfile, WheelSpecRecord, ValveType, Int?, Int?) -> Unit)? = null,
    onLookupSize: ((String) -> Unit)? = null
) {
    var valvePickerBikeId by rememberSaveable { mutableStateOf<String?>(null) }
    var valvePickerWheelKey by rememberSaveable { mutableStateOf<String?>(null) }
    var isSearchOpen by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    BackHandler(enabled = isSearchOpen) {
        searchQuery = ""
        isSearchOpen = false
    }

    val searchResults = remember(searchQuery, bikes) {
        GarageSearchEngine.search(searchQuery, bikes)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = { Text("My Bikes (${bikes.size})", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(
                        onClick = {
                            if (isSearchOpen) {
                                searchQuery = ""
                                isSearchOpen = false
                            } else {
                                isSearchOpen = true
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (isSearchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = if (isSearchOpen) "Close search" else "Search all data"
                        )
                    }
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
            if (bikes.isNotEmpty() && !isSearchOpen) {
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (isSearchOpen) {
                ResponsiveContentBox(
                    maxWidth = 960.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = "Search bikes, sizes, valves…",
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }

            if (isSearchOpen && searchQuery.isNotBlank()) {
                GarageSearchResultsView(
                    results = searchResults,
                    onOpenBike = onOpenBike,
                    onShowMechanic = onShowMechanic,
                    onEditWheelValve = { bike, wheel ->
                        valvePickerBikeId = bike.id
                        valvePickerWheelKey = wheel.id.ifBlank { "${wheel.position.name}_${wheel.sourceMarking}" }
                    },
                    onOpenHelpTopic = onOpenHelpTopic,
                    onLookupSize = onLookupSize,
                    onClearSearch = { searchQuery = "" },
                    modifier = Modifier.weight(1f)
                )
            } else if (bikes.isEmpty()) {
                ResponsiveContentBox(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        WhimsicalCruiserIllustration()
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
                        .fillMaxWidth()
                        .weight(1f)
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
    }

    val targetBikeForValve = valvePickerBikeId?.let { id -> bikes.firstOrNull { it.id == id } }
    val targetWheelForValve = targetBikeForValve?.wheels?.firstOrNull { w ->
        val key = w.id.ifBlank { "${w.position.name}_${w.sourceMarking}" }
        key == valvePickerWheelKey || w.id == valvePickerWheelKey
    }
    if (targetBikeForValve != null && targetWheelForValve != null) {
        ValvePickerSheet(
            selectedValve = targetWheelForValve.valveType,
            selectedRimDepthMm = targetWheelForValve.rimDepthMm,
            selectedStemLengthMm = targetWheelForValve.preferredStemLengthMm,
            onSelectValve = { picked -> onUpdateWheelValve(targetBikeForValve, targetWheelForValve, picked) },
            onSaveValveAndStem = { valve, depthMm, stemMm ->
                if (onUpdateWheelValveAndStem != null) {
                    onUpdateWheelValveAndStem(targetBikeForValve, targetWheelForValve, valve, depthMm, stemMm)
                } else {
                    onUpdateWheelValve(targetBikeForValve, targetWheelForValve, valve)
                }
            },
            onPickValvePhoto = { onAddPhotoToBike(targetBikeForValve, BikePhotoKind.VALVE) },
            onDismiss = {
                valvePickerBikeId = null
                valvePickerWheelKey = null
            }
        )
    }
}

@Composable
private fun GarageSearchResultsView(
    results: GarageSearchResults,
    onOpenBike: (BikeProfile) -> Unit,
    onShowMechanic: (BikeProfile, WheelSpecRecord) -> Unit,
    onEditWheelValve: (BikeProfile, WheelSpecRecord) -> Unit,
    onOpenHelpTopic: (String) -> Unit,
    onLookupSize: ((String) -> Unit)?,
    onClearSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)

    ResponsiveContentBox(
        maxWidth = 960.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        if (results.isEmpty) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "No matches for \"${results.query}\"",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Try a bike name, ETRTO code (like 35-622), valve type, rim size, or sizing topic.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onClearSearch) {
                        Text("Clear search")
                    }
                    if (onLookupSize != null) {
                        Button(onClick = { onLookupSize(results.query) }) {
                            Text("Look up as size")
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    val countLabel = if (results.totalCount == 1) "1 match" else "${results.totalCount} matches"
                    Text(
                        text = "$countLabel across your bikes & sizing data",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }

                if (results.bikes.isNotEmpty()) {
                    item {
                        Text(
                            text = "Bikes & Wheelsets (${results.bikes.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    items(results.bikes, key = { "bike_${it.bike.id}" }) { hit ->
                        BikeSearchResultCard(
                            hit = hit,
                            cardBorder = cardBorder,
                            onOpenBike = { onOpenBike(hit.bike) },
                            onShowMechanic = { wheel -> onShowMechanic(hit.bike, wheel) },
                            onEditWheelValve = { wheel -> onEditWheelValve(hit.bike, wheel) }
                        )
                    }
                }

                if (results.standards.isNotEmpty()) {
                    item {
                        Text(
                            text = "Wheel Size Standards (${results.standards.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    items(results.standards, key = { "std_${it.bsdMm}" }) { standard ->
                        StandardSearchResultCard(
                            standard = standard,
                            cardBorder = cardBorder
                        )
                    }
                }

                if (results.guideTopics.isNotEmpty()) {
                    item {
                        Text(
                            text = "Sizing Guide (${results.guideTopics.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    items(results.guideTopics, key = { "guide_${it.id}" }) { topic ->
                        GuideSearchResultCard(
                            topic = topic,
                            cardBorder = cardBorder,
                            onOpenHelp = { onOpenHelpTopic(topic.id) }
                        )
                    }
                }

                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun BikeSearchResultCard(
    hit: BikeSearchHit,
    cardBorder: BorderStroke,
    onOpenBike: () -> Unit,
    onShowMechanic: (WheelSpecRecord) -> Unit,
    onEditWheelValve: (WheelSpecRecord) -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = cardBorder,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenBike)
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    BikeAvatarMedallion(bikeName = hit.bike.name, bikeId = hit.bike.id, size = 34.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = hit.bike.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Open ${hit.bike.name} details",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (hit.matchReasons.isNotEmpty()) {
                Text(
                    text = "Matched: ${hit.matchReasons.joinToString(" · ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            val wheelsToShow = hit.matchedWheels.ifEmpty { hit.bike.wheels }
            for (wheel in wheelsToShow) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { onShowMechanic(wheel) }
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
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
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Open ${wheel.displayHeading} shop card",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    WheelSpecBadgeRow(
                        wheel = wheel,
                        hasRimPhoto = hit.bike.photos.any { it.kind == BikePhotoKind.RIM },
                        onEditValve = { onEditWheelValve(wheel) }
                    )
                }
            }

            if (hit.matchedPhotos.isNotEmpty()) {
                val photoSummary = hit.matchedPhotos.joinToString(", ") { photo ->
                    photo.caption.ifBlank { photo.kind.displayName }
                }
                Text(
                    text = "Saved photo match: $photoSummary",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun StandardSearchResultCard(
    standard: BeadSeatStandard,
    cardBorder: BorderStroke
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = cardBorder,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PartBadge(kind = PartKind.WHEEL_RIM, text = "${standard.bsdMm} mm")
                Text(
                    text = standard.commonName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            val families = listOfNotNull(standard.frenchFamily, standard.imperialFamily).distinct().joinToString(" · ")
            if (families.isNotBlank()) {
                Text(
                    text = families,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = standard.typicalBikes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun GuideSearchResultCard(
    topic: SizingGuideTopic,
    cardBorder: BorderStroke,
    onOpenHelp: () -> Unit
) {
    Card(
        onClick = onOpenHelp,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = cardBorder,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.HelpOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = topic.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = topic.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Open sizing guide",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BikeProfileCard(
    bike: BikeProfile,
    photoFiles: Map<String, File>,
    onOpenBike: () -> Unit,
    onShowMechanic: (WheelSpecRecord) -> Unit,
    onEditWheelValve: (WheelSpecRecord) -> Unit,
    onExportSample: (BikePhotoRecord) -> Unit
) {
    val accent = rememberBikeAccent(bike.name, bike.id)
    Card(
        onClick = onOpenBike,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        CardAccentRibbon(color = accent.stripe)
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
                    BikeAvatarMedallion(bikeName = bike.name, bikeId = bike.id, size = 38.dp)
                    Spacer(Modifier.width(10.dp))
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
                    WheelSpecBadgeRow(
                        wheel = wheel,
                        hasRimPhoto = bike.photos.any { it.kind == BikePhotoKind.RIM },
                        onEditValve = { onEditWheelValve(wheel) }
                    )
                }
            }

            if (bike.photos.isNotEmpty()) {
                Text(
                    text = if (bike.photos.size == 1) "1 saved photo" else "${bike.photos.size} saved photos",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
    var showZoomed by remember { mutableStateOf(false) }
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
                contentDescription = "${photo.kind.displayName} — tap to zoom",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(SidewallTheme.palette.mediaBackdrop)
                    .clickable { showZoomed = true }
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
    if (showZoomed) {
        ZoomablePhotoDialog(
            label = photo.kind.displayName,
            bitmap = null,
            file = file,
            onDismiss = { showZoomed = false }
        )
    }
}
