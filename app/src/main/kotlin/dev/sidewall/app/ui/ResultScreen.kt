package dev.sidewall.app.ui

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.sidewall.app.BuildConfig
import dev.sidewall.app.ai.ReadResult
import dev.sidewall.app.ai.ReaderEngine
import dev.sidewall.core.CanonicalFixture
import dev.sidewall.core.MatchConfidence
import dev.sidewall.core.MechanicCardFormatter
import dev.sidewall.core.RimAnalysis
import dev.sidewall.core.ShoppingLinkBuilder
import dev.sidewall.core.SidewallAnalysis
import dev.sidewall.core.TireStandards
import dev.sidewall.core.ValveType
import dev.sidewall.core.WarningSeverity

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ResultScreen(
    analysis: SidewallAnalysis,
    rimAnalysis: RimAnalysis?,
    readResult: ReadResult?,
    capturedBitmap: Bitmap?,
    enhancedBitmap: Bitmap?,
    valveBitmap: Bitmap?,
    selectedValveType: ValveType,
    showEnhancedPreview: Boolean,
    isScanning: Boolean,
    selectedEngine: ReaderEngine,
    activeFixture: CanonicalFixture?,
    statusToast: String?,
    errorMessage: String?,
    onBack: () -> Unit,
    onGoHome: () -> Unit = onBack,
    onToggleEnhanced: () -> Unit,
    onRescan: () -> Unit,
    onOpenEngineSettings: () -> Unit,
    onEditText: (String) -> Unit,
    onOpenManualEntry: () -> Unit,
    onSelectValveType: (ValveType) -> Unit,
    onSnapValvePhoto: () -> Unit,
    onPickValvePhoto: () -> Unit,
    onSaveToBike: () -> Unit,
    onShowMechanic: () -> Unit,
    onOpenFieldGuide: () -> Unit,
    onCheckRim: () -> Unit,
    onOpenSizingHelp: () -> Unit = {}
) {
    val uriHandler = LocalUriHandler.current
    var showMoreDetails by rememberSaveable(analysis.rawInput) { mutableStateOf(false) }
    var editing by rememberSaveable(analysis.rawInput) { mutableStateOf(false) }
    var draftText by rememberSaveable(analysis.rawInput) { mutableStateOf(analysis.rawInput) }

    val tire = analysis.primaryTire
    val rim = rimAnalysis?.rimSpec
    val activeWarnings = if (tire != null) analysis.warnings else rimAnalysis?.warnings.orEmpty() + analysis.warnings
    val activeTubes = if (tire != null) analysis.tubeRecommendations else rimAnalysis?.tubeRecommendations.orEmpty()

    val shoppingQuery = remember(analysis, rimAnalysis, selectedValveType) {
        when {
            tire != null -> MechanicCardFormatter.fromSidewallAnalysis(analysis, selectedValveType).shoppingSearchQuery
            rim != null -> MechanicCardFormatter.fromRimAnalysis(rimAnalysis!!, selectedValveType).shoppingSearchQuery
            else -> ""
        }
    }
    val shoppingLink = remember(shoppingQuery) {
        ShoppingLinkBuilder.build(
            query = shoppingQuery,
            storeName = BuildConfig.SHOPPING_STORE_NAME,
            urlTemplate = BuildConfig.SHOPPING_URL_TEMPLATE,
            isAffiliate = BuildConfig.SHOPPING_IS_AFFILIATE
        )
    }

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
                title = { Text(activeFixture?.id ?: "Scan Result", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to camera")
                    }
                },
                actions = {
                    if (capturedBitmap != null) {
                        IconButton(onClick = onRescan, enabled = !isScanning) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Re-scan")
                        }
                    }
                    IconButton(onClick = onGoHome) {
                        Icon(androidx.compose.material.icons.Icons.Rounded.Home, contentDescription = "Home")
                    }
                    androidx.compose.material3.TextButton(
                        onClick = onOpenSizingHelp,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.HelpOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Help")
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
            // Optional canonical fixture ground-truth badge (only shown when testing samples)
            activeFixture?.let { fix ->
                val expectedIso = if (fix.expectedIsoBsdMm != null) {
                    "${fix.expectedIsoWidthMm}-${fix.expectedIsoBsdMm}"
                } else {
                    "No size"
                }
                val matched = if (fix.expectedIsoBsdMm == null) {
                    analysis.primaryTire == null
                } else {
                    analysis.primaryTire?.bsdMm == fix.expectedIsoBsdMm &&
                        (fix.expectedIsoWidthMm == null ||
                            kotlin.math.abs((analysis.primaryTire?.widthMm ?: 0) - fix.expectedIsoWidthMm!!) <= 3)
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (matched) palette.confirmedBg else MaterialTheme.colorScheme.errorContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (matched) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = if (matched) palette.confirmedInk else MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Sample [${fix.difficulty}] · Expected: $expectedIso",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (matched) palette.confirmedInk else MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = fix.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Clean photo preview (no technical CLAHE toggle clutter)
            if (capturedBitmap != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.mediaBackdrop)
                ) {
                    Image(
                        bitmap = capturedBitmap.asImageBitmap(),
                        contentDescription = "Captured tire photo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (isScanning) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(palette.mediaBackdrop.copy(alpha = 0.65f)),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = Color.White)
                        }
                    }
                }
            }

            if (errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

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

            // ── STEP 1: YOUR TIRE (or YOUR WHEEL RIM) ───────────────────────
            if (tire != null) {
                val primaryDisplay = tire.equivalentLabels.french ?: tire.etrtoCode
                val secondaryDisplay = if (tire.equivalentLabels.french != null) {
                    "${tire.etrtoCode} · ${tire.widthMm} mm wide"
                } else {
                    "${tire.equivalentLabels.imperial} · ${tire.widthMm} mm wide"
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = PartKind.TIRE.cardContainerColor()),
                    border = cardBorder,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PartBadge(kind = PartKind.TIRE, text = "YOUR TIRE")
                            val exact = tire.confidence == MatchConfidence.EXACT
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (exact) palette.confirmedBg else palette.cautionBg
                            ) {
                                Text(
                                    text = if (exact) "Confirmed" else "Best guess",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (exact) palette.confirmedInk else palette.cautionInk,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = primaryDisplay,
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = secondaryDisplay,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        analysis.pressure?.let { p ->
                            Spacer(Modifier.height(10.dp))
                            val psiText = if (p.minPsi != null && p.maxPsi != null) {
                                "${p.minPsi}–${p.maxPsi} PSI"
                            } else {
                                "Max ${p.maxPsi ?: p.minPsi} PSI"
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "Tire pressure: $psiText",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            } else if (rim != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = PartKind.WHEEL_RIM.cardContainerColor()),
                    border = cardBorder,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PartBadge(kind = PartKind.WHEEL_RIM, text = "YOUR WHEEL RIM")
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.cautionBg
                            ) {
                                Text(
                                    text = "Rim only",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.cautionInk,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = rim.etrtoRimCode,
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${rim.beadSeatDiameterMm} mm metal rim · ${rim.innerRimWidthMm} mm inside",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Usually fits ${rim.recommendedTireWidthRangeMm.first}–${rim.recommendedTireWidthRangeMm.last} mm tires — check your tire width visually.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = cardBorder,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Couldn't spot a tire size yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Spin the wheel slowly, wipe dusty lettering with a wet finger, or type the number from your tire or metal rim.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(onClick = onOpenManualEntry) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Type size")
                            }
                            OutlinedButton(
                                onClick = onOpenFieldGuide,
                                colors = neutralOutlined
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("How to scan")
                            }
                        }
                    }
                }
            }

            // Warnings (ambiguity traps & best-guess double-checks)
            for (warning in activeWarnings) {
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

            // ── STEP 2: TUBE TO BUY (1 clear top pick + Valve picker) ───────
            if (tire != null || rim != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = PartKind.INNER_TUBE.cardContainerColor()),
                    border = cardBorder,
                    shape = RoundedCornerShape(18.dp),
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
                            PartBadge(kind = PartKind.INNER_TUBE, text = "TUBE TO BUY")
                            if (activeTubes.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = "Top Pick",
                                        color = MaterialTheme.colorScheme.onSurface,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        activeTubes.firstOrNull()?.let { topTube ->
                            val cleanBox = topTube.boxLabel.replace(Regex("\\s*\\([^)]*\\)"), "").trim()
                            Text(
                                text = cleanBox,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Text(
                            text = "Match your valve & snap a photo",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        ValveVisualComparisonRow(
                            selectedValve = selectedValveType,
                            onSelectValve = onSelectValveType
                        )
                        if (valveBitmap != null) {
                            Image(
                                bitmap = valveBitmap.asImageBitmap(),
                                contentDescription = "Captured valve stem photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(100.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.mediaBackdrop)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onSnapValvePhoto,
                                colors = neutralOutlined,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (valveBitmap == null) "Snap Valve" else "Retake")
                            }
                            OutlinedButton(
                                onClick = onPickValvePhoto,
                                colors = neutralOutlined,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Gallery")
                            }
                        }
                    }
                }

                // ── STEP 3: DIRECT ACTIONS (Single Material You primary CTA: Save to Bike) ─
                Button(
                    onClick = onSaveToBike,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Save to Bike")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onShowMechanic,
                        colors = neutralOutlined,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Shop Card")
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

                Text(
                    text = if (shoppingLink.isAffiliate) {
                        "Search Online uses an affiliate link in your browser. Sidewall stays 100% offline."
                    } else {
                        "Search Online opens in your browser when online. Sidewall stays 100% offline."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // ── SINGLE COLLAPSED DRAWER: MORE DETAILS & FIX TEXT ────────────
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = cardBorder,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                    ExpandableDetailsToggle(
                        label = if (showMoreDetails) "Hide details & fix text" else "More details & fix text",
                        expanded = showMoreDetails,
                        onToggle = { showMoreDetails = !showMoreDetails }
                    )
                    if (showMoreDetails) {
                        Column(
                            modifier = Modifier.padding(bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (tire != null) {
                                HorizontalDivider()
                                PartBadge(kind = PartKind.TIRE, text = "TECHNICAL TIRE NUMBERS")
                                DetailRow("ISO / ETRTO", tire.etrtoCode)
                                tire.equivalentLabels.french?.let { DetailRow("French", it) }
                                DetailRow("Imperial", tire.equivalentLabels.imperial)
                                DetailRow("Wheel class", tire.equivalentLabels.wheelClass)
                                DetailRow("Wheel rim diameter", "${tire.bsdMm} mm")
                                DetailRow("Read from tire", tire.sourceMarking)
                            }

                            if (activeTubes.isNotEmpty()) {
                                HorizontalDivider()
                                PartBadge(kind = PartKind.INNER_TUBE, text = "ALL TUBE SIZES THAT FIT")
                                activeTubes.forEach { t ->
                                    Text(
                                        text = "${t.boxLabel} · ETRTO ${t.etrtoRange}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            if (tire != null) {
                                HorizontalDivider()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        PartBadge(kind = PartKind.WHEEL_RIM, text = "WHEEL RIM")
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "Fits a ${tire.bsdMm} mm metal rim (${tire.equivalentLabels.wheelClass})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    OutlinedButton(onClick = onCheckRim) {
                                        Icon(Icons.Rounded.Album, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Check rim")
                                    }
                                }
                            }

                            HorizontalDivider()
                            Text(
                                text = "Not sure if your wheel is Tubeless?",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Even if a tire says TLR/TR/Tubeless Ready, it may still have a tube inside. Clues your wheel is set up tubeless: a Presta valve with a rubber O-ring under the rim locknut and milky sealant when you briefly press the tip. Either way, a matching inner tube still works as a spare.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Text we read", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = analysis.rawInput.ifBlank { "(empty)" },
                                        fontFamily = FontFamily.Monospace,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                AssistChip(
                                    onClick = { editing = !editing },
                                    label = { Text(if (editing) "Cancel" else "Fix typo") },
                                    leadingIcon = { Icon(Icons.Rounded.Edit, null, Modifier.size(16.dp)) }
                                )
                            }
                            if (editing) {
                                OutlinedTextField(
                                    value = draftText,
                                    onValueChange = { draftText = it },
                                    label = { Text("Type tire or rim marking (e.g. 37-622, 622-19)") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        onEditText(draftText)
                                        editing = false
                                    }
                                ) {
                                    Text("Update")
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
    }
}
