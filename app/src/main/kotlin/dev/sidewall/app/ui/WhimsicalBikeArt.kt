package dev.sidewall.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Playful, warm bike-shop accent colors picked smartly from a bike's name
 * (e.g., "Green public townie" -> Emerald) or deterministically from its ID.
 */
internal data class BikeAccentTheme(
    val container: Color,
    val ink: Color,
    val stripe: Color
)

@Composable
internal fun rememberBikeAccent(bikeName: String, bikeId: String = bikeName): BikeAccentTheme {
    val dark = isSystemInDarkTheme()
    val lower = bikeName.lowercase()
    val presets = if (dark) {
        listOf(
            BikeAccentTheme(Color(0xFF153D2C), Color(0xFF8CE8BE), Color(0xFF47C790)), // Meadow emerald
            BikeAccentTheme(Color(0xFF173552), Color(0xFF9CD4FF), Color(0xFF4DA6F0)), // Sky touring blue
            BikeAccentTheme(Color(0xFF4A2518), Color(0xFFFFB599), Color(0xFFE87A54)), // Sunset coral
            BikeAccentTheme(Color(0xFF473411), Color(0xFFFFDC8F), Color(0xFFE8B23C)), // Marigold honey
            BikeAccentTheme(Color(0xFF39234A), Color(0xFFE0B8FF), Color(0xFFB57AE8)), // Berry plum
            BikeAccentTheme(Color(0xFF123B40), Color(0xFF8EE3EB), Color(0xFF3EB8C4))  // Coastal teal
        )
    } else {
        listOf(
            BikeAccentTheme(Color(0xFFD6F3E5), Color(0xFF11593A), Color(0xFF1B8A5A)), // Meadow emerald
            BikeAccentTheme(Color(0xFFD9EEFF), Color(0xFF144E82), Color(0xFF2B7AC2)), // Sky touring blue
            BikeAccentTheme(Color(0xFFFFE5DB), Color(0xFF9A3213), Color(0xFFD95D39)), // Sunset coral
            BikeAccentTheme(Color(0xFFFFF0C9), Color(0xFF804B06), Color(0xFFE09F24)), // Marigold honey
            BikeAccentTheme(Color(0xFFF1E2FF), Color(0xFF5D2785), Color(0xFF8E4EC6)), // Berry plum
            BikeAccentTheme(Color(0xFFD6F4F7), Color(0xFF0E5660), Color(0xFF1F93A1))  // Coastal teal
        )
    }

    val index = when {
        listOf("green", "mint", "olive", "forest", "sage", "emerald").any { it in lower } -> 0
        listOf("blue", "navy", "sky", "cobalt", "denim").any { it in lower } -> 1
        listOf("red", "coral", "orange", "rust", "crimson", "terracotta").any { it in lower } -> 2
        listOf("yellow", "gold", "honey", "mustard", "sun").any { it in lower } -> 3
        listOf("purple", "plum", "violet", "pink", "lavender", "berry").any { it in lower } -> 4
        listOf("teal", "turquoise", "aqua", "cyan").any { it in lower } -> 5
        else -> abs((bikeId.ifBlank { bikeName }).hashCode()) % presets.size
    }
    return presets[index]
}

@Composable
internal fun BikeAvatarMedallion(
    bikeName: String,
    modifier: Modifier = Modifier,
    bikeId: String = bikeName,
    size: Dp = 38.dp
) {
    val accent = rememberBikeAccent(bikeName, bikeId)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(accent.container),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.DirectionsBike,
            contentDescription = null,
            tint = accent.ink,
            modifier = Modifier.size(size * 0.56f)
        )
    }
}

/**
 * Crisp colorful top accent ribbon for featured bike-shop cards.
 */
@Composable
internal fun CardAccentRibbon(
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(5.dp)
            .background(color)
    )
}

