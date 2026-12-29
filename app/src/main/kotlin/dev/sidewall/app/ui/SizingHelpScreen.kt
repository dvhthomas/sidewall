package dev.sidewall.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.sidewall.app.BuildConfig
import dev.sidewall.app.ai.EngineAvailability
import dev.sidewall.app.ai.EngineStatus
import dev.sidewall.app.ai.ReaderEngine
import dev.sidewall.core.FieldGuidance
import dev.sidewall.core.GuideCategory
import dev.sidewall.core.SizingBasicsGuide
import dev.sidewall.core.SizingGuideTopic

enum class HelpTab(val title: String) {
    HOW_TO_SCAN("How to Scan"),
    SIZING_BASICS("Sizing Basics"),
    APP_INFO("App Info")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SizingHelpScreen(
    onBack: () -> Unit,
    initialTab: HelpTab = HelpTab.SIZING_BASICS,
    selectedEngine: ReaderEngine = ReaderEngine.AUTO,
    engineStatuses: List<EngineStatus> = emptyList(),
    activeModelLabel: String = "Auto (Pixel Gemini Nano · On-device OCR)",
    downloadBanner: String? = null,
    isDownloadingGeminiNano: Boolean = false,
    sampleCount: Int = 14,
    bikeCount: Int = 0,
    onCheckWheelRim: (() -> Unit)? = null,
    onSelectEngine: ((ReaderEngine) -> Unit)? = null,
    onDownloadGeminiNano: (() -> Unit)? = null,
    onOpenAdvancedEngine: (() -> Unit)? = null,
    onOpenSamples: (() -> Unit)? = null,
    onExportYamlFile: (() -> Unit)? = null,
    onShareYamlText: (() -> Unit)? = null,
    onImportYamlFile: (() -> Unit)? = null,
    onImportYamlText: ((String) -> Unit)? = null
) {
    var selectedTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab.ordinal) }
    var showPasteYamlDialog by rememberSaveable { mutableStateOf(false) }
    var pasteYamlDraft by rememberSaveable { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = { Text("Help & Info") },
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
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.onSurface,
                indicator = { tabPositions ->
                    if (selectedTab < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            ) {
                HelpTab.entries.forEachIndexed { idx, tab ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        selectedContentColor = MaterialTheme.colorScheme.onSurface,
                        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        text = { Text(tab.title, maxLines = 1) }
                    )
                }
            }

            ResponsiveContentBox(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (HelpTab.entries[selectedTab]) {
                        HelpTab.HOW_TO_SCAN -> HowToScanContent(
                            onCheckWheelRim = onCheckWheelRim,
                            onBack = onBack
                        )
                        HelpTab.SIZING_BASICS -> SizingBasicsContent()
                        HelpTab.APP_INFO -> AppInfoContent(
                            selectedEngine = selectedEngine,
                            engineStatuses = engineStatuses,
                            activeModelLabel = activeModelLabel,
                            downloadBanner = downloadBanner,
                            isDownloadingGeminiNano = isDownloadingGeminiNano,
                            sampleCount = sampleCount,
                            bikeCount = bikeCount,
                            onSelectEngine = onSelectEngine,
                            onDownloadGeminiNano = onDownloadGeminiNano,
                            onOpenAdvancedEngine = onOpenAdvancedEngine,
                            onOpenSamples = onOpenSamples,
                            onExportYamlFile = onExportYamlFile,
                            onShareYamlText = onShareYamlText,
                            onImportYamlFile = onImportYamlFile,
                            onOpenPasteYaml = if (onImportYamlText != null) {
                                {
                                    pasteYamlDraft = ""
                                    showPasteYamlDialog = true
                                }
                            } else null
                        )
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }

    if (showPasteYamlDialog && onImportYamlText != null) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showPasteYamlDialog = false },
            title = { Text("Import from Text") },
            text = {
                androidx.compose.material3.OutlinedTextField(
                    value = pasteYamlDraft,
                    onValueChange = { pasteYamlDraft = it },
                    label = { Text("Paste exported bike list") },
                    placeholder = { Text("version: 1\nbikes:\n  - name: ...") },
                    minLines = 5,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = pasteYamlDraft.isNotBlank(),
                    onClick = {
                        onImportYamlText(pasteYamlDraft)
                        showPasteYamlDialog = false
                    }
                ) { Text("Import") }
            },
            dismissButton = {
                TextButton(onClick = { showPasteYamlDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun HowToScanContent(
    onCheckWheelRim: (() -> Unit)?,
    onBack: () -> Unit
) {
    val cardBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    Text(
        text = "Here are the two kinds of tire markings you'll see on a sidewall:",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    for (example in FieldGuidance.visualExamples) {
        val bmp = rememberDecodedAssetBitmap("samples/${example.sampleAssetFile}", maxEdgePx = 720)
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = cardBorder,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = example.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(SidewallTheme.palette.mediaBackdrop)
                    )
                    Spacer(Modifier.height(8.dp))
                }
                Text(
                    text = "${example.title} — e.g. ${example.sampleMarking}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = example.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    Text(
        text = "Quick Valve Check",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
    )
    ValveVisualComparisonRow()

    Text(
        text = "Scanning Tips",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
    )
    for (tip in FieldGuidance.huntTips) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Rounded.Lightbulb,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = tip.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = tip.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (onCheckWheelRim != null) {
        Button(
            onClick = {
                onBack()
                onCheckWheelRim()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Text worn off? Type rim or tire size")
        }
    }
}

@Composable
private fun SizingBasicsContent() {
    val uriHandler = LocalUriHandler.current
    val cardBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)

    TireRimFitDiagramCard()

    for (topic in SizingBasicsGuide.topics) {
        SizingTopicCard(topic = topic)
    }

    val article = SizingBasicsGuide.sourceArticle
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = cardBorder,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Key Reference Article",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "${article.title} — ${article.author}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = article.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = { runCatching { uriHandler.openUri(article.url) } },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Open Article in Browser")
            }
            Text(
                text = "Opens in your phone's browser when online. Sidewall itself stays 100% offline.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AppInfoContent(
    selectedEngine: ReaderEngine,
    engineStatuses: List<EngineStatus>,
    activeModelLabel: String,
    downloadBanner: String?,
    isDownloadingGeminiNano: Boolean,
    sampleCount: Int,
    bikeCount: Int,
    onSelectEngine: ((ReaderEngine) -> Unit)?,
    onDownloadGeminiNano: (() -> Unit)?,
    onOpenAdvancedEngine: (() -> Unit)?,
    onOpenSamples: (() -> Unit)?,
    onExportYamlFile: (() -> Unit)?,
    onShareYamlText: (() -> Unit)?,
    onImportYamlFile: (() -> Unit)?,
    onOpenPasteYaml: (() -> Unit)?
) {
    val cardBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    val neutralOutlined = ButtonDefaults.outlinedButtonColors(
        contentColor = MaterialTheme.colorScheme.onSurface
    )
    val geminiStatus = engineStatuses.firstOrNull { it.engine == ReaderEngine.GEMINI_NANO }
    val isGeminiDownloading = isDownloadingGeminiNano ||
        geminiStatus?.availability == EngineAvailability.DOWNLOADING

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = cardBorder,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "About Sidewall",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            AppInfoRow("Version", BuildConfig.VERSION_NAME)
            AppInfoRow("Active AI reader", activeModelLabel)
            AppInfoRow("License", "MIT License (Open Source)")
            AppInfoRow("Privacy", "100% offline · No internet permission")
            AppInfoRow("Account", "None required")
        }
    }

    if (onExportYamlFile != null || onShareYamlText != null || onImportYamlFile != null || onOpenPasteYaml != null) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = cardBorder,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Backup & Restore",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Export your bikes, tire sizes, rims, and frame clearance to a small text file—or import them on another phone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (onExportYamlFile != null) {
                        OutlinedButton(
                            onClick = onExportYamlFile,
                            enabled = bikeCount > 0,
                            colors = neutralOutlined,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Export")
                        }
                    }
                    if (onShareYamlText != null) {
                        OutlinedButton(
                            onClick = onShareYamlText,
                            enabled = bikeCount > 0,
                            colors = neutralOutlined,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Share")
                        }
                    }
                }
                if (onImportYamlFile != null || onOpenPasteYaml != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (onImportYamlFile != null) {
                            OutlinedButton(
                                onClick = onImportYamlFile,
                                colors = neutralOutlined,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Import")
                            }
                        }
                        if (onOpenPasteYaml != null) {
                            OutlinedButton(
                                onClick = onOpenPasteYaml,
                                colors = neutralOutlined,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Paste")
                            }
                        }
                    }
                }
            }
        }
    }

    if (onOpenAdvancedEngine != null) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = cardBorder,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "On-Device AI Reader",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "Power-user option: choose which local AI engine reads faint or raised rubber sidewall markings—always 100% offline on your phone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                when {
                    isGeminiDownloading -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Downloading Gemini Nano",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                Text(
                                    text = downloadBanner ?: "Downloading Gemini Nano via Android AICore...",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Android AICore downloads the model on-device (usually on Wi-Fi). You can keep using Sidewall while it finishes.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                    geminiStatus?.availability == EngineAvailability.AVAILABLE && selectedEngine != ReaderEngine.GEMINI_NANO && onSelectEngine != null -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Built-in Gemini Nano available on this phone",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Your phone already has Gemini Nano built in. It reads dark, muddy, or low-contrast tire text more accurately than standard scanning.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Button(
                                    onClick = { onSelectEngine(ReaderEngine.GEMINI_NANO) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Switch to Built-in Gemini Nano")
                                }
                            }
                        }
                    }
                    geminiStatus?.availability == EngineAvailability.DOWNLOADABLE && onDownloadGeminiNano != null -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Upgrade to built-in Gemini Nano",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Your Pixel supports on-device Gemini Nano via AICore for sharper reading on worn black-on-black tires.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Button(
                                    onClick = onDownloadGeminiNano,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Enable Gemini Nano")
                                }
                            }
                        }
                    }
                    geminiStatus?.availability == EngineAvailability.AVAILABLE -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SidewallTheme.palette.confirmedBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Using your phone's built-in Gemini Nano for best accuracy on faint tire markings.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SidewallTheme.palette.confirmedInk,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }

                if (!isGeminiDownloading && !downloadBanner.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = downloadBanner,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                OutlinedButton(
                    onClick = onOpenAdvancedEngine,
                    colors = neutralOutlined,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Choose AI Engine or Import Model")
                }

                if (onOpenSamples != null) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    TextButton(
                        onClick = onOpenSamples,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Try built-in sample tire photos ($sampleCount)")
                    }
                }
            }
        }
    }
}

