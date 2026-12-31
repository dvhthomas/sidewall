package dev.sidewall.app.ui

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import dev.sidewall.app.BuildConfig
import dev.sidewall.app.ai.ReadResult
import dev.sidewall.app.ai.ReaderEngine
import dev.sidewall.core.CanonicalFixture
import dev.sidewall.core.MatchConfidence
import dev.sidewall.core.MeasurementSystem
import dev.sidewall.core.MechanicCardFormatter
import dev.sidewall.core.RimAnalysis
import dev.sidewall.core.ShoppingLinkBuilder
import dev.sidewall.core.SidewallAnalysis
import dev.sidewall.core.TireDisplayFormatter
import dev.sidewall.core.TireStandards
import dev.sidewall.core.TubeBuyingGuideBuilder
import dev.sidewall.core.ValveType
import dev.sidewall.core.WarningSeverity
import dev.sidewall.core.WheelRimDisplayPolicy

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
    onOpenSizingHelp: () -> Unit = {},
    onOpenValveStemHelp: (() -> Unit)? = null,
    preferredMeasurementSystem: MeasurementSystem = MeasurementSystem.FRENCH,
    onSelectMeasurementSystem: (MeasurementSystem) -> Unit = {},
    onShareCard: (() -> Unit)? = null
) {
    val uriHandler = LocalUriHandler.current
    val haptic = LocalHapticFeedback.current
    var showMoreDetails by rememberSaveable(analysis.rawInput) { mutableStateOf(false) }
    var editing by rememberSaveable(analysis.rawInput) { mutableStateOf(false) }
    var draftText by rememberSaveable(analysis.rawInput) { mutableStateOf(analysis.rawInput) }
    var showValvePicker by rememberSaveable { mutableStateOf(false) }
    var showRimDepthGuide by rememberSaveable { mutableStateOf(false) }

    val tire = analysis.primaryTire
    val rim = rimAnalysis?.rimSpec
    val activeWarnings = if (tire != null) analysis.warnings else rimAnalysis?.warnings.orEmpty() + analysis.warnings
    val activeTubes = if (tire != null) analysis.tubeRecommendations else rimAnalysis?.tubeRecommendations.orEmpty()

    // Crisp entrance animation + subtle haptic tick so instant lookups visibly feel "found"
    val hasMatch = (tire != null || rim != null) && !isScanning
    val resultKey = "${analysis.rawInput}|${tire?.etrtoCode}|${rim?.etrtoRimCode}|$isScanning"
    val heroReveal = remember { Animatable(if (hasMatch) 0f else 1f) }
    val checkPop = remember { Animatable(if (hasMatch) 0.4f else 1f) }
    val detailsReveal = remember { Animatable(if (hasMatch) 0f else 1f) }

    LaunchedEffect(resultKey) {
        if (hasMatch) {
            heroReveal.snapTo(0f)
            checkPop.snapTo(0.4f)
            detailsReveal.snapTo(0f)
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            launch {
                heroReveal.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
                )
            }
            launch {
                delay(110L)
                checkPop.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
            launch {
                delay(90L)
                detailsReveal.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                )
            }
        } else {
            heroReveal.snapTo(1f)
            checkPop.snapTo(1f)
            detailsReveal.snapTo(1f)
        }
    }

    val shoppingQuery = remember(analysis, rimAnalysis, selectedValveType) {
        when {
            tire != null -> MechanicCardFormatter.fromSidewallAnalysis(analysis, selectedValveType).shoppingSearchQuery
            rim != null -> MechanicCardFormatter.fromRimAnalysis(rimAnalysis, selectedValveType).shoppingSearchQuery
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
                    if ((tire != null || rim != null) && onShareCard != null) {
                        IconButton(onClick = onShareCard) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share shop card")
                        }
                    }
                    if (capturedBitmap != null) {
                        IconButton(onClick = onRescan, enabled = !isScanning) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Re-scan")
                        }
                    }
                    IconButton(onClick = onOpenSizingHelp) {
                        Icon(
                            Icons.AutoMirrored.Rounded.HelpOutline,
                            contentDescription = "Help"
                        )
                    }
                    HomePillButton(
                        onClick = onGoHome,
                        modifier = Modifier.padding(end = 8.dp)
                    )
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

            // Clean photo preview (tap to open pinch-to-zoom viewer)
            if (capturedBitmap != null) {
                var showZoomedPhoto by remember { mutableStateOf(false) }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.mediaBackdrop)
                        .clickable(enabled = !isScanning) { showZoomedPhoto = true }
                ) {
                    Image(
                        bitmap = capturedBitmap.asImageBitmap(),
                        contentDescription = "Captured tire photo — tap to zoom",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (!isScanning) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.65f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp)
                        ) {
                            Text(
                                text = "Tap to zoom",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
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
                if (showZoomedPhoto) {
                    ZoomablePhotoDialog(
                        label = "Captured photo",
                        bitmap = capturedBitmap,
                        file = null,
                        onDismiss = { showZoomedPhoto = false }
                    )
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
                val tireDisplay = remember(tire, preferredMeasurementSystem, analysis.parsedMarkings) {
                    TireDisplayFormatter.formatTireDisplay(
                        tire = tire,
                        preferred = preferredMeasurementSystem,
                        allMarkings = analysis.parsedMarkings
                    )
                }
                val formattedPressure = remember(analysis.pressure, tireDisplay.activeSystem) {
                    TireDisplayFormatter.formatPressure(analysis.pressure, tireDisplay.activeSystem)
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = PartKind.TIRE.cardContainerColor()),
                    border = cardBorder,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = heroReveal.value
                            translationY = (1f - heroReveal.value) * 28.dp.toPx()
                            val scale = 0.96f + 0.04f * heroReveal.value
                            scaleX = scale
                            scaleY = scale
                        }
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PartBadge(kind = PartKind.TIRE, text = "YOUR TIRE")
                            val exact = tire.confidence == MatchConfidence.EXACT
                            if (exact) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = palette.confirmedBg,
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = checkPop.value
                                        scaleY = checkPop.value
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = palette.confirmedInk,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Found",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.confirmedInk
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    onClick = onOpenManualEntry,
                                    shape = RoundedCornerShape(999.dp),
                                    color = palette.cautionBg,
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = checkPop.value
                                        scaleY = checkPop.value
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Best guess · Fix",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.cautionInk
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Fix tire size",
                                            tint = palette.cautionInk,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = tireDisplay.primaryLabel,
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tireDisplay.secondaryLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        formattedPressure?.let { pressureText ->
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "Pressure: $pressureText",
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = heroReveal.value
                            translationY = (1f - heroReveal.value) * 28.dp.toPx()
                            val scale = 0.96f + 0.04f * heroReveal.value
                            scaleX = scale
                            scaleY = scale
                        }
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
                                color = palette.cautionBg,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = checkPop.value
                                    scaleY = checkPop.value
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = palette.cautionInk,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Rim found",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.cautionInk
                                    )
                                }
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
                            text = "${rim.beadSeatDiameterMm} mm rim · ${rim.innerRimWidthMm} mm inside",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Fits ${rim.recommendedTireWidthRangeMm.first}–${rim.recommendedTireWidthRangeMm.last} mm tires",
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
                            "No tire size found",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Wipe dusty lettering and try again, or type the size.",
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

            // ── STEP 2: TUBE TO BUY (compatible tubes for this verified tire + valve stem) ───────
            if (tire != null || rim != null) {
                val tubeGuide = remember(tire, rim, activeTubes, selectedValveType, preferredMeasurementSystem) {
                    when {
                        tire != null -> TubeBuyingGuideBuilder.forTire(
                            tire = tire,
                            recommendations = activeTubes,
                            valveType = selectedValveType,
                            preferredSystem = preferredMeasurementSystem
                        )
                        rim != null -> TubeBuyingGuideBuilder.forRim(
                            rim = rim,
                            recommendations = activeTubes,
                            valveType = selectedValveType
                        )
                        else -> null
                    }
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = PartKind.INNER_TUBE.cardContainerColor()),
                    border = cardBorder,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = detailsReveal.value
                            translationY = (1f - detailsReveal.value) * 20.dp.toPx()
                        }
                ) {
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
                                PartBadge(kind = PartKind.INNER_TUBE, text = "TUBE TO BUY")
                                Text(
                                    text = if (tire != null) "Compatible tubes for this tire" else "Possible tubes for this rim",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            tubeGuide?.options?.firstOrNull()?.let { topOpt ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (topOpt.isBestFit) palette.confirmedBg else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = topOpt.fitBadge,
                                        color = if (topOpt.isBestFit) palette.confirmedInk else MaterialTheme.colorScheme.onSurface,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        tubeGuide?.options?.firstOrNull()?.let { topOpt ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = topOpt.primaryBoxLabel,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                val aliasSuffix = if (topOpt.alternateBoxLabels.isNotEmpty()) {
                                    " · also ${topOpt.alternateBoxLabels.joinToString(", ")}"
                                } else {
                                    ""
                                }
                                Text(
                                    text = "ETRTO ${topOpt.etrtoRange}$aliasSuffix",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        tubeGuide?.let { guide ->
                            Text(
                                text = guide.anyBoxRule,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (guide.commonCodes.isNotEmpty()) {
                                Text(
                                    text = "Common codes: ${guide.commonCodes.joinToString(" · ")}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Single clean guided Valve Stem row — opens the visual ValvePickerSheet
                        val valvePicked = selectedValveType != ValveType.UNKNOWN
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (valvePicked) {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            } else {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (valvePicked) {
                                    MaterialTheme.colorScheme.outlineVariant
                                } else {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showValvePicker = true }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (valvePicked) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = palette.confirmedInk,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = if (valvePicked) {
                                                "${selectedValveType.displayName} valve"
                                            } else {
                                                "Pick a valve stem"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (valvePicked) {
                                                TubeBuyingGuideBuilder.valveStemGuidance(selectedValveType)
                                            } else {
                                                "Tap to match Presta or Schrader"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (valvePicked) {
                                    Text(
                                        text = "Change",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (selectedValveType == ValveType.PRESTA) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        if (onOpenValveStemHelp != null) {
                                            onOpenValveStemHelp()
                                        } else {
                                            showRimDepthGuide = true
                                        }
                                    }
                                    .padding(horizontal = 4.dp, vertical = 4.dp),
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

                        if (valveBitmap != null) {
                            Image(
                                bitmap = valveBitmap.asImageBitmap(),
                                contentDescription = "Captured valve stem photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(88.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.mediaBackdrop)
                            )
                        }
                    }
                }

                if (tire != null && rim == null) {
                    val inferredRim = remember(tire.bsdMm) {
                        WheelRimDisplayPolicy.inferFromTire(tire.bsdMm)
                    }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = PartKind.WHEEL_RIM.cardContainerColor()),
                        border = cardBorder,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                alpha = detailsReveal.value
                                translationY = (1f - detailsReveal.value) * 18.dp.toPx()
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = inferredRim.summaryLine,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = inferredRim.addDetailsSuggestion,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            OutlinedButton(
                                onClick = onCheckRim,
                                colors = neutralOutlined
                            ) {
                                Text("Add rim")
                            }
                        }
                    }
                }

                // ── STEP 3: DIRECT ACTIONS (Single Material You primary CTA: Save to Bike) ─
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.graphicsLayer {
                        alpha = detailsReveal.value
                        translationY = (1f - detailsReveal.value) * 16.dp.toPx()
                    }
                ) {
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

                    if (shoppingLink.isAffiliate) {
                        Text(
                            text = "Search Online uses an affiliate link.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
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
                                val allCaptured = analysis.parsedMarkings.distinct().ifEmpty { listOf(tire.sourceMarking) }
                                DetailRow(
                                    if (allCaptured.size > 1) "Markings read" else "Read from tire",
                                    allCaptured.joinToString(" · ")
                                )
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
                                    label = { Text("Tire or rim marking", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    supportingText = { Text("e.g. 37-622, 700x35C, or 622-19") },
                                    singleLine = true,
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

    if (showValvePicker) {
        ValvePickerSheet(
            selectedValve = selectedValveType,
            valveBitmap = valveBitmap,
            onSelectValve = onSelectValveType,
            onSnapValvePhoto = onSnapValvePhoto,
            onPickValvePhoto = onPickValvePhoto,
            onDismiss = { showValvePicker = false }
        )
    }

    if (showRimDepthGuide) {
        RimDepthGuideSheet(onDismiss = { showRimDepthGuide = false })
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