/**
 * Charming illustrated townie/cruiser bicycle rolling along a sunlit dotted road
 * with gently spinning spoked wheels, warm sun, and front basket.
 */
@Composable
internal fun WhimsicalCruiserIllustration(
    modifier: Modifier = Modifier
) {
    val dark = isSystemInDarkTheme()
    val backdropColor = if (dark) Color(0xFF1A2822) else Color(0xFFFFF4DC)
    val sunColor = if (dark) Color(0xFFE8B23C).copy(alpha = 0.30f) else Color(0xFFFFD670)
    val cloudColor = if (dark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.85f)
    val roadColor = if (dark) Color(0xFF6B8579) else Color(0xFFC5B496)
    val tireColor = if (dark) Color(0xFFE2EBE6) else Color(0xFF222926)
    val rimColor = if (dark) Color(0xFF7CE0B2) else Color(0xFF1B8A5A)
    val frameColor = if (dark) Color(0xFFFF9B7A) else Color(0xFFD95D39)
    val saddleColor = if (dark) Color(0xFFE8B23C) else Color(0xFF8A4B08)
    val basketColor = if (dark) Color(0xFFD4A754) else Color(0xFFC68A2E)

    val transition = rememberInfiniteTransition(label = "bikeWheelSpin")
    val spinDeg by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wheelAngle"
    )

    Box(
        modifier = modifier
            .size(width = 220.dp, height = 128.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(backdropColor)
            .semantics { contentDescription = "Illustrated bicycle rolling along a sunny road" },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(width = 220.dp, height = 128.dp)) {
            val w = size.width
            val h = size.height

            // Warm sun in upper right
            drawCircle(
                color = sunColor,
                radius = h * 0.17f,
                center = Offset(w * 0.80f, h * 0.24f)
            )
            // Soft puffy clouds
            drawRoundRect(
                color = cloudColor,
                topLeft = Offset(w * 0.11f, h * 0.15f),
                size = Size(w * 0.22f, h * 0.11f),
                cornerRadius = CornerRadius(20f, 20f)
            )
            drawRoundRect(
                color = cloudColor,
                topLeft = Offset(w * 0.16f, h * 0.10f),
                size = Size(w * 0.13f, h * 0.10f),
                cornerRadius = CornerRadius(20f, 20f)
            )

            // Dotted road line
            val roadY = h * 0.84f
            drawLine(
                color = roadColor,
                start = Offset(w * 0.08f, roadY),
                end = Offset(w * 0.92f, roadY),
                strokeWidth = 3.5f,
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
            )

            // Wheel geometry
            val wheelR = h * 0.21f
            val rearCenter = Offset(w * 0.30f, roadY - wheelR - 2f)
            val frontCenter = Offset(w * 0.69f, roadY - wheelR - 2f)

            // Draw both spoked wheels
            listOf(rearCenter, frontCenter).forEach { center ->
                // Spokes
                for (i in 0 until 8) {
                    val angle = (spinDeg + i * 45f) * (PI / 180.0)
                    val end = Offset(
                        x = center.x + (wheelR * 0.82f * cos(angle)).toFloat(),
                        y = center.y + (wheelR * 0.82f * sin(angle)).toFloat()
                    )
                    drawLine(
                        color = rimColor.copy(alpha = 0.55f),
                        start = center,
                        end = end,
                        strokeWidth = 2f
                    )
                }
                // Inner rim ring
                drawCircle(
                    color = rimColor,
                    radius = wheelR * 0.84f,
                    center = center,
                    style = Stroke(width = 3f)
                )
                // Outer rubber tire
                drawCircle(
                    color = tireColor,
                    radius = wheelR,
                    center = center,
                    style = Stroke(width = 5.5f)
                )
                // Hub
                drawCircle(
                    color = frameColor,
                    radius = 4.5f,
                    center = center
                )
            }

            // Bicycle frame points
            val crank = Offset(w * 0.47f, rearCenter.y + wheelR * 0.10f)
            val seatCluster = Offset(w * 0.42f, rearCenter.y - wheelR * 0.92f)
            val headTop = Offset(w * 0.62f, rearCenter.y - wheelR * 1.02f)

            val frameStroke = Stroke(width = 5.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val framePath = Path().apply {
                // Rear triangle
                moveTo(rearCenter.x, rearCenter.y)
                lineTo(seatCluster.x, seatCluster.y)
                lineTo(crank.x, crank.y)
                close()
                // Top & down tube
                moveTo(seatCluster.x, seatCluster.y)
                lineTo(headTop.x, headTop.y)
                lineTo(crank.x, crank.y)
                // Front fork
                moveTo(headTop.x, headTop.y)
                lineTo(frontCenter.x, frontCenter.y)
            }
            drawPath(path = framePath, color = frameColor, style = frameStroke)

            // Seatpost + cozy leather saddle
            val seatTop = Offset(seatCluster.x - w * 0.015f, seatCluster.y - h * 0.10f)
            drawLine(
                color = tireColor,
                start = seatCluster,
                end = seatTop,
                strokeWidth = 4f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = saddleColor,
                start = Offset(seatTop.x - w * 0.045f, seatTop.y),
                end = Offset(seatTop.x + w * 0.045f, seatTop.y),
                strokeWidth = 7f,
                cap = StrokeCap.Round
            )

            // Cruiser stem & swept-back handlebar
            val barTop = Offset(headTop.x - w * 0.01f, headTop.y - h * 0.11f)
            drawLine(
                color = tireColor,
                start = headTop,
                end = barTop,
                strokeWidth = 4f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = saddleColor,
                start = barTop,
                end = Offset(barTop.x - w * 0.055f, barTop.y + h * 0.03f),
                strokeWidth = 6f,
                cap = StrokeCap.Round
            )

            // Cute front woven basket
            drawRoundRect(
                color = basketColor,
                topLeft = Offset(headTop.x + w * 0.02f, headTop.y - h * 0.07f),
                size = Size(w * 0.10f, h * 0.14f),
                cornerRadius = CornerRadius(6f, 6f),
                style = Stroke(width = 3.5f)
            )
            drawLine(
                color = basketColor.copy(alpha = 0.7f),
                start = Offset(headTop.x + w * 0.02f, headTop.y),
                end = Offset(headTop.x + w * 0.12f, headTop.y),
                strokeWidth = 2.5f
            )

            // Chainring at crank
            drawCircle(
                color = tireColor,
                radius = 7f,
                center = crank,
                style = Stroke(width = 3f)
            )

            // Playful little breeze streaks behind the bike
            drawLine(
                color = rimColor.copy(alpha = 0.45f),
                start = Offset(w * 0.08f, rearCenter.y - wheelR * 0.55f),
                end = Offset(w * 0.17f, rearCenter.y - wheelR * 0.55f),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = rimColor.copy(alpha = 0.30f),
                start = Offset(w * 0.11f, rearCenter.y - wheelR * 0.20f),
                end = Offset(w * 0.18f, rearCenter.y - wheelR * 0.20f),
                strokeWidth = 2.5f,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Subtle decorative spoked-wheel watermark for the corner of the Shop Ticket box.
 */
@Composable
internal fun SubtleWheelWatermark(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(64.dp)) {
        val c = Offset(size.width * 0.65f, size.height * 0.65f)
        val r = size.minDimension * 0.55f
        for (i in 0 until 8) {
            val angle = i * 45.0 * (PI / 180.0)
            drawLine(
                color = tint,
                start = c,
                end = Offset(c.x + (r * cos(angle)).toFloat(), c.y + (r * sin(angle)).toFloat()),
                strokeWidth = 2f
            )
        }
        drawCircle(color = tint, radius = r, center = c, style = Stroke(width = 4f))
        drawCircle(color = tint, radius = r * 0.18f, center = c)
    }
}
