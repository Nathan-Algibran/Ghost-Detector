package com.example.ghostdetector.ui.overlay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import coil.compose.AsyncImage
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ghostdetector.model.Ghost
import com.example.ghostdetector.model.GhostRarity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Full-screen ghost encounter overlay.
 * Triggers capture mode after showing the ghost.
 * Ghost image animates with floating, scale-in, and screen shake.
 */
@Composable
fun JumpscareOverlay(
    ghost: Ghost,
    onReadyToCapture: () -> Unit
) {
    val context = LocalContext.current
    val resId = remember(ghost.ghostType) {
        context.resources.getIdentifier(ghost.ghostType.resourceName, "drawable", context.packageName)
    }

    val rarityColor = when (ghost.rarity) {
        GhostRarity.COMMON -> Color(0xFF00E676)
        GhostRarity.RARE -> Color(0xFF2979FF)
        GhostRarity.LEGENDARY -> Color(0xFFFF1744.toInt())
    }

    val scale = remember { Animatable(0f) }
    val alpha = remember { Animatable(0f) }
    val flashAlpha = remember { Animatable(1f) }
    var shakeX by remember { mutableFloatStateOf(0f) }
    var shakeY by remember { mutableFloatStateOf(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "jumpscare")
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.3f, targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(400), RepeatMode.Reverse),
        label = "glow"
    )

    LaunchedEffect(ghost) {
        launch {
            scale.animateTo(1.3f, animationSpec = tween(180, easing = FastOutSlowInEasing))
            scale.animateTo(1.0f, animationSpec = tween(140, easing = FastOutSlowInEasing))
        }
        launch { alpha.animateTo(1f, animationSpec = tween(100)) }
        launch {
            delay(40)
            flashAlpha.animateTo(0f, animationSpec = tween(280, easing = LinearEasing))
        }
        launch {
            val intensity = if (ghost.rarity == GhostRarity.LEGENDARY) 28f else 18f
            repeat(20) {
                shakeX = (Random.nextFloat() - 0.5f) * intensity
                shakeY = (Random.nextFloat() - 0.5f) * intensity
                delay(22)
            }
            shakeX = 0f; shakeY = 0f
        }

        delay(1800)
        alpha.animateTo(0f, animationSpec = tween(250))
        onReadyToCapture()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .offset { IntOffset(shakeX.toInt(), shakeY.toInt()) }
            .alpha(alpha.value),
        contentAlignment = Alignment.Center
    ) {
        // Dark overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.5f), Color.Black.copy(alpha = 0.88f))
                    )
                )
        )

        // Rarity glow behind ghost
        Box(
            modifier = Modifier
                .fillMaxSize(0.85f)
                .background(
                    Brush.radialGradient(
                        colors = listOf(rarityColor.copy(alpha = glowPulse * 0.35f), Color.Transparent)
                    )
                )
        )

        // Ghost image
        if (resId != 0) {
            AsyncImage(
                model = resId,
                contentDescription = ghost.ghostType.displayName,
                modifier = Modifier
                    .fillMaxSize(0.8f)
                    .scale(scale.value),
                contentScale = ContentScale.Fit
            )
        }

        // Ghost info at bottom
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 100.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xCC040408.toInt()))
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = ghost.ghostType.displayName.uppercase(),
                color = rarityColor,
                fontSize = 26.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = ghost.rarity.displayName.uppercase() + " ENTITY",
                color = rarityColor.copy(alpha = 0.6f),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 2.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "BERSIAP MENANGKAP...",
                color = Color(0xFF555555),
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.sp
            )
        }

        // White flash
        Box(
            modifier = Modifier
                .fillMaxSize()
                .alpha(flashAlpha.value)
                .background(Color.White)
        )
    }
}
