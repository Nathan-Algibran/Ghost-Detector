package com.example.ghostdetector.ui.capture

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ghostdetector.model.Ghost
import com.example.ghostdetector.model.GhostRarity
import com.example.ghostdetector.model.GhostType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class CapturePhase {
    ENCOUNTER,
    THROWING,
    CATCHING,
    SUCCESS,
    ESCAPED
}

/**
 * Pokemon Go-style capture encounter screen.
 * Drag ghost ball upward to throw. 5 attempts maximum.
 */
@Composable
fun CaptureScreen(
    ghost: Ghost,
    onCaptured: () -> Unit,
    onEscaped: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val resId = remember(ghost.ghostType) {
        context.resources.getIdentifier(ghost.ghostType.resourceName, "drawable", context.packageName)
    }

    val bgResId = remember(ghost.ghostType) {
        val bgName = when (ghost.ghostType) {
            GhostType.POCONG, GhostType.ALIEN_LINGKAR_BARAT -> "bg_hutan_terbengkalai"
            GhostType.KUNTILANAK, GhostType.VAMPIRE_NUSA_INDAH -> "bg_desa_malam"
            GhostType.GENDERUWO, GhostType.BLOODLINE_LEMPUING -> "bg_kuburan_tua"
            GhostType.SUNDEL_BOLONG, GhostType.GENDERUWO_LINGKAR_BARAT -> "bg_pabrik_mati"
            GhostType.HANTU_RIMBA, GhostType.HANTU_RIMBA_AWAKENED -> "bg_rimba_terlarang"
        }
        context.resources.getIdentifier(bgName, "drawable", context.packageName)
    }

    val rarityColor = when (ghost.rarity) {
        GhostRarity.COMMON -> Color(0xFF00E676)
        GhostRarity.RARE -> Color(0xFF2979FF)
        GhostRarity.LEGENDARY -> Color(0xFFFF1744.toInt())
    }

    val ballTopColor = when (ghost.rarity) {
        GhostRarity.COMMON -> Color(0xFF0D2E1A)
        GhostRarity.RARE -> Color(0xFF0D1530)
        GhostRarity.LEGENDARY -> Color(0xFF2E0A0A)
    }

    var phase by remember { mutableStateOf(CapturePhase.ENCOUNTER) }
    var throwsLeft by remember { mutableIntStateOf(5) }
    var ballDragY by remember { mutableFloatStateOf(0f) }

    // Animations
    val infiniteTransition = rememberInfiniteTransition(label = "capture")
    val ghostFloat by infiniteTransition.animateFloat(
        initialValue = -14f, targetValue = 14f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Reverse),
        label = "float"
    )
    val ghostPulse by infiniteTransition.animateFloat(
        initialValue = 0.88f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
        label = "pulse"
    )
    val ballSpinInfinite by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing), RepeatMode.Restart),
        label = "spin"
    )

    val ballFlyY = remember { Animatable(0f) }
    val ballAlpha = remember { Animatable(1f) }
    val ghostShakeX = remember { Animatable(0f) }
    val ghostScale = remember { Animatable(1f) }
    val ghostAlpha = remember { Animatable(1f) }
    val resultAlpha = remember { Animatable(0f) }

    fun throwBall() {
        if (phase != CapturePhase.ENCOUNTER || throwsLeft <= 0) return
        throwsLeft--
        val caught = Random.nextFloat() < ghost.rarity.catchRate

        scope.launch {
            phase = CapturePhase.THROWING
            ballFlyY.snapTo(0f)
            ballAlpha.snapTo(1f)

            // Ball flies up
            ballFlyY.animateTo(-900f, animationSpec = tween(550, easing = FastOutSlowInEasing))

            // Catching phase — shake ghost
            phase = CapturePhase.CATCHING
            repeat(4) {
                ghostShakeX.animateTo(20f, animationSpec = tween(70))
                ghostShakeX.animateTo(-20f, animationSpec = tween(70))
            }
            ghostShakeX.animateTo(0f, animationSpec = tween(70))
            delay(200)

            if (caught) {
                phase = CapturePhase.SUCCESS
                // Ghost absorbed into ball
                launch { ghostScale.animateTo(0f, animationSpec = tween(450, easing = FastOutSlowInEasing)) }
                launch { ghostAlpha.animateTo(0f, animationSpec = tween(400)) }
                resultAlpha.animateTo(1f, animationSpec = tween(300))
                delay(1200)
                onCaptured()
            } else {
                // Ball returns
                launch { ballAlpha.animateTo(0f, animationSpec = tween(150)) }
                delay(150)
                ballFlyY.snapTo(0f)
                ballAlpha.animateTo(1f, animationSpec = tween(300))

                if (throwsLeft == 0) {
                    phase = CapturePhase.ESCAPED
                    resultAlpha.animateTo(1f, animationSpec = tween(300))
                    delay(1500)
                    onEscaped()
                } else {
                    phase = CapturePhase.ENCOUNTER
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF04040A),
                        Color(0xFF07070F),
                        Color(0xFF040408)
                    )
                )
            )
    ) {
        // Background image
        if (bgResId != 0) {
            Image(
                painter = painterResource(id = bgResId),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.5f) // Dimmed slightly
            )
        }

        // Atmosphere overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            repeat(4) { i ->
                drawCircle(
                    color = rarityColor.copy(alpha = 0.04f - i * 0.008f),
                    radius = size.width * (0.25f + i * 0.18f),
                    center = Offset(size.width / 2f, size.height * 0.38f)
                )
            }
        }

        // Ghost rarity glow
        Box(
            modifier = Modifier
                .size(300.dp)
                .align(Alignment.Center)
                .offset(y = (-50).dp)
                .background(
                    Brush.radialGradient(listOf(rarityColor.copy(alpha = 0.1f), Color.Transparent)),
                    CircleShape
                )
        )

        // Top Header for Back Button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(16.dp)
        ) {
            Button(
                onClick = onEscaped,
                modifier = Modifier.align(Alignment.TopStart),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0x33FFFFFF), contentColor = Color.White
                ),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("< KEMBALI", fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Ghost image
        if (resId != 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = ((-50).dp + ghostFloat.dp), x = ghostShakeX.value.dp)
                    .scale(ghostScale.value)
                    .alpha(ghostAlpha.value * ghostPulse)
                    .size(270.dp)
            ) {
                AsyncImage(
                    model = resId,
                    contentDescription = ghost.ghostType.displayName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Info panel — top
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 56.dp, start = 16.dp, end = 16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xCC04040A.toInt()))
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = ghost.ghostType.displayName.uppercase(),
                color = rarityColor,
                fontSize = 24.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(rarityColor.copy(alpha = 0.18f))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = ghost.rarity.displayName.uppercase(),
                        color = rarityColor,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )
                }
                // HP indicator
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0x22FFFFFF))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "HP: ${ghost.rarity.baseHp}",
                        color = Color(0xFFAAAAAA),
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = ghost.ghostType.description,
                color = Color(0xFF666666),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.Center,
                lineHeight = 16.sp
            )
        }

        // Result overlay
        if (phase == CapturePhase.SUCCESS || phase == CapturePhase.ESCAPED) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .alpha(resultAlpha.value)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xEE040408.toInt()))
                    .padding(horizontal = 36.dp, vertical = 24.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (phase == CapturePhase.SUCCESS) "TERTANGKAP!" else "GAGAL MENANGKAP",
                        color = if (phase == CapturePhase.SUCCESS) rarityColor else Color(0xFFFF5722.toInt()),
                        fontSize = 26.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                        textAlign = TextAlign.Center
                    )
                    if (phase == CapturePhase.SUCCESS) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${ghost.ghostType.displayName} masuk koleksi",
                            color = Color(0xFF888888),
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Bottom: Ghost Ball throw area
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Throw counter
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(5) { i ->
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(
                                if (i < throwsLeft) rarityColor else Color(0xFF2A2A2A)
                            )
                    )
                }
                Spacer(modifier = Modifier.size(4.dp))
                Text(
                    text = "$throwsLeft tersisa",
                    color = when {
                        throwsLeft <= 1 -> Color(0xFFFF5722.toInt())
                        throwsLeft <= 2 -> Color(0xFFFFAB00)
                        else -> Color(0xFF666666)
                    },
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }

            if (phase == CapturePhase.ENCOUNTER) {
                Text(
                    text = "Geser ke atas untuk melempar Ghost Ball",
                    color = Color(0xFF444444),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Ghost Ball
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .offset {
                        IntOffset(
                            0,
                            if (phase == CapturePhase.ENCOUNTER) ballDragY.toInt()
                            else ballFlyY.value.toInt()
                        )
                    }
                    .alpha(if (phase == CapturePhase.SUCCESS || phase == CapturePhase.ESCAPED) 0f else ballAlpha.value)
                    .pointerInput(phase) {
                        if (phase != CapturePhase.ENCOUNTER) return@pointerInput
                        var startY = 0f
                        detectDragGestures(
                            onDragStart = { startY = it.y },
                            onDrag = { change, _ ->
                                val delta = change.position.y - startY
                                ballDragY = delta.coerceIn(-250f, 30f)
                            },
                            onDragEnd = {
                                if (ballDragY < -80f) {
                                    ballDragY = 0f
                                    throwBall()
                                } else {
                                    ballDragY = 0f
                                }
                            },
                            onDragCancel = { ballDragY = 0f }
                        )
                    }
            ) {
                GhostBallView(
                    topHalfColor = ballTopColor,
                    accentColor = rarityColor,
                    spinAngle = when (phase) {
                        CapturePhase.THROWING, CapturePhase.CATCHING -> ballSpinInfinite
                        else -> 0f
                    }
                )
            }
        }
    }
}

