package dev.sidewall.app.ui

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.sidewall.core.MeasurementSystem
import dev.sidewall.core.RimAnalysis
import dev.sidewall.core.RimDepthTier
import dev.sidewall.core.ScanFlowStep
import dev.sidewall.core.SidewallAnalysis
import dev.sidewall.core.TireDisplayFormatter
import dev.sidewall.core.ValveType
import dev.sidewall.core.WheelRimDisplayPolicy

/**
 * Guided 3-phase capture flow for getting bike wheel info into Sidewall:
 * 1. Tire Sidewall (confirm detected size or edit/retake; fast-skip straight to Inner Tube)
 * 2. Valve & Stem Length (visual-first picker with rim-height pictures + optional on-device VLM detect)
 * 3. Wheelset / Rim Info (optional scan or type inner bead width & rim height)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanFlowScreen(
    step: ScanFlowStep,
    analysis: SidewallAnalysis,
    rimAnalysis: RimAnalysis?,
    capturedBitmap: Bitmap?,
    valveBitmap: Bitmap?,
    selectedValveType: ValveType,
    selectedRimInnerWidthMm: Int?,
    selectedRimDepthMm: Int?,
    selectedStemLengthMm: Int?,
    hasCapableVlm: Boolean,
    isScanning: Boolean,
    isClassifyingValve: Boolean,
    valveAiHint: String?,
    preferredMeasurementSystem: MeasurementSystem,
    onBack: () -> Unit,
    onRetakeTire: () -> Unit,
    onEditSizeText: (String) -> Unit,
    onUpdateValveAndStem: (ValveType, Int?, Int?) -> Unit,
    onSnapValvePhoto: () -> Unit,
    onPickValvePhoto: () -> Unit,
    onUpdateRimInfo: (innerWidthMm: Int?, depthMm: Int?) -> Unit,
    onScanRimPhoto: () -> Unit,
    onAdvance: () -> Unit,
    onSkipToSummary: () -> Unit,
    onOpenFullSizingGuide: () -> Unit
) {
    var showSizeExplainer by rememberSaveable { mutableStateOf(false) }
    var showZoomedTire by remember { mutableStateOf(false) }

    val stepTitle = when (step) {
        ScanFlowStep.TIRE -> "Step 1 of 3 · Tire"
        ScanFlowStep.VALVE -> "Step 2 of 3 · Valve"
        ScanFlowStep.RIM -> "Step 3 of 3 · Rim (Optional)"
        ScanFlowStep.SUMMARY -> "Summary"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = stepTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (step != ScanFlowStep.SUMMARY && (analysis.hasTireSize || rimAnalysis?.hasRimSize == true)) {
                        TextButton(onClick = onSkipToSummary) {
                            Text("Skip to Tube")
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
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                StepProgressStrip(currentStep = step)

                when (step) {
                    ScanFlowStep.TIRE -> TireConfirmStep(
                        analysis = analysis,
                        rimAnalysis = rimAnalysis,
                        capturedBitmap = capturedBitmap,
                        isScanning = isScanning,
                        preferredSystem = preferredMeasurementSystem,
                        onZoomPhoto = { showZoomedTire = true },
                        onRetake = onRetakeTire,
                        onEditSizeText = onEditSizeText,
                        onExplainSize = { showSizeExplainer = true },
                        onNext = onAdvance,
                        onSkipToSummary = onSkipToSummary
                    )

                    ScanFlowStep.VALVE -> ValveStep(
                        selectedValveType = selectedValveType,
                        selectedRimDepthMm = selectedRimDepthMm,
                        selectedStemLengthMm = selectedStemLengthMm,
                        valveBitmap = valveBitmap,
                        hasCapableVlm = hasCapableVlm,
                        isClassifyingValve = isClassifyingValve,
                        valveAiHint = valveAiHint,
                        onUpdateValveAndStem = onUpdateValveAndStem,
                        onSnapValvePhoto = onSnapValvePhoto,
                        onPickValvePhoto = onPickValvePhoto,
                        onNext = onAdvance,
                        onSkip = onAdvance
                    )

                    ScanFlowStep.RIM -> RimStep(
                        tireBsdMm = analysis.primaryTire?.bsdMm,
                        rimAnalysis = rimAnalysis,
                        selectedRimInnerWidthMm = selectedRimInnerWidthMm,
                        selectedRimDepthMm = selectedRimDepthMm,
                        onUpdateRimInfo = onUpdateRimInfo,
                        onScanRimPhoto = onScanRimPhoto,
                        onFinish = onAdvance
                    )

                    ScanFlowStep.SUMMARY -> Unit
                }

                Spacer(Modifier.height(20.dp))
            }
        }
    }

    if (showSizeExplainer) {
        SizeExplainerSheet(
            exampleCode = analysis.primaryTire?.etrtoCode ?: rimAnalysis?.rimSpec?.etrtoRimCode,
            onOpenFullGuide = onOpenFullSizingGuide,
            onDismiss = { showSizeExplainer = false }
        )
    }

    if (showZoomedTire && capturedBitmap != null) {
        ZoomablePhotoDialog(
            label = "Tire sidewall",
            bitmap = capturedBitmap,
            file = null,
            onDismiss = { showZoomedTire = false }
        )
    }
}

@Composable
private fun StepProgressStrip(currentStep: ScanFlowStep) {
    val activeIdx = currentStep.stepNumber.coerceIn(1, 3)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        for (i in 1..3) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        if (i <= activeIdx) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant
                    )
            )
        }
    }
}

@Composable
private fun TireConfirmStep(
    analysis: SidewallAnalysis,
    rimAnalysis: RimAnalysis?,
    capturedBitmap: Bitmap?,
    isScanning: Boolean,
    preferredSystem: MeasurementSystem,
    onZoomPhoto: () -> Unit,
    onRetake: () -> Unit,
    onEditSizeText: (String) -> Unit,
    onExplainSize: () -> Unit,
    onNext: () -> Unit,
    onSkipToSummary: () -> Unit
) {
    val tire = analysis.primaryTire
    val rim = rimAnalysis?.rimSpec
    var editing by rememberSaveable(analysis.rawInput) { mutableStateOf(false) }
    var draftText by rememberSaveable(analysis.rawInput) { mutableStateOf(tire?.etrtoCode ?: analysis.rawInput) }

    if (capturedBitmap != null) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(SidewallTheme.palette.mediaBackdrop)
                .clickable(enabled = !isScanning, onClick = onZoomPhoto)
        ) {
            Image(
                bitmap = capturedBitmap.asImageBitmap(),
                contentDescription = "Captured tire photo — tap to zoom",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
            if (isScanning) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color.White)
                }
            }
        }
    }

    if (isScanning) {
        Text(
            text = "Reading tire sidewall…",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        return
    }

    if (tire != null) {
        val display = remember(tire, preferredSystem, analysis.parsedMarkings) {
            TireDisplayFormatter.formatTireDisplay(tire, preferredSystem, analysis.parsedMarkings)
        }
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = SidewallTheme.palette.confirmedInk,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "TIRE FOUND",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = SidewallTheme.palette.confirmedInk
                        )
                    }
                    TextButton(onClick = { editing = !editing }) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (editing) "Cancel" else "Fix")
                    }
                }

                Text(
                    text = display.primaryLabel,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                TappableSizeLabel(
                    sizeCode = tire.etrtoCode,
                    onExplainSize = onExplainSize
                )

                if (editing) {
                    Spacer(Modifier.height(4.dp))
                    OutlinedTextField(
                        value = draftText,
                        onValueChange = { draftText = it },
                        label = { Text("Tire size", maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                        placeholder = { Text("e.g. 37-622 or 700x35C", maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        enabled = draftText.isNotBlank(),
                        onClick = {
                            onEditSizeText(draftText.trim())
                            editing = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Update Size")
                    }
                }
            }
        }

        Button(
            onClick = onNext,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Next: Pick Valve")
            Spacer(Modifier.width(6.dp))
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
        }

        OutlinedButton(
            onClick = onSkipToSummary,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Skip straight to Inner Tube")
        }
    } else if (rim != null) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "RIM FOUND",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = SidewallTheme.palette.rimBadgeInk
                )
                Text(
                    text = rim.etrtoRimCode,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                TappableSizeLabel(sizeCode = rim.etrtoRimCode, onExplainSize = onExplainSize)
            }
        }
        Button(onClick = onNext, modifier = Modifier.fillMaxWidth()) {
            Text("Next: Pick Valve")
        }
    } else {
        // Nothing read yet — friendly visual tip showing where sidewall numbers live
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SidewallLocationIllustration(modifier = Modifier.size(64.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Couldn't read a tire size",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Look along the side of the rubber for numbers like 37-622 or 700×35C.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    label = { Text("Type the size", maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                    placeholder = { Text("e.g. 37-622 or 26x2.0", maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(onClick = onRetake, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Retake")
                    }
                    Button(
                        enabled = draftText.isNotBlank(),
                        onClick = { onEditSizeText(draftText.trim()) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Look up")
                    }
                }
            }
        }
    }
}

@Composable
private fun ValveStep(
    selectedValveType: ValveType,
    selectedRimDepthMm: Int?,
    selectedStemLengthMm: Int?,
    valveBitmap: Bitmap?,
    hasCapableVlm: Boolean,
    isClassifyingValve: Boolean,
    valveAiHint: String?,
    onUpdateValveAndStem: (ValveType, Int?, Int?) -> Unit,
    onSnapValvePhoto: () -> Unit,
    onPickValvePhoto: () -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit
) {
    val activeTier = RimDepthTier.fromRimDepthMm(selectedRimDepthMm)
        ?: RimDepthTier.fromStemLengthMm(selectedStemLengthMm)

    // Brief visual header explaining what the valve stem is & why it matters
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ValveLocationDiagram(modifier = Modifier.size(56.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Check the air valve on your wheel",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "The wrong valve won't fit your rim hole. Taller rims need a longer stem.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (isClassifyingValve) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Text(
                text = "Checking valve photo on-device…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else if (valveAiHint != null) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = valveAiHint,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }

    Text(
        text = "Tap the valve that matches yours",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold
    )

    ValveVisualComparisonRow(
        selectedValve = selectedValveType,
        onSelectValve = { picked ->
            val nextStem = if (picked == ValveType.PRESTA) selectedStemLengthMm else null
            onUpdateValveAndStem(picked, selectedRimDepthMm, nextStem)
        }
    )

    if (selectedValveType == ValveType.PRESTA) {
        Text(
            text = "How tall is your rim? (picks stem length)",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
        RimDepthComparisonRow(
            selectedTier = activeTier,
            onSelectTier = { tier ->
                onUpdateValveAndStem(
                    ValveType.PRESTA,
                    tier.representativeDepthMm,
                    tier.recommendedStemMm
                )
            }
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(48, 60, 80).forEach { stemMm ->
                FilterChip(
                    selected = selectedStemLengthMm == stemMm,
                    onClick = {
                        val depth = selectedRimDepthMm ?: RimDepthTier.fromStemLengthMm(stemMm)?.representativeDepthMm
                        onUpdateValveAndStem(ValveType.PRESTA, depth, stemMm)
                    },
                    colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    label = {
                        Text(
                            text = "$stemMm mm",
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    // Optional photo shortcut (runs local VLM if available, or saves photo for the shop)
    if (hasCapableVlm) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = dev.sidewall.core.ValveClassificationParser.valvePhotoGuidance(hasCapableVlm = true),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else {
        Text(
            text = dev.sidewall.core.ValveClassificationParser.valvePhotoGuidance(hasCapableVlm = false),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedButton(
            onClick = onSnapValvePhoto,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                if (hasCapableVlm) Icons.Rounded.AutoAwesome else Icons.Rounded.CameraAlt,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                when {
                    valveBitmap != null -> "Retake Photo"
                    hasCapableVlm -> "Detect Photo"
                    else -> "Snap Valve"
                }
            )
        }
        OutlinedButton(
            onClick = onPickValvePhoto,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Gallery")
        }
    }

    Button(
        onClick = onNext,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("Next: Wheel Rim (Optional)")
        Spacer(Modifier.width(6.dp))
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
    }

    if (selectedValveType == ValveType.UNKNOWN) {
        TextButton(
            onClick = onSkip,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Skip for now")
        }
    }
}

@Composable
private fun RimStep(
    tireBsdMm: Int?,
    rimAnalysis: RimAnalysis?,
    selectedRimInnerWidthMm: Int?,
    selectedRimDepthMm: Int?,
    onUpdateRimInfo: (innerWidthMm: Int?, depthMm: Int?) -> Unit,
    onScanRimPhoto: () -> Unit,
    onFinish: () -> Unit
) {
    val initialInner = selectedRimInnerWidthMm ?: rimAnalysis?.rimSpec?.innerRimWidthMm
    var innerDraft by rememberSaveable(initialInner) { mutableStateOf(initialInner?.toString().orEmpty()) }
    var depthDraft by rememberSaveable(selectedRimDepthMm) { mutableStateOf(selectedRimDepthMm?.toString().orEmpty()) }

    val parsedInner = innerDraft.trim().toIntOrNull()
    val parsedDepth = depthDraft.trim().toIntOrNull()
    val innerValid = innerDraft.isBlank() || (parsedInner != null && parsedInner in 8..100)
    val depthValid = depthDraft.isBlank() || (parsedDepth != null && parsedDepth in 10..120)

    val inferredRim = remember(tireBsdMm) {
        tireBsdMm?.let { WheelRimDisplayPolicy.inferFromTire(it) }
    }

    // Single compact header showing known rim diameter from tire + prompt to add width/height
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RimStickerLocationDiagram(modifier = Modifier.size(56.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = inferredRim?.let { "Known: ${it.summaryLine}" } ?: "Optional: Check your rim sticker",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = inferredRim?.addDetailsSuggestion
                        ?: "A stamp like 622×19 shows safe replacement tire widths.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    OutlinedButton(
        onClick = onScanRimPhoto,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Scan Rim Sticker")
    }

    OutlinedTextField(
        value = innerDraft,
        onValueChange = { next ->
            val clean = next.filter { it.isDigit() }.take(3)
            innerDraft = clean
            val v = clean.toIntOrNull()?.takeIf { it in 8..100 }
            if (clean.isEmpty() || v != null) {
                onUpdateRimInfo(v, parsedDepth?.takeIf { it in 10..120 })
            }
        },
        label = { Text("Inside rim width (mm)", maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
        placeholder = { Text("e.g. 19", maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
        isError = !innerValid,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth()
    )

    OutlinedTextField(
        value = depthDraft,
        onValueChange = { next ->
            val clean = next.filter { it.isDigit() }.take(3)
            depthDraft = clean
            val v = clean.toIntOrNull()?.takeIf { it in 10..120 }
            if (clean.isEmpty() || v != null) {
                onUpdateRimInfo(parsedInner?.takeIf { it in 8..100 }, v)
            }
        },
        label = { Text("Rim height (mm)", maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
        placeholder = { Text("e.g. 22 standard", maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
        isError = !depthValid,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth()
    )

    val hasRimInput = parsedInner != null || parsedDepth != null
    Button(
        enabled = innerValid && depthValid,
        onClick = {
            onUpdateRimInfo(
                parsedInner?.takeIf { it in 8..100 },
                parsedDepth?.takeIf { it in 10..120 }
            )
            onFinish()
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(if (hasRimInput) "See My Setup & Tube" else "Skip — See My Tube")
    }
}

@Composable
private fun SidewallLocationIllustration(modifier: Modifier = Modifier) {
    val tireColor = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.primary
    Canvas(
        modifier = modifier.semantics {
            contentDescription = "Diagram showing the side of a bicycle tire where size numbers are molded"
        }
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        drawCircle(tireColor, radius = size.minDimension * 0.44f, center = Offset(cx, cy), style = Stroke(width = 7f))
        drawCircle(tireColor.copy(alpha = 0.4f), radius = size.minDimension * 0.28f, center = Offset(cx, cy), style = Stroke(width = 2.5f))
        // Highlight arc on the sidewall where numbers are printed
        drawArc(
            color = accent,
            startAngle = -55f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = Offset(cx - size.minDimension * 0.36f, cy - size.minDimension * 0.36f),
            size = Size(size.minDimension * 0.72f, size.minDimension * 0.72f),
            style = Stroke(width = 5f, cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun ValveLocationDiagram(modifier: Modifier = Modifier) {
    val rimColor = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.primary
    Canvas(
        modifier = modifier.semantics {
            contentDescription = "Diagram showing the valve stem poking inward from the wheel rim"
        }
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.40f
        drawCircle(rimColor, radius = r, center = Offset(cx, cy), style = Stroke(width = 4f))
        // Hub dot
        drawCircle(rimColor.copy(alpha = 0.5f), radius = 4f, center = Offset(cx, cy))
        // Valve stem poking inward from the bottom of the rim
        drawLine(
            color = accent,
            start = Offset(cx, cy + r),
            end = Offset(cx, cy + r * 0.42f),
            strokeWidth = 5f,
            cap = StrokeCap.Round
        )
        drawCircle(accent, radius = 4.5f, center = Offset(cx, cy + r * 0.42f))
    }
}

@Composable
private fun RimStickerLocationDiagram(modifier: Modifier = Modifier) {
    val rimColor = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.primary
    Canvas(
        modifier = modifier.semantics {
            contentDescription = "Diagram showing the metal rim band where the 622x19 sticker is placed"
        }
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        drawCircle(rimColor.copy(alpha = 0.35f), radius = size.minDimension * 0.44f, center = Offset(cx, cy), style = Stroke(width = 4f))
        drawCircle(rimColor, radius = size.minDimension * 0.32f, center = Offset(cx, cy), style = Stroke(width = 5f))
        // Highlighted sticker badge on the rim band
        drawArc(
            color = accent,
            startAngle = -35f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = Offset(cx - size.minDimension * 0.32f, cy - size.minDimension * 0.32f),
            size = Size(size.minDimension * 0.64f, size.minDimension * 0.64f),
            style = Stroke(width = 6f, cap = StrokeCap.Round)
        )
    }
}
