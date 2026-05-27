package com.example.ghostdetector.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ghostdetector.domain.GhostAudioManager
import com.example.ghostdetector.domain.GhostManager
import com.example.ghostdetector.model.GhostType
import com.example.ghostdetector.ui.ar.ARSceneLayer
import com.example.ghostdetector.ui.overlay.JumpscareOverlay
import com.example.ghostdetector.ui.overlay.RadarOverlay
import com.example.ghostdetector.ui.overlay.StatusOverlay
import com.google.ar.core.Pose

/**
 * Root composable for the Ghost Detector AR experience.
 * Layers: AR Camera → Status HUD → Radar → Jumpscare overlay → Completion screen.
 */
@Composable
fun GhostDetectorApp() {
    val context = LocalContext.current

    val ghostManager = remember { GhostManager() }
    val audioManager = remember { GhostAudioManager(context) }

    var isTracking by remember { mutableStateOf(false) }
    var jumpscareGhost by remember { mutableStateOf<GhostType?>(null) }
    var foundCount by remember { mutableIntStateOf(0) }
    var totalCount by remember { mutableIntStateOf(0) }
    var radarPositions by remember {
        mutableStateOf<List<Triple<Float, Float, Boolean>>>(emptyList())
    }
    var showCompletion by remember { mutableStateOf(false) }

    // Cleanup audio on dispose
    DisposableEffect(Unit) {
        onDispose {
            audioManager.release()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Layer 1: AR Camera Scene (full screen)
        ARSceneLayer(
            ghostManager = ghostManager,
            onGhostDetected = { ghost ->
                ghostManager.markGhostFound(ghost.id)
                foundCount = ghostManager.foundCount
                jumpscareGhost = ghost.ghostType
                audioManager.playJumpscare()

                if (ghostManager.allFound) {
                    showCompletion = true
                }
            },
            onTrackingStateChanged = { tracking ->
                isTracking = tracking
                if (tracking) {
                    audioManager.startAmbient()
                } else {
                    audioManager.stopAmbient()
                }
            },
            onCameraPoseUpdated = { pose: Pose ->
                totalCount = ghostManager.totalCount
                foundCount = ghostManager.foundCount
                radarPositions = ghostManager.getRadarPositions(pose)
            }
        )

        // Layer 2: Status HUD (top)
        StatusOverlay(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .systemBarsPadding(),
            foundCount = foundCount,
            totalCount = totalCount,
            isTracking = isTracking
        )

        // Layer 3: Radar (bottom-left)
        RadarOverlay(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
                .systemBarsPadding(),
            ghostPositions = radarPositions
        )

        // Layer 4: Jumpscare overlay (full screen, on top of everything)
        AnimatedVisibility(
            visible = jumpscareGhost != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            jumpscareGhost?.let { ghost ->
                JumpscareOverlay(
                    ghostType = ghost,
                    onDismiss = {
                        jumpscareGhost = null
                    }
                )
            }
        }

        // Layer 5: Completion screen
        AnimatedVisibility(
            visible = showCompletion && jumpscareGhost == null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            CompletionOverlay(
                onReset = {
                    ghostManager.reset()
                    foundCount = 0
                    totalCount = 0
                    radarPositions = emptyList()
                    showCompletion = false
                }
            )
        }
    }
}

/**
 * Completion overlay shown when all ghosts are found.
 */
@Composable
private fun CompletionOverlay(onReset: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "☠",
                fontSize = 72.sp
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "ALL ENTITIES\nCAPTURED",
                color = Color(0xFFFF1744.toInt()),
                fontSize = 32.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                letterSpacing = 3.sp,
                lineHeight = 40.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Area secured. No further anomalies detected.",
                color = Color(0xFF00FF41),
                fontSize = 14.sp,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(32.dp))
            Button(
                onClick = onReset,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFF1744.toInt()),
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "▶ SCAN AGAIN",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    letterSpacing = 2.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
        }
    }
}
