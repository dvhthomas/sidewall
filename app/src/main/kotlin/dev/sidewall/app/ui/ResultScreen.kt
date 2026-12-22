package dev.sidewall.app.ui

import android.graphics.Bitmap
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
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.sidewall.app.ai.ReadResult
import dev.sidewall.app.ai.ReaderEngine
import dev.sidewall.core.CanonicalFixture
import dev.sidewall.core.MatchConfidence
import dev.sidewall.core.RimAnalysis
import dev.sidewall.core.SidewallAnalysis
import dev.sidewall.core.TireStandards
import dev.sidewall.core.TubeFitQuality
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
    onCheckRim: () -> Unit
) {
    var editing by rememberSaveable(analysis.rawInput) { mutableStateOf(false) }
    var draftText by rememberSaveable(analysis.rawInput) { mutableStateOf(analysis.rawInput) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(activeFixture?.id ?: "Tire & Tube Result", maxLines = 1, overflow = TextOverflow.Ellipsis) },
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
                    IconButton(onClick = onOpenEngineSettings) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = "AI Engine")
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
            // Optional canonical fixture ground-truth badge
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
                    color = if (matched) Color(0xFF1B3A24) else Color(0xFF442222)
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
                            tint = if (matched) Color(0xFF7CE89B) else Color(0xFFFFB4AB)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Fixture [${fix.difficulty}] • Expected: $expectedIso",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                            Text(
                                text = fix.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFDDE3EA)
                            )
                        }
                    }
                }
            }

            // Image preview + CLAHE emboss toggle
            val previewBmp = if (showEnhancedPreview && enhancedBitmap != null) enhancedBitmap else capturedBitmap
            if (previewBmp != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black)
                ) {
                    Image(
                        bitmap = previewBmp.asImageBitmap(),
                        contentDescription = "Captured tire sidewall",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (isScanning) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0x88000000)),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                    FilterChip(
                        selected = showEnhancedPreview,
                        onClick = onToggleEnhanced,
                        label = { Text(if (showEnhancedPreview) "CLAHE Enhanced" else "Original") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Contrast, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color(0xCC15181F),
                            labelColor = Color.White,
                            iconColor = Color.White
                        ),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    )
                }
            }

            // Primary tire card, wheel-rim fallback card, or guided "no size found" prompt
            val tire = analysis.primaryTire
            val rim = rimAnalysis?.rimSpec
            val activeWarnings = if (tire != null) analysis.warnings else rimAnalysis?.warnings.orEmpty() + analysis.warnings
            val activeTubes = if (tire != null) analysis.tubeRecommendations else rimAnalysis?.tubeRecommendations.orEmpty()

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

            if (tire != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = if (tire.confidence == MatchConfidence.EXACT) {
                                "YOUR TIRE SIZE (ISO / ETRTO)"
                            } else {
                                "YOUR TIRE SIZE • ${tire.confidence.label.uppercase()}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = tire.etrtoCode,
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "${tire.widthMm} mm wide • ${tire.bsdMm} mm bead-seat diameter",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f))
                        Spacer(Modifier.height(10.dp))

                        EquivalentRow("Wheel class", tire.equivalentLabels.wheelClass)
                        tire.equivalentLabels.french?.let { EquivalentRow("French size", it) }
                        EquivalentRow("Imperial", tire.equivalentLabels.imperial)
                        EquivalentRow("Read from sidewall", "${tire.sourceMarking} (${tire.sourceSystem.displayName})")
                    }
                }
            } else if (rim != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "WHEEL RIM FALLBACK (DIAMETER LOCKED)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = rim.etrtoRimCode,
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "${rim.beadSeatDiameterMm} mm rim diameter • ${rim.innerRimWidthMm} mm inner rim width",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Typical tire widths on this rim: ${rim.recommendedTireWidthRangeMm.first}–${rim.recommendedTireWidthRangeMm.last} mm (confirm width visually).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            } else {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "No tire size marking found in this photo",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Spin the wheel slowly, wipe dusty black lettering with a wet finger, or check the other tire. If tire text is completely worn off, check the wheel rim stamp (like 622x19C).",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(onClick = onOpenFieldGuide) {
                                Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Where to look?")
                            }
                            OutlinedButton(onClick = onCheckRim) {
                                Icon(Icons.Rounded.Album, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Check wheel rim")
                            }
                            OutlinedButton(onClick = onOpenManualEntry) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Type manually")
                            }
                        }
                    }
                }
            }

            // Primary actions when a tire or rim size is identified
            if (tire != null || rim != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onShowMechanic,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Show Mechanic")
                    }
                    OutlinedButton(
                        onClick = onSaveToBike,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save to Bike")
                    }
                }
            }

            // Warnings (ambiguity traps like 26x1 3/8, 28x1 1/2, 650B/C, 27" vs 700C, 24x1 1/8, rim-only)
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
                    Row(modifier = Modifier.padding(14.dp)) {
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
                            Text(
                                warning.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(warning.detail, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            // Inner tube shopping list (WCAG AA compliant badge contrast + non-squeezed layout)
            if (activeTubes.isNotEmpty()) {
                Text(
                    "Compatible Inner Tubes to Buy",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                for (tube in activeTubes) {
                    val (badgeBg, badgeFg, badgeText) = when (tube.fitQuality) {
                        TubeFitQuality.EXACT -> Triple(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.onPrimary,
                            "Best Match"
                        )
                        TubeFitQuality.COMPATIBLE_ALIAS -> Triple(
                            MaterialTheme.colorScheme.tertiary,
                            MaterialTheme.colorScheme.onTertiary,
                            "Also Fits"
                        )
                        TubeFitQuality.EMERGENCY_STRETCH -> Triple(
                            MaterialTheme.colorScheme.secondary,
                            MaterialTheme.colorScheme.onSecondary,
                            "Close Stretch"
                        )
                    }
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    tube.boxLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = badgeBg
                                ) {
                                    Text(
                                        badgeText,
                                        color = badgeFg,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "ETRTO range: ${tube.etrtoRange}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(tube.notes, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            // Tire pressure card (if detected)
            analysis.pressure?.let { p ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            "Sidewall Pressure Rating",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        val psiText = if (p.minPsi != null && p.maxPsi != null) {
                            "${p.minPsi}–${p.maxPsi} PSI"
                        } else {
                            "Max ${p.maxPsi ?: p.minPsi} PSI"
                        }
                        val barText = if (p.minBar != null && p.maxBar != null) {
                            "${p.minBar}–${p.maxBar} BAR"
                        } else {
                            "${p.maxBar ?: p.minBar} BAR"
                        }
                        Text("$psiText  ($barText)", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }

            // Step 2: Interactive Valve Visual Guide + Valve Photo Capture
            Text(
                "Step 2: Check & Snap Your Valve Stem",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Tap the valve that matches your wheel (or snap a quick photo of your valve stem so the shop mechanic can confirm type & stem length).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                .height(110.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onSnapValvePhoto,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (valveBitmap == null) "Snap Valve" else "Retake Valve")
                        }
                        OutlinedButton(
                            onClick = onPickValvePhoto,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Gallery")
                        }
                    }
                    HorizontalDivider()
                    TireStandards.valveGuide.forEachIndexed { idx, v ->
                        if (idx > 0) HorizontalDivider()
                        Column {
                            Text(
                                "${v.name} • ${v.rimHoleMm}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(v.howToSpot, style = MaterialTheme.typography.bodySmall)
                            Text(
                                v.tip,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    HorizontalDivider()
                    Column {
                        Text(
                            "Not sure if your wheel is Tubeless?",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Even if a tire says TLR/TR/Tubeless Ready, it may still have a tube inside. Clues you're running tubeless: a Presta valve with a rubber O-ring under the rim locknut and milky sealant when you briefly press the tip. Either way, a matching inner tube still works as a spare.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Quick-correct detected text + local AI diagnostics
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Detected Sidewall Text", style = MaterialTheme.typography.titleSmall)
                        AssistChip(
                            onClick = { editing = !editing },
                            label = { Text(if (editing) "Cancel" else "Fix typo") },
                            leadingIcon = { Icon(Icons.Rounded.Edit, null, Modifier.size(16.dp)) }
                        )
                    }
                    readResult?.let { rr ->
                        Text(
                            text = rr.diagnostics,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    if (editing) {
                        OutlinedTextField(
                            value = draftText,
                            onValueChange = { draftText = it },
                            label = { Text("Enter sidewall marking (e.g. 28-622, 650x38B, 26 x 1 3/8)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                onEditText(draftText)
                                editing = false
                            }
                        ) {
                            Text("Re-parse")
                        }
                        Spacer(Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("700x28C", "650x42B", "26 x 1 3/8", "28 x 1 1/2", "27 x 1 1/4", "622x19C").forEach { ex ->
                                AssistChip(onClick = { draftText = ex }, label = { Text(ex) })
                            }
                        }
                    } else {
                        Text(
                            text = analysis.rawInput.ifBlank { "(empty)" },
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun EquivalentRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}