@Composable
private fun AppInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun TireRimFitDiagramCard() {
    val diagramBmp = rememberDecodedAssetBitmap("guides/tire_rim_fork_cutaway.jpg", maxEdgePx = 1024)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Front Fork, Tire, Rim & Valve (Cutaway)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            if (diagramBmp != null) {
                Image(
                    bitmap = diagramBmp.asImageBitmap(),
                    contentDescription = "Cutaway diagram of a bicycle front fork, tubeless tire width, rim inner width, and valve stem exiting the rim",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                )
            }
            Text(
                text = "Even a tubeless rim has a valve stem coming through the rim — check the valve base for a rubber O-ring and locknut if you're unsure whether there's a tube inside.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SizingTopicCard(topic: SizingGuideTopic) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (topic.category) {
                GuideCategory.TIRE -> PartBadge(kind = PartKind.TIRE)
                GuideCategory.INNER_TUBE -> PartBadge(kind = PartKind.INNER_TUBE)
                GuideCategory.WHEEL_RIM -> PartBadge(kind = PartKind.WHEEL_RIM)
                GuideCategory.FRAME_CLEARANCE -> {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = SidewallTheme.palette.frameBadgeBg,
                        contentColor = SidewallTheme.palette.frameBadgeInk
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.Straighten, contentDescription = null, modifier = Modifier.size(14.dp))
                            Text(
                                text = "FRAME & FORK",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            Text(
                text = topic.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            SizingTopicMiniDiagram(topicId = topic.id)

            Text(
                text = topic.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            topic.points.forEach { point ->
                Text(
                    text = "• $point",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Small, crisp inline picture inside each Help card so everyday riders can see
 * what tire width, wheel size, inside rim width, and fork space actually mean at a glance.
 */
@Composable
private fun SizingTopicMiniDiagram(topicId: String) {
    val bg = MaterialTheme.colorScheme.surfaceVariant
    val accent = MaterialTheme.colorScheme.primary
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        modifier = Modifier.fillMaxWidth()
    ) {
        when (topicId) {
            "rim-bead-width" -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Measure the INSIDE gap (e.g. 19 mm)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp)
                    ) {
                        val cx = size.width / 2f
                        val innerHalf = size.width * 0.16f
                        val outerHalf = size.width * 0.24f
                        val topY = size.height * 0.18f
                        val bottomY = size.height * 0.72f
                        val wallStroke = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)

                        // U-shaped metal rim cross-section
                        val rimPath = Path().apply {
                            moveTo(cx - outerHalf, topY)
                            lineTo(cx - outerHalf, bottomY)
                            lineTo(cx + outerHalf, bottomY)
                            lineTo(cx + outerHalf, topY)
                            moveTo(cx - innerHalf, topY)
                            lineTo(cx - innerHalf, bottomY - 10.dp.toPx())
                            lineTo(cx + innerHalf, bottomY - 10.dp.toPx())
                            lineTo(cx + innerHalf, topY)
                        }
                        drawPath(rimPath, color = ink.copy(alpha = 0.78f), style = wallStroke)

                        // Highlighted INSIDE width arrow between inner walls
                        val arrowY = topY + (bottomY - topY) * 0.34f
                        drawLine(
                            color = accent,
                            start = Offset(cx - innerHalf + 4.dp.toPx(), arrowY),
                            end = Offset(cx + innerHalf - 4.dp.toPx(), arrowY),
                            strokeWidth = 3.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        // Arrowheads
                        val tip = 6.dp.toPx()
                        drawLine(accent, Offset(cx - innerHalf + 4.dp.toPx(), arrowY), Offset(cx - innerHalf + 4.dp.toPx() + tip, arrowY - tip * 0.7f), 2.5.dp.toPx())
                        drawLine(accent, Offset(cx - innerHalf + 4.dp.toPx(), arrowY), Offset(cx - innerHalf + 4.dp.toPx() + tip, arrowY + tip * 0.7f), 2.5.dp.toPx())
                        drawLine(accent, Offset(cx + innerHalf - 4.dp.toPx(), arrowY), Offset(cx + innerHalf - 4.dp.toPx() - tip, arrowY - tip * 0.7f), 2.5.dp.toPx())
                        drawLine(accent, Offset(cx + innerHalf - 4.dp.toPx(), arrowY), Offset(cx + innerHalf - 4.dp.toPx() - tip, arrowY + tip * 0.7f), 2.5.dp.toPx())

                        // Dashed OUTSIDE width bracket underneath (not what to measure)
                        val outY = size.height * 0.90f
                        drawLine(
                            color = muted.copy(alpha = 0.65f),
                            start = Offset(cx - outerHalf, outY),
                            end = Offset(cx + outerHalf, outY),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                        )
                    }
                    Text(
                        text = "Not the wider outside edge underneath",
                        style = MaterialTheme.typography.labelSmall,
                        color = muted
                    )
                }
            }

            "frame-fork-clearance" -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Leave ~4–6 mm of open space on each side",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(78.dp)
                    ) {
                        val cx = size.width / 2f
                        val forkHalf = size.width * 0.24f
                        val tireHalf = size.width * 0.13f
                        val crownY = size.height * 0.18f
                        val bottomY = size.height * 0.88f

                        // Front fork arch + legs
                        val forkPath = Path().apply {
                            moveTo(cx - forkHalf, bottomY)
                            lineTo(cx - forkHalf, crownY + 14.dp.toPx())
                            quadraticTo(cx, crownY - 6.dp.toPx(), cx + forkHalf, crownY + 14.dp.toPx())
                            lineTo(cx + forkHalf, bottomY)
                        }
                        drawPath(forkPath, color = ink.copy(alpha = 0.8f), style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round))

                        // Tire oval centered inside fork
                        drawOval(
                            color = ink.copy(alpha = 0.22f),
                            topLeft = Offset(cx - tireHalf, crownY + 16.dp.toPx()),
                            size = Size(tireHalf * 2f, bottomY - crownY - 12.dp.toPx())
                        )
                        drawOval(
                            color = ink.copy(alpha = 0.75f),
                            topLeft = Offset(cx - tireHalf, crownY + 16.dp.toPx()),
                            size = Size(tireHalf * 2f, bottomY - crownY - 12.dp.toPx()),
                            style = Stroke(width = 2.5.dp.toPx())
                        )

                        // Highlighted side clearance gaps (left & right)
                        val gapY = size.height * 0.56f
                        drawLine(accent, Offset(cx - forkHalf + 5.dp.toPx(), gapY), Offset(cx - tireHalf - 3.dp.toPx(), gapY), 3.dp.toPx(), StrokeCap.Round)
                        drawLine(accent, Offset(cx + tireHalf + 3.dp.toPx(), gapY), Offset(cx + forkHalf - 5.dp.toPx(), gapY), 3.dp.toPx(), StrokeCap.Round)
                    }
                    Text(
                        text = "Measure the tightest gap between fork legs or rear frame",
                        style = MaterialTheme.typography.labelSmall,
                        color = muted
                    )
                }
            }

            "tire-width" -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Canvas(modifier = Modifier.size(width = 72.dp, height = 46.dp)) {
                            val cx = size.width / 2f
                            drawOval(
                                color = ink.copy(alpha = 0.16f),
                                topLeft = Offset(cx - 12.dp.toPx(), 6.dp.toPx()),
                                size = Size(24.dp.toPx(), 34.dp.toPx())
                            )
                            drawOval(
                                color = ink.copy(alpha = 0.8f),
                                topLeft = Offset(cx - 12.dp.toPx(), 6.dp.toPx()),
                                size = Size(24.dp.toPx(), 34.dp.toPx()),
                                style = Stroke(2.5.dp.toPx())
                            )
                        }
                        Text("Narrow (25–28 mm)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = ink)
                        Text("Lighter · faster", style = MaterialTheme.typography.labelSmall, color = muted)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Canvas(modifier = Modifier.size(width = 88.dp, height = 46.dp)) {
                            val cx = size.width / 2f
                            drawOval(
                                color = accent.copy(alpha = 0.2f),
                                topLeft = Offset(cx - 24.dp.toPx(), 4.dp.toPx()),
                                size = Size(48.dp.toPx(), 38.dp.toPx())
                            )
                            drawOval(
                                color = accent,
                                topLeft = Offset(cx - 24.dp.toPx(), 4.dp.toPx()),
                                size = Size(48.dp.toPx(), 38.dp.toPx()),
                                style = Stroke(2.5.dp.toPx())
                            )
                        }
                        Text("Wide (38–50+ mm)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = accent)
                        Text("Softer · more grip", style = MaterialTheme.typography.labelSmall, color = muted)
                    }
                }
            }

            "inner-tube-vs-tire" -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Canvas(modifier = Modifier.size(56.dp)) {
                        val r = size.minDimension * 0.36f
                        val c = Offset(size.width / 2f, size.height / 2f)
                        drawCircle(color = accent.copy(alpha = 0.25f), radius = r, center = c, style = Stroke(width = 9.dp.toPx()))
                        drawCircle(color = accent, radius = r, center = c, style = Stroke(width = 2.dp.toPx()))
                        // Valve stem pointing inward
                        drawLine(ink, Offset(c.x, c.y + r - 3.dp.toPx()), Offset(c.x, c.y + 4.dp.toPx()), 3.dp.toPx(), StrokeCap.Round)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "700 × 28–38c",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                        Text(
                            text = "Fits 32, 35 & 37 mm tires",
                            style = MaterialTheme.typography.labelSmall,
                            color = muted
                        )
                    }
                }
            }

            else -> {
                // tire-sizing-basics: 37 (width) - 622 (wheel circle)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Canvas(modifier = Modifier.size(62.dp)) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension * 0.42f
                        drawCircle(color = ink.copy(alpha = 0.8f), radius = r, center = c, style = Stroke(width = 5.dp.toPx()))
                        // Diameter arrow across wheel circle (622)
                        drawLine(accent, Offset(c.x - r + 5.dp.toPx(), c.y), Offset(c.x + r - 5.dp.toPx(), c.y), 2.5.dp.toPx(), StrokeCap.Round)
                        drawCircle(color = accent, radius = 2.5.dp.toPx(), center = Offset(c.x - r + 5.dp.toPx(), c.y))
                        drawCircle(color = accent, radius = 2.5.dp.toPx(), center = Offset(c.x + r - 5.dp.toPx(), c.y))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "37 - 622",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                        Text(
                            text = "37 mm wide · 622 mm wheel circle",
                            style = MaterialTheme.typography.labelSmall,
                            color = muted,
                            textAlign = TextAlign.Start
                        )
                    }
                }
            }
        }
    }
}
