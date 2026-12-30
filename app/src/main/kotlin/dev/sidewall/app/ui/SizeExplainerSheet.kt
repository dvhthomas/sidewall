package dev.sidewall.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp

/**
 * Tappable plain-language "Size" label (e.g. `Size 55-622`) that opens a brief,
 * picture-backed explanation of the universal two-number standard (ETRTO)
 * without cluttering the screen with jargon.
 */
@Composable
fun TappableSizeLabel(
    sizeCode: String,
    onExplainSize: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onExplainSize)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "Size",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            textDecoration = TextDecoration.Underline
        )
        Text(
            text = sizeCode,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
            contentDescription = "What does this size number mean?",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(15.dp)
        )
    }
}

/**
 * Brief, illustrated bottom sheet explaining the two-number universal tire size (ETRTO)
 * and why Sidewall uses it even when a tire prints French or inch labels like 700x35C or 29x2.15".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SizeExplainerSheet(
    exampleCode: String? = null,
    onOpenFullGuide: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val parts = exampleCode?.split('-', '–')?.takeIf { it.size == 2 }
    val widthText = parts?.get(0)?.trim() ?: "37"
    val rimText = parts?.get(1)?.trim() ?: "622"

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "What does \"$widthText-$rimText\" mean?",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            // Crisp visual diagram showing width vs rim diameter
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    TwoNumberSizeDiagram(
                        modifier = Modifier.size(width = 96.dp, height = 96.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column {
                            Text(
                                text = "$widthText mm — Tire width",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "How wide the tire is across.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column {
                            Text(
                                text = "$rimText mm — Rim diameter",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Must match your wheel exactly.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Text(
                text = "This universal two-number size (called ETRTO) is printed on almost every tire and tube box. Even if your tire says 700×${widthText}C or 28\" or 29\", this number is the one that never lies.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (onOpenFullGuide != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = {
                            onDismiss()
                            onOpenFullGuide()
                        }
                    ) {
                        Text("More sizing basics")
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else {
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun TwoNumberSizeDiagram(modifier: Modifier = Modifier) {
    val rimColor = MaterialTheme.colorScheme.onSurface
    val widthColor = MaterialTheme.colorScheme.primary
    val tireFill = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)

    Canvas(
        modifier = modifier.semantics {
            contentDescription = "Diagram showing tire width across the top and rim diameter across the wheel"
        }
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outerR = size.minDimension * 0.44f
        val innerR = size.minDimension * 0.30f

        // Tire ring
        drawCircle(color = tireFill, radius = outerR, center = Offset(cx, cy))
        drawCircle(color = rimColor, radius = outerR, center = Offset(cx, cy), style = Stroke(width = 3.5f))
        // Rim circle
        drawCircle(color = rimColor, radius = innerR, center = Offset(cx, cy), style = Stroke(width = 2.5f))

        // Rim diameter arrow across the center
        drawLine(
            color = rimColor,
            start = Offset(cx - innerR + 4f, cy),
            end = Offset(cx + innerR - 4f, cy),
            strokeWidth = 2.5f,
            cap = StrokeCap.Round
        )

        // Tire width highlight bar on top of the tire ring
        drawLine(
            color = widthColor,
            start = Offset(cx, cy - outerR),
            end = Offset(cx, cy - innerR),
            strokeWidth = 5f,
            cap = StrokeCap.Round
        )
        drawRect(
            color = widthColor.copy(alpha = 0.25f),
            topLeft = Offset(cx - 10f, cy - outerR),
            size = Size(20f, outerR - innerR)
        )
    }
}