/**
 * Ghost Ball visual — custom drawn, horror pokeball aesthetic.
 */
@Composable
fun GhostBallView(
    topHalfColor: Color,
    accentColor: Color,
    spinAngle: Float = 0f
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension / 2f

        rotate(spinAngle, c) {
            // Outer glow
            drawCircle(color = accentColor.copy(alpha = 0.3f), radius = r + 8f, center = c)

            // Top half
            drawArc(
                brush = Brush.radialGradient(
                    listOf(topHalfColor.copy(alpha = 1.4f), topHalfColor),
                    center = Offset(c.x, c.y - r * 0.3f),
                    radius = r * 1.2f
                ),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true
            )

            // Bottom half
            drawArc(
                color = Color(0xFF0C0C12),
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = true
            )

            // Swirl highlight on top
            drawArc(
                color = accentColor.copy(alpha = 0.2f),
                startAngle = 210f,
                sweepAngle = 60f,
                useCenter = false,
                topLeft = Offset(c.x - r * 0.55f, c.y - r * 0.75f),
                size = androidx.compose.ui.geometry.Size(r * 1.1f, r * 1.1f),
                style = Stroke(width = 5f)
            )

            // Center line
            drawLine(accentColor, Offset(c.x - r, c.y), Offset(c.x + r, c.y), strokeWidth = 3f)

            // Center button outer
            drawCircle(Color(0xFF0C0C12), r * 0.24f, c)
            drawCircle(accentColor, r * 0.24f, c, style = Stroke(width = 2.5f))

            // Center button inner glow
            drawCircle(accentColor.copy(alpha = 0.5f), r * 0.12f, c)
            drawCircle(Color.White.copy(alpha = 0.3f), r * 0.06f, c)

            // Outer ring
            drawCircle(accentColor, r - 1.5f, c, style = Stroke(width = 2.5f))
        }
    }
}
