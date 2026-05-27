package com.example.ghostdetector.ui.overlay

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Status overlay showing ghost counter and fake EMF meter.
 * Horror-themed with monospace fonts and eerie colors.
 */
@Composable
fun StatusOverlay(
    modifier: Modifier = Modifier,
    foundCount: Int,
    totalCount: Int,
    isTracking: Boolean
) {
    val emfGreen = Color(0xFF00FF41)
    val dangerRed = Color(0xFFFF1744.toInt())
    val bgColor = Color(0xAA0A0A0A.toInt())

    val infiniteTransition = rememberInfiniteTransition(label = "emf")
    val emfFlicker by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "emfFlicker"
    )

    val emfLevel = (0.2f + 0.5f * sin(emfFlicker * 3.14f * 2f) +
            Random.nextFloat() * 0.15f).coerceIn(0f, 1f)
    val emfColor = if (emfLevel > 0.7f) dangerRed else emfGreen

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(bgColor)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Ghost counter
            Column {
                Text(
                    text = "◈ ENTITIES",
                    color = emfGreen.copy(alpha = 0.7f),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
                Text(
                    text = "$foundCount / $totalCount",
                    color = if (foundCount == totalCount && totalCount > 0) dangerRed else emfGreen,
                    fontSize = 24.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }

            // EMF Meter
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "EMF LEVEL",
                    color = emfColor.copy(alpha = 0.7f),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .width(120.dp)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                ) {
                    LinearProgressIndicator(
                        progress = { emfLevel },
                        modifier = Modifier
                            .width(120.dp)
                            .height(8.dp),
                        color = emfColor,
                        trackColor = Color(0xFF1A1A1A),
                    )
                }
                Text(
                    text = "${"%.1f".format(emfLevel * 5f)} mG",
                    color = emfColor,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        // Tracking status warning
        if (!isTracking) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "⚠ CALIBRATING SENSORS...",
                color = Color(0xFFFFAB00),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0x88000000.toInt()))
                    .padding(8.dp)
            )
        }
    }
}
