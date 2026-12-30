package dev.sidewall.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.sidewall.core.TubeBuyingGuideBuilder

/**
 * Side-by-side visual diagram comparing Standard, Deep, and Very Tall bicycle rims
 * and how far a Presta valve stem must poke past the rim for a pump to clamp on.
 *
 * When [onSelectTier] is provided, each card is selectable so riders can tap the picture
 * that matches their rim to pick their Presta stem length.
 */
@Composable
fun RimDepthComparisonRow(
    modifier: Modifier = Modifier,
    selectedTier: dev.sidewall.core.RimDepthTier? = null,
    onSelectTier: ((dev.sidewall.core.RimDepthTier) -> Unit)? = null
) {
    val tiers = dev.sidewall.core.RimDepthTier.entries
    val rimFractions = listOf(0.24f, 0.44f, 0.64f)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tiers.forEachIndexed { index, tier ->
            val rimFraction = rimFractions.getOrElse(index) { 0.35f }
            val isSelected = selectedTier == tier
            val isHighlighted = if (selectedTier != null) isSelected else index == 0
            val borderColor = when {
                isSelected -> MaterialTheme.colorScheme.primary
                onSelectTier == null && index == 0 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
            val bgColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f)
            } else {
                MaterialTheme.colorScheme.surface
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(bgColor)
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = borderColor,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .then(
                        if (onSelectTier != null) {
                            Modifier.selectable(
                                selected = isSelected,
                                role = androidx.compose.ui.semantics.Role.RadioButton,
                                onClick = { onSelectTier(tier) }
                            )
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = 6.dp, vertical = 10.dp)
            ) {
                if (isSelected) {
                    androidx.compose.material3.Icon(
                        imageVector = androidx.compose.material.icons.Icons.Rounded.CheckCircle,
                        contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(16.dp)
                    )
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                RimDepthDiagram(
                    rimDepthFraction = rimFraction,
                    description = "${tier.displayName}: ${tier.rimHeightLabel}, needs ${tier.recommendedStemLabel}"
                )
                Text(
                    text = tier.displayName,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = tier.rimHeightLabel,
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isHighlighted) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    Text(
                        text = tier.recommendedStemLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        color = if (isHighlighted) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = tier.typicalBikes,
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                }
            }
        }
    }
}

@Composable
private fun RimDepthDiagram(
    rimDepthFraction: Float,
    description: String
) {
    val tireColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
    val rimFill = MaterialTheme.colorScheme.secondaryContainer
    val rimStroke = MaterialTheme.colorScheme.onSurfaceVariant
    val stemColor = MaterialTheme.colorScheme.primary
    val brassTip = Color(0xFFD4A017)
    val measureColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)

    Canvas(
        modifier = Modifier
            .size(width = 78.dp, height = 112.dp)
            .semantics { contentDescription = description }
    ) {
        val cx = size.width * 0.46f
        val tireTop = size.height * 0.04f
        val tireRadius = size.width * 0.24f
        val rimTop = tireTop + tireRadius * 1.45f
        val rimHeight = size.height * rimDepthFraction
        val rimBottom = (rimTop + rimHeight).coerceAtMost(size.height * 0.78f)
        val rimHalfTop = tireRadius * 0.92f
        val rimHalfBottom = tireRadius * 0.50f

        // Tire cross-section arch sitting on top of the rim
        drawOval(
            color = tireColor,
            topLeft = Offset(cx - tireRadius, tireTop),
            size = Size(tireRadius * 2f, tireRadius * 1.85f)
        )
        // Hollow inner tire cavity
        drawOval(
            color = Color(0xFF64748B).copy(alpha = 0.25f),
            topLeft = Offset(cx - tireRadius * 0.62f, tireTop + tireRadius * 0.35f),
            size = Size(tireRadius * 1.24f, tireRadius * 1.15f)
        )

        // Rim cross-section profile (trapezoid / deep V shape)
        val rimPath = Path().apply {
            moveTo(cx - rimHalfTop, rimTop)
            lineTo(cx + rimHalfTop, rimTop)
            lineTo(cx + rimHalfBottom, rimBottom)
            lineTo(cx - rimHalfBottom, rimBottom)
            close()
        }
        drawPath(path = rimPath, color = rimFill)
        drawPath(path = rimPath, color = rimStroke, style = Stroke(width = 2.2f))

        // Rim height indicator bracket on the right side
        val measureX = cx + rimHalfTop + size.width * 0.14f
        drawLine(
            color = measureColor,
            start = Offset(measureX, rimTop),
            end = Offset(measureX, rimBottom),
            strokeWidth = 2.2f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = measureColor,
            start = Offset(measureX - 4f, rimTop),
            end = Offset(measureX + 4f, rimTop),
            strokeWidth = 2.2f
        )
        drawLine(
            color = measureColor,
            start = Offset(measureX - 4f, rimBottom),
            end = Offset(measureX + 4f, rimBottom),
            strokeWidth = 2.2f
        )

        // Presta valve stem exiting past the bottom of the rim (always pokes out enough for a pump)
        val stemWidth = size.width * 0.085f
        val exposedLen = size.height * 0.17f
        val stemEnd = (rimBottom + exposedLen).coerceAtMost(size.height * 0.94f)
        drawRoundRect(
            color = stemColor,
            topLeft = Offset(cx - stemWidth / 2f, rimBottom - 1f),
            size = Size(stemWidth, stemEnd - rimBottom),
            cornerRadius = CornerRadius(3f, 3f)
        )
        // Brass Presta locknut tip at bottom of stem
        drawRoundRect(
            color = brassTip,
            topLeft = Offset(cx - stemWidth * 0.42f, stemEnd - 1f),
            size = Size(stemWidth * 0.84f, size.height * 0.055f),
            cornerRadius = CornerRadius(2f, 2f)
        )
    }
}

/**
 * Bottom sheet showing visual rim-depth comparison so riders can pick the right Presta stem length.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RimDepthGuideSheet(onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Rim Depth & Stem Length",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Taller rims hide more of the valve stem inside the rim. Match your rim's height below so the valve pokes out far enough for your pump.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            RimDepthComparisonRow()

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Rule of thumb: pick a Presta valve stem at least 15–20 mm longer than your rim's height so your pump head can clamp on cleanly. Most everyday bikes use a standard rim (40–48 mm stem).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(12.dp)
                )
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
