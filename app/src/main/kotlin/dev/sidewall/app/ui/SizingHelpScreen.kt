package dev.sidewall.app.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.sidewall.app.BuildConfig
import dev.sidewall.core.GuideCategory
import dev.sidewall.core.SizingBasicsGuide
import dev.sidewall.core.SizingGuideTopic

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SizingHelpScreen(
    onBack: () -> Unit,
    activeModelLabel: String = "Auto (Pixel Gemini Nano · On-device OCR)",
    onOpenAdvancedEngine: (() -> Unit)? = null
) {
    val uriHandler = LocalUriHandler.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tire, Rim & Fit Basics") },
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "A quick plain-English guide to how tire width, wheel rim inner width, and frame clearance fit together.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Visual cross-section diagram of Fork, Tire Width, Inner Tube, and Rim Inner Bead Width
            TireRimFitDiagramCard()

            for (topic in SizingBasicsGuide.topics) {
                SizingTopicCard(topic = topic)
            }

            // Key source article (Sheldon Brown)
            val article = SizingBasicsGuide.sourceArticle
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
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
                            tint = MaterialTheme.colorScheme.primary,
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
                    Text(
                        text = article.url,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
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

            // Optional App Info card (version, active model, license, privacy)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "App Info",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    AppInfoRow("Version", BuildConfig.VERSION_NAME)
                    AppInfoRow("Reading model", activeModelLabel)
                    AppInfoRow("License", "MIT License (Open Source)")
                    AppInfoRow("Privacy", "100% offline · No internet permission")
                    if (onOpenAdvancedEngine != null) {
                        TextButton(
                            onClick = onOpenAdvancedEngine,
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text(
                                text = "Advanced reader settings",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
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
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "How the Parts Fit Together (Cross-Section)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                val cx = size.width / 2f
                val tireColor = Color(0xFFD9F95B)
                val tubeColor = Color(0xFF7FD4FF)
                val rimColor = Color(0xFFC5B3FF)
                val forkColor = Color(0xFFFFB74D)

                // Fork / frame blades on left and right
                val forkHalfGap = size.width * 0.28f
                val forkTop = size.height * 0.08f
                val forkBottom = size.height * 0.88f
                drawLine(forkColor, Offset(cx - forkHalfGap, forkTop), Offset(cx - forkHalfGap, forkBottom), strokeWidth = 10f, cap = StrokeCap.Round)
                drawLine(forkColor, Offset(cx + forkHalfGap, forkTop), Offset(cx + forkHalfGap, forkBottom), strokeWidth = 10f, cap = StrokeCap.Round)
                drawLine(forkColor, Offset(cx - forkHalfGap, forkTop), Offset(cx + forkHalfGap, forkTop), strokeWidth = 10f, cap = StrokeCap.Round)

                // Tire casing (outer rounded arc)
                val tireW = size.width * 0.34f
                val tireH = size.height * 0.56f
                drawArc(
                    color = tireColor,
                    startAngle = 155f,
                    sweepAngle = 230f,
                    useCenter = false,
                    topLeft = Offset(cx - tireW / 2f, size.height * 0.22f),
                    size = Size(tireW, tireH),
                    style = Stroke(width = 11f, cap = StrokeCap.Round)
                )

                // Inner tube inside tire
                val tubeW = tireW * 0.72f
                val tubeH = tireH * 0.72f
                drawOval(
                    color = tubeColor,
                    topLeft = Offset(cx - tubeW / 2f, size.height * 0.30f),
                    size = Size(tubeW, tubeH),
                    style = Stroke(width = 5f)
                )

                // Metal rim U-channel (inner bead width)
                val rimHalf = size.width * 0.11f
                val rimTop = size.height * 0.66f
                val rimBot = size.height * 0.90f
                drawLine(rimColor, Offset(cx - rimHalf, rimTop), Offset(cx - rimHalf, rimBot), strokeWidth = 8f, cap = StrokeCap.Round)
                drawLine(rimColor, Offset(cx + rimHalf, rimTop), Offset(cx + rimHalf, rimBot), strokeWidth = 8f, cap = StrokeCap.Round)
                drawLine(rimColor, Offset(cx - rimHalf, rimBot), Offset(cx + rimHalf, rimBot), strokeWidth = 8f, cap = StrokeCap.Round)

                // Inner rim width measurement line
                drawLine(rimColor.copy(alpha = 0.75f), Offset(cx - rimHalf + 10f, rimTop + 10f), Offset(cx + rimHalf - 10f, rimTop + 10f), strokeWidth = 3f)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LegendDot("Tire width", Color(0xFFD9F95B))
                LegendDot("Inner tube", Color(0xFF7FD4FF))
                LegendDot("Rim inner width", Color(0xFFC5B3FF))
                LegendDot("Fork/frame", Color(0xFFFFB74D))
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Canvas(modifier = Modifier.size(8.dp)) { drawCircle(color = color) }
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SizingTopicCard(topic: SizingGuideTopic) {
    val cardColor = when (topic.category) {
        GuideCategory.TIRE -> PartKind.TIRE.cardTint
        GuideCategory.INNER_TUBE -> PartKind.INNER_TUBE.cardTint
        GuideCategory.WHEEL_RIM -> PartKind.WHEEL_RIM.cardTint
        GuideCategory.FRAME_CLEARANCE -> Color(0xFF2B2316)
    }
    val textColor = when (topic.category) {
        GuideCategory.TIRE -> PartKind.TIRE.contentColor
        GuideCategory.INNER_TUBE -> PartKind.INNER_TUBE.contentColor
        GuideCategory.WHEEL_RIM -> PartKind.WHEEL_RIM.contentColor
        GuideCategory.FRAME_CLEARANCE -> Color(0xFFFFE0B2)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = cardColor),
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
                        color = Color(0xFF4A3414),
                        contentColor = Color(0xFFFFE0B2)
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
                color = Color.White
            )
            Text(
                text = topic.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = textColor
            )
            topic.points.forEach { point ->
                Text(
                    text = "• $point",
                    style = MaterialTheme.typography.bodySmall,
                    color = textColor.copy(alpha = 0.88f)
                )
            }
        }
    }
}
