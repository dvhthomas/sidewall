package dev.sidewall.app.ui

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import dev.sidewall.core.FieldGuidance
import dev.sidewall.core.GuideCategory
import dev.sidewall.core.SizingBasicsGuide
import dev.sidewall.core.SizingGuideTopic
import dev.sidewall.core.TireClearanceCalculator

enum class HelpTab(val title: String) {
    HOW_TO_SCAN("How to Scan"),
    SIZING_BASICS("Sizing Basics")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SizingHelpScreen(
    onBack: () -> Unit,
    onGoHome: () -> Unit = onBack,
    initialTab: HelpTab = HelpTab.SIZING_BASICS,
    initialTopicId: String? = null,
    onCheckWheelRim: (() -> Unit)? = null
) {
    var selectedTab by rememberSaveable(initialTab, initialTopicId) { mutableIntStateOf(initialTab.ordinal) }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = { Text("Help") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    HomePillButton(
                        onClick = onGoHome,
                        modifier = Modifier.padding(end = 8.dp)
                    )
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
                when (HelpTab.entries[selectedTab]) {
                    HelpTab.HOW_TO_SCAN -> Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        HowToScanContent(
                            onCheckWheelRim = onCheckWheelRim,
                            onBack = onBack
                        )
                        Spacer(Modifier.height(24.dp))
                    }
                    HelpTab.SIZING_BASICS -> SizingBasicsContent(initialTopicId = initialTopicId)
                }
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
        text = "Rim Depth & Stem Length",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
    )
    Text(
        text = "Taller rims hide more of a Presta valve stem inside the rim. Match your rim height so your pump head can clamp on easily.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    RimDepthComparisonRow()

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
private fun SizingBasicsContent(initialTopicId: String? = null) {
    val uriHandler = LocalUriHandler.current
    val cardBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    val listState = rememberLazyListState()

    LaunchedEffect(initialTopicId) {
        if (initialTopicId != null) {
            val topicIndex = SizingBasicsGuide.topics.indexOfFirst { it.id == initialTopicId }
            if (topicIndex >= 0) {
                // Item 0 is TireRimFitDiagramCard; topics start at index 1.
                listState.scrollToItem(index = topicIndex + 1)
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "cutaway") {
            TireRimFitDiagramCard()
        }

        items(SizingBasicsGuide.topics, key = { it.id }) { topic ->
            SizingTopicCard(
                topic = topic,
                highlighted = topic.id == initialTopicId
            )
        }

        item(key = "reference_article") {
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
                            text = "References & Official Standards",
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

                    androidx.compose.material3.HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    SizingBasicsGuide.officialStandards.forEach { standard ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = standard.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = standard.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            androidx.compose.material3.OutlinedButton(
                                onClick = { runCatching { uriHandler.openUri(standard.url) } },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("View on iso.org")
                            }
                        }
                    }

                    Text(
                        text = "Links open in your phone's browser when online. Sidewall itself stays 100% offline.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item(key = "bottom_spacer") {
            Spacer(Modifier.height(24.dp))
        }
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
private fun SizingTopicCard(
    topic: SizingGuideTopic,
    highlighted: Boolean = false
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = if (highlighted) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        },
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
                val wheelFenderBmp = rememberDecodedAssetBitmap("guides/wheel_size_clearance_fenders.jpg", maxEdgePx = 1024)
                val rearBmp = rememberDecodedAssetBitmap("guides/rear_triangle_clearance.jpg", maxEdgePx = 1024)
                val forkBmp = rememberDecodedAssetBitmap("guides/front_fork_clearance.jpg", maxEdgePx = 1024)
                var zoomedGuide by remember { mutableStateOf<Pair<String, Bitmap>?>(null) }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Why wheel size & fenders change max tire width",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )

                    ClearancePhotoCallout(
                        title = "1. Wheel size & fenders/racks matter",
                        caption = "Smaller wheels (like 27.5\" / 650B) sit lower where tapered stays are wider, while taller wheels (29\" / 700C) reach higher into the narrow crown. Measure where your wheel actually sits—and inside fenders or rack stays if installed.",
                        bitmap = wheelFenderBmp,
                        contentDescription = "Side-by-side diagram showing a 27.5 inch 650B wheel sitting lower in a wider fork gap versus a taller 29 inch 700c wheel with fenders reaching a tighter gap",
                        onTap = { bmp -> zoomedGuide = "Wheel size & fender clearance" to bmp }
                    )

                    ClearancePhotoCallout(
                        title = "2. Rear frame (near seat tube)",
                        caption = "Measure straight across the narrowest inside gap between the rear stays (or inside rear mudguards/rack stays) at tire height.",
                        bitmap = rearBmp,
                        contentDescription = "Photo of a bicycle rear triangle showing the narrowest inside gap in millimeters between the rear stays near the upright seat tube",
                        onTap = { bmp -> zoomedGuide = "Rear frame clearance" to bmp }
                    )

                    ClearancePhotoCallout(
                        title = "3. Front fork (just below fork crown)",
                        caption = "Measure the narrowest inside distance between the fork legs—or inside the front fender—where the tire sits closest to the crown.",
                        bitmap = forkBmp,
                        contentDescription = "Photo of a bicycle front fork showing the narrowest inside gap in millimeters high up between the fork legs just below the fork crown",
                        onTap = { bmp -> zoomedGuide = "Front fork clearance" to bmp }
                    )

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Quick inch → mm guide (1 in = 25.4 mm)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = ink
                            )
                            Text(
                                text = TireClearanceCalculator.quickInchToMmReference.joinToString("  ·  ") { (inch, mm) ->
                                    "$inch ≈ $mm mm"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = muted
                            )
                        }
                    }

                    Text(
                        text = "Tap any photo to zoom. Use the tightest gap (frame, fork, fender, or rack) and leave ~4–6 mm on each side—knobby tread and wide rims can also add 1–3 mm.",
                        style = MaterialTheme.typography.labelSmall,
                        color = muted
                    )
                }

                zoomedGuide?.let { (label, bmp) ->
                    ZoomablePhotoDialog(
                        label = label,
                        bitmap = bmp,
                        file = null,
                        onDismiss = { zoomedGuide = null }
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

            SizingBasicsGuide.TOPIC_VALVE_STEM_LENGTH -> {
                val comparisonBmp = rememberDecodedAssetBitmap("guides/rim_depth_valve_length.jpg", maxEdgePx = 1024)
                val measureBmp = rememberDecodedAssetBitmap("guides/measure_rim_height.jpg", maxEdgePx = 1024)
                var zoomedGuide by remember { mutableStateOf<Pair<String, Bitmap>?>(null) }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Standard vs. tall rims: why stem length matters",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )

                    ClearancePhotoCallout(
                        title = "1. Standard rim vs. tall rim",
                        caption = "The valve stem has to pass all the way through the hollow rim and still stick out ~20 mm so your bike pump can clamp on.",
                        bitmap = comparisonBmp,
                        contentDescription = "Side-by-side cutaway comparing a standard 18 to 30 mm rim using a 40 to 48 mm Presta stem against a taller 40 to 60 mm racing rim needing a 60 to 80 mm stem",
                        onTap = { bmp -> zoomedGuide = "Standard vs. tall rim" to bmp }
                    )

                    ClearancePhotoCallout(
                        title = "2. How to check your own wheel",
                        caption = "Measure the height of the solid rim band from where the rubber tire meets the rim down to where the spokes attach.",
                        bitmap = measureBmp,
                        contentDescription = "Close-up of a bicycle wheel showing where to measure rim height from tire edge to spoke edge and showing the Presta valve sticking out about 20 mm for a pump",
                        onTap = { bmp -> zoomedGuide = "How to measure rim height" to bmp }
                    )

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Online buying cheat sheet (Presta)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = ink
                            )
                            SizingBasicsGuide.valveStemLengthTiers.forEachIndexed { index, tier ->
                                if (index > 0) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(1.dp)
                                    ) {
                                        Text(
                                            text = tier.rimHeightLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = ink
                                        )
                                        Text(
                                            text = tier.rimHeightExample,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = muted
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (index == 0) {
                                            SidewallTheme.palette.confirmedBg
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        }
                                    ) {
                                        Text(
                                            text = tier.recommendedStemMm,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (index == 0) {
                                                SidewallTheme.palette.confirmedInk
                                            } else {
                                                ink
                                            },
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = "Tap either picture to zoom in. Unsure between two lengths? Going one size longer is safe.",
                        style = MaterialTheme.typography.labelSmall,
                        color = muted
                    )
                }

                zoomedGuide?.let { (label, bmp) ->
                    ZoomablePhotoDialog(
                        label = label,
                        bitmap = bmp,
                        file = null,
                        onDismiss = { zoomedGuide = null }
                    )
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

@Composable
private fun ClearancePhotoCallout(
    title: String,
    caption: String,
    bitmap: Bitmap?,
    contentDescription: String,
    onTap: (Bitmap) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = ContentScale.FillWidth,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(SidewallTheme.palette.mediaBackdrop)
                    .clickable { onTap(bitmap) }
            )
        }
        Text(
            text = caption,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
