package dev.sidewall.app.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.sidewall.app.BuildConfig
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
    activeModelLabel: String = "Auto (Pixel Gemini Nano · On-device OCR)",
    sampleCount: Int = 14,
    onCheckWheelRim: (() -> Unit)? = null,
    onOpenAdvancedEngine: (() -> Unit)? = null,
    onOpenSamples: (() -> Unit)? = null
) {
    var selectedTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab.ordinal) }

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
                            color = MaterialTheme.colorScheme.onSurface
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
                        activeModelLabel = activeModelLabel,
                        sampleCount = sampleCount,
                        onOpenAdvancedEngine = onOpenAdvancedEngine,
                        onOpenSamples = onOpenSamples
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }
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

    Text(
        text = "A plain-English guide to how tire width, wheel rim inner width, and frame clearance fit together.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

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
                    imageVector = Icons.Rounded.MenuBook,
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
    activeModelLabel: String,
    sampleCount: Int,
    onOpenAdvancedEngine: (() -> Unit)?,
    onOpenSamples: (() -> Unit)?
) {
    val cardBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    val neutralOutlined = ButtonDefaults.outlinedButtonColors(
        contentColor = MaterialTheme.colorScheme.onSurface
    )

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
            AppInfoRow("Reading model", activeModelLabel)
            AppInfoRow("License", "MIT License (Open Source)")
            AppInfoRow("Privacy", "100% offline · No internet permission")
            AppInfoRow("Account", "None required")
        }
    }

    if (onOpenAdvancedEngine != null || onOpenSamples != null) {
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
                    text = "Developer & Testing Tools",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Optional tools for testing on-device reading engines or sample tire photos. Most riders never need these.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                if (onOpenAdvancedEngine != null) {
                    OutlinedButton(
                        onClick = onOpenAdvancedEngine,
                        colors = neutralOutlined,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("On-device reader settings")
                    }
                }
                if (onOpenSamples != null) {
                    TextButton(
                        onClick = onOpenSamples,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Sample photo validation bench ($sampleCount)")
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
                text = "Even a tubeless rim has a valve stem coming through the rim bed — check the valve base for a rubber O-ring and locknut if you're unsure whether there's a tube inside.",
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
