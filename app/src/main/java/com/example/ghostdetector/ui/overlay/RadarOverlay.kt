package com.example.ghostdetector.ui.overlay

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ghostdetector.domain.RadarBlip
import com.example.ghostdetector.model.GhostRarity
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Radar overlay dengan warna blip berdasarkan rarity:
 * Hijau = Common, Biru = Rare, Merah = Legendary
 * Dots bersifat pasif (mengikuti arah kamera, tidak gerak sendiri).
 */
@Composable
fun RadarOverlay(
    modifier: Modifier = Modifier,
    ghostBlips: List<RadarBlip> = emptyList()
) {
    val radarGreen = Color(0xFF00FF41)
    val radarGreenDim = Color(0x3300FF41)
    val radarGreenFaded = Color(0x4400FF41)
    val radarBg = Color(0xE5070D0D.toInt())

    // Rarity colors
    val colorCommon = Color(0xFF00E676)
    val colorRare = Color(0xFF2979FF)
    val colorLegendary = Color(0xFFFF1744.toInt())
    val foundGray = Color(0xFF3A3A3A)

    val infiniteTransition = rememberInfiniteTransition(label = "radar")

    // Sweep line rotation
    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(3500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep"
    )

    // Subtle pulse for legendary blips
    val legendaryPulse by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "legendaryPulse"
    )

    Box(
        modifier = modifier
            .size(200.dp)
            .clip(CircleShape)
            .background(radarBg),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(188.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = min(size.width, size.height) / 2f

            // Background fill gradient
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF0D1A0D), Color(0xFF050D05)),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )

            // Concentric rings — 3 rings, clearly visible
            for (i in 1..3) {
                val ringRadius = radius * i / 3f
                drawCircle(
                    color = radarGreenDim,
                    radius = ringRadius,
                    center = center,
                    style = Stroke(width = 1.5f)
                )
            }

            // Cross hairs
            drawLine(
                color = radarGreenDim,
                start = Offset(center.x, center.y - radius),
                end = Offset(center.x, center.y + radius),
                strokeWidth = 1f
            )
            drawLine(
                color = radarGreenDim,
                start = Offset(center.x - radius, center.y),
                end = Offset(center.x + radius, center.y),
                strokeWidth = 1f
            )

            // Sweep trail (fading arc behind sweep line)
            drawArc(
                brush = Brush.sweepGradient(
                    0f to Color.Transparent,
                    0.75f to Color.Transparent,
                    1f to radarGreenFaded,
                    center = center
                ),
                startAngle = sweepAngle - 90f - 60f,
                sweepAngle = 60f,
                useCenter = true,
                size = Size(radius * 2, radius * 2),
                topLeft = Offset(center.x - radius, center.y - radius)
            )

            // Sweep line
            val sweepRad = sweepAngle * PI.toFloat() / 180f
            val sweepEnd = Offset(
                center.x + radius * sin(sweepRad),
                center.y - radius * cos(sweepRad)
            )
            drawLine(
                color = radarGreen,
                start = center,
                end = sweepEnd,
                strokeWidth = 2.5f,
                cap = StrokeCap.Round
            )

            // Ghost blips — color by rarity
            for (blip in ghostBlips) {
                val rawDist = sqrt(blip.relX * blip.relX + blip.relZ * blip.relZ)
                val clampFactor = if (rawDist > 0.88f) 0.88f / rawDist else 1f

                val bx = center.x + blip.relX * clampFactor * radius
                val by = center.y - blip.relZ * clampFactor * radius

                if (blip.isFound) {
                    // Found ghost — gray dot
                    drawCircle(color = foundGray, radius = 4f, center = Offset(bx, by))
                } else {
                    val blipColor = when (blip.rarity) {
                        GhostRarity.COMMON -> colorCommon
                        GhostRarity.RARE -> colorRare
                        GhostRarity.LEGENDARY -> colorLegendary
                    }

                    val isLegendary = blip.rarity == GhostRarity.LEGENDARY
                    val blipSize = if (isLegendary) 7f else 5.5f

                    // Outer glow
                    drawCircle(
                        color = blipColor.copy(alpha = if (isLegendary) 0.25f * legendaryPulse else 0.2f),
                        radius = blipSize + 7f,
                        center = Offset(bx, by)
                    )
                    // Inner glow
                    drawCircle(
                        color = blipColor.copy(alpha = if (isLegendary) 0.5f * legendaryPulse else 0.4f),
                        radius = blipSize + 3f,
                        center = Offset(bx, by)
                    )
                    // Core dot
                    drawCircle(
                        color = blipColor,
                        radius = blipSize,
                        center = Offset(bx, by)
                    )
                    // Bright center
                    drawCircle(
                        color = Color.White.copy(alpha = 0.7f),
                        radius = blipSize * 0.35f,
                        center = Offset(bx, by)
                    )
                }
            }

            // Center dot (user position)
            drawCircle(
                color = Color.White,
                radius = 5f,
                center = center
            )
            drawCircle(
                color = radarGreen,
                radius = 3f,
                center = center
            )

            // Outer ring border
            drawCircle(
                color = radarGreen,
                radius = radius,
                center = center,
                style = Stroke(width = 2.5f)
            )
        }

        // "N" label at top for orientation
        Text(
            text = "U",
            color = Color(0xFF00FF41),
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}
