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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
 * Status overlay with ghost counter, EMF meter, and navigation buttons.
 * No emoji — clean horror aesthetic.
 */
@Composable
fun StatusOverlay(
    modifier: Modifier = Modifier,
    foundCount: Int,
    totalCount: Int,
    isTracking: Boolean,
    onGhostFightClick: () -> Unit = {},
    onCollectionClick: () -> Unit = {}
) {
    val emfGreen = Color(0xFF00FF41)
    val dangerRed = Color(0xFFFF1744.toInt())
    val bgColor = Color(0xDD070D07.toInt())
    val rareBg = Color(0xDD07070D.toInt())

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
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Left: Ghost counter + EMF
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bgColor)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "ENTITAS",
                        color = emfGreen.copy(alpha = 0.6f),
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )
                    Text(
                        text = "$foundCount / $totalCount",
                        color = if (foundCount == totalCount && totalCount > 0) dangerRed else emfGreen,
                        fontSize = 22.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "EMF",
                        color = emfColor.copy(alpha = 0.6f),
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .width(90.dp)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    ) {
                        LinearProgressIndicator(
                            progress = { emfLevel },
                            modifier = Modifier.width(90.dp).height(6.dp),
                            color = emfColor,
                            trackColor = Color(0xFF1A1A1A)
                        )
                    }
                    Text(
                        text = "${"%.1f".format(emfLevel * 5f)} mG",
                        color = emfColor,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Right: Action buttons
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.End
            ) {
                Button(
                    onClick = onGhostFightClick,
                    modifier = Modifier.size(width = 120.dp, height = 40.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xCCFF1744.toInt()),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                ) {
                    Text(
                        text = "GHOST FIGHT",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.5.sp
                    )
                }

                Button(
                    onClick = onCollectionClick,
                    modifier = Modifier.size(width = 120.dp, height = 36.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = rareBg,
                        contentColor = Color(0xFF2979FF)
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                ) {
                    Text(
                        text = "KOLEKSI",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp
                    )
                }
            }
        }

        // Tracking status warning
        if (!isTracking) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "KALIBRASI SENSOR...",
                color = Color(0xFFFFAB00),
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0x88000000.toInt()))
                    .padding(6.dp)
            )
        }
    }
}
