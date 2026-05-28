package com.example.ghostdetector.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ghostdetector.domain.BattleManager
import com.example.ghostdetector.domain.CollectionManager
import com.example.ghostdetector.domain.GhostAudioManager
import com.example.ghostdetector.domain.GhostManager
import com.example.ghostdetector.domain.RadarBlip
import com.example.ghostdetector.model.CapturedGhost
import com.example.ghostdetector.model.Ghost
import com.example.ghostdetector.ui.ar.ARSceneLayer
import com.example.ghostdetector.ui.battle.BattleScreen
import com.example.ghostdetector.ui.battle.GhostFightScreen
import com.example.ghostdetector.ui.battle.TeamSelectionScreen
import com.example.ghostdetector.ui.capture.CaptureScreen
import com.example.ghostdetector.ui.collection.CollectionScreen
import com.example.ghostdetector.ui.overlay.JumpscareOverlay
import com.example.ghostdetector.ui.overlay.RadarOverlay
import com.example.ghostdetector.ui.overlay.StatusOverlay
import com.google.ar.core.Pose

/** Navigation destinations */
enum class AppScreen {
    AR_MODE,
    COLLECTION,
    GHOST_FIGHT,
    TEAM_SELECTION,
    BATTLE
}

/**
 * Root composable for the Ghost Detector AR experience.
 * Manages full navigation stack and all game states.
 */
@Composable
fun GhostDetectorApp() {
    val context = LocalContext.current

    val ghostManager = remember { GhostManager() }
    val audioManager = remember { GhostAudioManager(context) }
    val battleManager = remember { BattleManager() }

    // Navigation state
    var currentScreen by remember { mutableStateOf(AppScreen.AR_MODE) }
    var selectedLevelIndex by remember { mutableIntStateOf(0) }

    // AR state
    var isTracking by remember { mutableStateOf(false) }
    var foundCount by remember { mutableIntStateOf(0) }
    var totalCount by remember { mutableIntStateOf(0) }
    var radarBlips by remember { mutableStateOf<List<RadarBlip>>(emptyList()) }
    var showCompletion by remember { mutableStateOf(false) }

    // Encounter / capture state
    var encounterGhost by remember { mutableStateOf<Ghost?>(null) }
    var captureGhost by remember { mutableStateOf<Ghost?>(null) }

    DisposableEffect(Unit) {
        onDispose { audioManager.release() }
    }

    // ── BATTLE SCREENS ──────────────────────────────────────────────
    if (currentScreen == AppScreen.BATTLE) {
        BattleScreen(
            battleManager = battleManager,
            onBattleEnd = { won ->
                currentScreen = AppScreen.GHOST_FIGHT
            }
        )
        return
    }

    if (currentScreen == AppScreen.TEAM_SELECTION) {
        val level = battleManager.levels.getOrNull(selectedLevelIndex)
        TeamSelectionScreen(
            availableGhosts = CollectionManager.getForBattle(),
            levelName = level?.levelName ?: "Level ${selectedLevelIndex + 1}",
            onTeamReady = { team ->
                battleManager.startBattle(selectedLevelIndex, team)
                currentScreen = AppScreen.BATTLE
            },
            onBack = { currentScreen = AppScreen.GHOST_FIGHT }
        )
        return
    }

    if (currentScreen == AppScreen.GHOST_FIGHT) {
        GhostFightScreen(
            battleManager = battleManager,
            onLevelSelected = { idx ->
                selectedLevelIndex = idx
                currentScreen = AppScreen.TEAM_SELECTION
            },
            onBack = { currentScreen = AppScreen.AR_MODE }
        )
        return
    }

    if (currentScreen == AppScreen.COLLECTION) {
        CollectionScreen(
            capturedGhosts = CollectionManager.captured,
            onBack = { currentScreen = AppScreen.AR_MODE }
        )
        return
    }

    // ── CAPTURE SCREEN (over AR) ─────────────────────────────────────
    captureGhost?.let { ghost ->
        CaptureScreen(
            ghost = ghost,
            onCaptured = {
                ghostManager.markGhostCaptured(ghost.id)
                foundCount = ghostManager.foundCount
                captureGhost = null

                if (ghostManager.allFound) showCompletion = true
            },
            onEscaped = {
                ghostManager.markGhostFound(ghost.id)
                foundCount = ghostManager.foundCount
                captureGhost = null
            }
        )
        return
    }

    // ── AR MODE (main screen) ────────────────────────────────────────
    Box(modifier = Modifier.fillMaxSize()) {

        // Layer 1: AR Camera
        ARSceneLayer(
            ghostManager = ghostManager,
            onGhostDetected = { ghost ->
                // Don't re-trigger if encounter/capture already active
                if (encounterGhost == null && captureGhost == null) {
                    encounterGhost = ghost
                    audioManager.playJumpscare()
                    foundCount = ghostManager.foundCount
                }
            },
            onTrackingStateChanged = { tracking ->
                isTracking = tracking
                if (tracking) audioManager.startAmbient()
                else audioManager.stopAmbient()
            },
            onCameraPoseUpdated = { pose: Pose ->
                totalCount = ghostManager.totalCount
                foundCount = ghostManager.foundCount
                radarBlips = ghostManager.getRadarPositions(pose)
            }
        )

        // Layer 2: Status HUD (top)
        StatusOverlay(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .systemBarsPadding(),
            foundCount = foundCount,
            totalCount = totalCount,
            isTracking = isTracking,
            onGhostFightClick = { currentScreen = AppScreen.GHOST_FIGHT },
            onCollectionClick = { currentScreen = AppScreen.COLLECTION }
        )

        // Layer 3: Radar (bottom-left)
        RadarOverlay(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, bottom = 24.dp)
                .systemBarsPadding(),
            ghostBlips = radarBlips
        )

        // Layer 4: Ghost encounter jumpscare
        AnimatedVisibility(
            visible = encounterGhost != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            encounterGhost?.let { ghost ->
                JumpscareOverlay(
                    ghost = ghost,
                    onReadyToCapture = {
                        captureGhost = ghost
                        encounterGhost = null
                    }
                )
            }
        }

        // Layer 5: Completion screen
        AnimatedVisibility(
            visible = showCompletion && encounterGhost == null && captureGhost == null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            CompletionOverlay(
                capturedCount = ghostManager.capturedCount,
                totalCount = ghostManager.totalCount,
                onReset = {
                    ghostManager.reset()
                    foundCount = 0
                    totalCount = 0
                    radarBlips = emptyList()
                    showCompletion = false
                }
            )
        }
    }
}

/**
 * Completion overlay shown when all ghosts are processed.
 */
@Composable
private fun CompletionOverlay(
    capturedCount: Int,
    totalCount: Int,
    onReset: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xF0000000.toInt()), Color(0xF5050010.toInt()))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(32.dp)
        ) {
            Text(
                text = "AREA BERSIH",
                color = Color(0xFFFF1744.toInt()),
                fontSize = 30.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                letterSpacing = 4.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Semua entitas telah ditangani",
                color = Color(0xFF00FF41),
                fontSize = 14.sp,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(20.dp))

            // Capture stats
            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$capturedCount",
                        color = Color(0xFF00E676),
                        fontSize = 36.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "DITANGKAP",
                        color = Color(0xFF444444),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.sp
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$totalCount",
                        color = Color(0xFF888888),
                        fontSize = 36.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "TOTAL",
                        color = Color(0xFF444444),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
            Button(
                onClick = onReset,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFF1744.toInt()),
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = "SCAN ULANG",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    letterSpacing = 2.sp,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                )
            }
        }
    }
}
