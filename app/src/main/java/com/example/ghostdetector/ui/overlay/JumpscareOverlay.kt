package com.example.ghostdetector.ui.overlay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ghostdetector.model.GhostType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Full-screen jumpscare overlay with dramatic animation effects:
 * - White flash at start
 * - Scale-in (0 → 1.3 → 1.0)
 * - Screen shake via random offset
 * - Auto-dismiss after 2 seconds
 */
@Composable
fun JumpscareOverlay(
    ghostType: GhostType,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val drawableId = remember(ghostType) {
        context.resources.getIdentifier(
            ghostType.drawableResName,
            "drawable",
            context.packageName
        )
    }

    val scale = remember { Animatable(0f) }
    val alpha = remember { Animatable(0f) }
    val flashAlpha = remember { Animatable(1f) }
    var shakeX by remember { mutableFloatStateOf(0f) }
    var shakeY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(ghostType) {
        // Scale: 0 → 1.3 → 1.0
        launch {
            scale.animateTo(
                targetValue = 1.3f,
                animationSpec = tween(200, easing = FastOutSlowInEasing)
            )
            scale.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(150, easing = FastOutSlowInEasing)
            )
        }
        // Fade in
        launch {
            alpha.animateTo(1f, animationSpec = tween(100))
        }
        // White flash fade out
        launch {
            delay(50)
            flashAlpha.animateTo(0f, animationSpec = tween(300, easing = LinearEasing))
        }
        // Screen shake for 500ms
        launch {
            val shakeIntensity = 20f
            repeat(25) {
                shakeX = (Random.nextFloat() - 0.5f) * shakeIntensity
                shakeY = (Random.nextFloat() - 0.5f) * shakeIntensity
                delay(20)
            }
            shakeX = 0f
            shakeY = 0f
        }

        // Auto dismiss after 2 seconds
        delay(2000)
        alpha.animateTo(0f, animationSpec = tween(300))
        onDismiss()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .offset { IntOffset(shakeX.toInt(), shakeY.toInt()) }
            .alpha(alpha.value),
        contentAlignment = Alignment.Center
    ) {
        // Dark overlay background
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.7f))
        )

        // Ghost image
        if (drawableId != 0) {
            Image(
                painter = painterResource(id = drawableId),
                contentDescription = "Ghost: ${ghostType.displayName}",
                modifier = Modifier
                    .fillMaxSize(0.85f)
                    .scale(scale.value),
                contentScale = ContentScale.Fit
            )
        }

        // Ghost name label
        Text(
            text = ghostType.displayName.uppercase(),
            color = Color(0xFFFF1744.toInt()),
            fontSize = 28.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 80.dp)
        )

        // White flash layer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .alpha(flashAlpha.value)
                .background(Color.White)
        )
    }
}
