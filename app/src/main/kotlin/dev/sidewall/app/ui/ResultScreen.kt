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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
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
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.sidewall.app.ai.ReadResult
import dev.sidewall.app.ai.ReaderEngine
import dev.sidewall.core.CanonicalFixture
import dev.sidewall.core.SidewallAnalysis
import dev.sidewall.core.TireStandards
import dev.sidewall.core.TubeFitQuality
import dev.sidewall.core.WarningSeverity

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ResultScreen(
    analysis: SidewallAnalysis,
    readResult: ReadResult?,
    capturedBitmap: Bitmap?,
    enhancedBitmap: Bitmap?,
    showEnhancedPreview: Boolean,
    isScanning: Boolean,
    selectedEngine: ReaderEngine,
    activeFixture: CanonicalFixture?,
    onBack: () -> Unit,
    onToggleEnhanced: () -> Unit,
    onRescan: () -> Unit,
    onOpenEngineSettings: () -> Unit,
    onEditText: (String) -> Unit
) {
    var editing by remember(analysis.rawInput) { mutableStateOf(false) }
    var draftText by remember(analysis.rawInput) { mutableStateOf(analysis.rawInput) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(activeFixture?.id ?: "Tire & Tube Result") },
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
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    )
                }
            }

            // Primary tire card or helpful "no size found" prompt
            val tire = analysis.primaryTire
            if (tire != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "YOUR TIRE SIZE (ISO / ETRTO)",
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
                            "Rotate the wheel to find the 3-digit ISO code (like 28-622 or 47-559) or size (like 700x28C or 26x1.95). For faint black-on-black lettering, turn on the flashlight and angle it sideways.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(onClick = { editing = true }) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Type marking manually")
                        }
                    }
                }
            }

            // Warnings (ambiguity traps like 26x1 3/8, 28x1 1/2, 650B/C, 27" vs 700C)
            for (warning in analysis.warnings) {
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

            // Inner tube shopping list
            if (analysis.tubeRecommendations.isNotEmpty()) {
                Text(
                    "Compatible Inner Tubes to Buy",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                for (tube in analysis.tubeRecommendations) {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    tube.boxLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = when (tube.fitQuality) {
                                        TubeFitQuality.EXACT -> MaterialTheme.colorScheme.primary
                                        TubeFitQuality.COMPATIBLE_ALIAS -> MaterialTheme.colorScheme.tertiary
                                        TubeFitQuality.EMERGENCY_STRETCH -> MaterialTheme.colorScheme.secondary
                                    }
                                ) {
                                    Text(
                                        tube.fitQuality.label,
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall,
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

            // Valve type guide
            Text(
                "Check Your Valve Before Buying",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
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
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                onEditText(draftText)
                                editing = false
                            }) {
                                Text("Re-parse")
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("700x28C", "650x42B", "26 x 1 3/8", "28 x 1 1/2", "27 x 1 1/4").forEach { ex ->
                                    AssistChip(onClick = { draftText = ex }, label = { Text(ex) })
                                }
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
