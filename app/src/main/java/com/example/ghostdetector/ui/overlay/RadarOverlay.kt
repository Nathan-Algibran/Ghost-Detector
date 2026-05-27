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
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Horror-themed radar overlay showing ghost positions relative to camera.
 * Features a rotating sweep line, concentric rings, and pulsing ghost blips.
 */
@Composable
fun RadarOverlay(
    modifier: Modifier = Modifier,
    ghostPositions: List<Triple<Float, Float, Boolean>> = emptyList()
) {
    val radarGreen = Color(0xFF00FF41)
    val radarGreenDim = Color(0xFF003B0F)
    val radarGreenFaded = Color(0x6600FF41)
    val radarBg = Color(0xCC0A0A0A.toInt())
    val ghostRed = Color(0xFFFF1744.toInt())
    val foundGray = Color(0xFF555555)

    val infiniteTransition = rememberInfiniteTransition(label = "radar")
    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep"
    )

    val blipPulse by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "blipPulse"
    )

    Box(
        modifier = modifier
            .size(160.dp)
            .clip(CircleShape)
            .background(radarBg),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(150.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = min(size.width, size.height) / 2f

            // Concentric rings
            for (i in 1..3) {
                val ringRadius = radius * i / 3f
                drawCircle(
                    color = radarGreenDim,
                    radius = ringRadius,
                    center = center,
                    style = Stroke(width = 1f)
                )
            }

            // Cross hairs
            drawLine(
                color = radarGreenDim,
                start = Offset(center.x, center.y - radius),
                end = Offset(center.x, center.y + radius),
                strokeWidth = 0.5f
            )
            drawLine(
                color = radarGreenDim,
                start = Offset(center.x - radius, center.y),
                end = Offset(center.x + radius, center.y),
                strokeWidth = 0.5f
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
                strokeWidth = 2f,
                cap = StrokeCap.Round
            )

            // Sweep trail (fading gradient arc)
            val trailSweepAngle = 45f
            drawArc(
                brush = Brush.sweepGradient(
                    0f to Color.Transparent,
                    0.8f to Color.Transparent,
                    1f to radarGreenFaded,
                    center = center
                ),
                startAngle = sweepAngle - 90f - trailSweepAngle,
                sweepAngle = trailSweepAngle,
                useCenter = true,
                size = Size(radius * 2, radius * 2),
                topLeft = Offset(center.x - radius, center.y - radius)
            )

            // Center dot (user position)
            drawCircle(
                color = radarGreen,
                radius = 4f,
                center = center
            )

            // Ghost blips
            for ((relX, relZ, isFound) in ghostPositions) {
                val rawDist = sqrt(relX * relX + relZ * relZ)
                val clampFactor = if (rawDist > 0.9f) 0.9f / rawDist else 1f

                val bx = center.x + relX * clampFactor * radius
                val by = center.y - relZ * clampFactor * radius

                val blipColor = if (isFound) foundGray else ghostRed
                val blipSize = if (isFound) 4f else 4f + 3f * blipPulse

                drawCircle(
                    color = blipColor,
                    radius = blipSize,
                    center = Offset(bx, by)
                )

                // Glow effect for active ghosts
                if (!isFound) {
                    drawCircle(
                        color = blipColor.copy(alpha = 0.3f * blipPulse),
                        radius = blipSize + 6f,
                        center = Offset(bx, by)
                    )
                }
            }

            // Outer ring border
            drawCircle(
                color = radarGreen,
                radius = radius,
                center = center,
                style = Stroke(width = 2f)
            )
        }
    }
}
