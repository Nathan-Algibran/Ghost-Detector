package com.example.ghostdetector.ui.battle

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import coil.compose.AsyncImage
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ghostdetector.domain.BattleLogEntry
import com.example.ghostdetector.domain.BattleManager
import com.example.ghostdetector.domain.BattleResult
import com.example.ghostdetector.model.CapturedGhost
import com.example.ghostdetector.model.GhostRarity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.max

/**
 * Pokemon-style battle arena screen.
 * Turn-based combat with attack animations, HP bars, and battle log.
 */
@Composable
fun BattleScreen(
    battleManager: BattleManager,
    onBattleEnd: (won: Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val logScrollState = rememberLazyListState()

    // Battle state tracking
    var playerHpDisplay by remember { mutableStateOf(battleManager.playerHpMap.toMap()) }
    var enemyHpDisplay by remember { mutableStateOf(battleManager.enemyHpMap.toMap()) }
    var activePlayerIdx by remember { mutableStateOf(battleManager.activePlayerIndex) }
    var activeEnemyIdx by remember { mutableStateOf(battleManager.activeEnemyIndex) }
    var battleResult by remember { mutableStateOf(battleManager.battleResult) }
    val logEntries = remember { mutableStateListOf<BattleLogEntry>() }
    var isAnimating by remember { mutableStateOf(false) }
    var showResultOverlay by remember { mutableStateOf(false) }

    // Attack flash animations
    val playerFlash = remember { Animatable(0f) }
    val enemyFlash = remember { Animatable(0f) }
    val enemyShakeX = remember { Animatable(0f) }
    val playerShakeX = remember { Animatable(0f) }
    val enemyScale = remember { Animatable(1f) }
    val playerScale = remember { Animatable(1f) }

    // Ghost float animations
    val infiniteTransition = rememberInfiniteTransition(label = "battle")
    val playerFloat by infiniteTransition.animateFloat(
        initialValue = -8f, targetValue = 8f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Reverse),
        label = "playerFloat"
    )
    val enemyFloat by infiniteTransition.animateFloat(
        initialValue = 8f, targetValue = -8f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse),
        label = "enemyFloat"
    )

    // Initialize log
    LaunchedEffect(Unit) {
        logEntries.addAll(battleManager.battleLog)
    }

    fun syncState() {
        playerHpDisplay = battleManager.playerHpMap.toMap()
        enemyHpDisplay = battleManager.enemyHpMap.toMap()
        activePlayerIdx = battleManager.activePlayerIndex
        activeEnemyIdx = battleManager.activeEnemyIndex
        battleResult = battleManager.battleResult
    }

    suspend fun animateAttack(isPlayerAttacking: Boolean, newLogs: List<BattleLogEntry>) {
        isAnimating = true
        if (isPlayerAttacking) {
            // Player attacks: enemy flashes and shakes violently
            enemyFlash.animateTo(1f, animationSpec = tween(100))
            repeat(4) {
                enemyShakeX.animateTo(25f, animationSpec = tween(50))
                enemyShakeX.animateTo(-25f, animationSpec = tween(50))
            }
            enemyShakeX.animateTo(0f, animationSpec = tween(50))
            enemyFlash.animateTo(0f, animationSpec = tween(200))
            
            // Defeat animation if enemy dies
            if ((battleManager.enemyHpMap[battleManager.activeEnemyIndex] ?: 0) == 0) {
                delay(300)
                repeat(5) {
                    enemyShakeX.animateTo(15f, animationSpec = tween(40))
                    enemyShakeX.animateTo(-15f, animationSpec = tween(40))
                }
                enemyShakeX.animateTo(0f, animationSpec = tween(40))
                enemyScale.animateTo(0f, animationSpec = tween(600, easing = FastOutSlowInEasing))
                delay(500)
                enemyScale.snapTo(1f) // Reset for next enemy
            }

        } else {
            // Enemy attacks: player flashes and shakes violently
            playerFlash.animateTo(1f, animationSpec = tween(100))
            repeat(4) {
                playerShakeX.animateTo(25f, animationSpec = tween(50))
                playerShakeX.animateTo(-25f, animationSpec = tween(50))
            }
            playerShakeX.animateTo(0f, animationSpec = tween(50))
            playerFlash.animateTo(0f, animationSpec = tween(200))
            
            // Defeat animation if player dies
            if ((battleManager.playerHpMap[battleManager.activePlayerIndex] ?: 0) == 0) {
                delay(300)
                playerScale.animateTo(0f, animationSpec = tween(600, easing = FastOutSlowInEasing))
                delay(500)
                playerScale.snapTo(1f)
            }
        }
        syncState()
        logEntries.addAll(newLogs)
        delay(100)
        logScrollState.animateScrollToItem(max(0, logEntries.size - 1))
        isAnimating = false

        if (battleManager.battleResult != BattleResult.ONGOING) {
            delay(800)
            showResultOverlay = true
        }
    }

    val playerGhost = battleManager.playerTeam.getOrNull(activePlayerIdx)
    val enemyGhost = battleManager.enemyTeam.getOrNull(activeEnemyIdx)

    val currentLevel = battleManager.levels.getOrNull(battleManager.currentLevelIndex)
    val bgResId = currentLevel?.let {
        context.resources.getIdentifier(it.backgroundResName, "drawable", context.packageName)
    } ?: 0

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Dynamic background
        if (bgResId != 0) {
            Image(
                painter = painterResource(id = bgResId),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.4f) // Dimmed so UI is visible
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF04000C), Color(0xFF07030F), Color(0xFF04000C))
                        )
                    )
            )
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Top: Enemy ghost area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.38f)
                    .background(Color(0x22FF1744.toInt()))
            ) {
                enemyGhost?.let { ghost ->
                    val resId = context.resources.getIdentifier(
                        ghost.ghostType.resourceName, "drawable", context.packageName
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .offset(y = enemyFloat.dp, x = enemyShakeX.value.dp)
                            .scale(enemyScale.value)
                            .alpha(1f - enemyFlash.value * 0.6f)
                            .size(160.dp)
                    ) {
                        if (resId != 0) {
                            AsyncImage(
                                model = resId,
                                contentDescription = ghost.ghostType.displayName,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                // Enemy HP bar (top-right)
                enemyGhost?.let { ghost ->
                    val hp = enemyHpDisplay[activeEnemyIdx] ?: 0
                    val maxHp = ghost.hp
                    GhostBattleCard(
                        ghost = ghost,
                        currentHp = hp,
                        maxHp = maxHp,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                            .fillMaxWidth(0.55f)
                    )
                }
            }

            // Middle: Battle log
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.22f)
                    .background(Color(0xDD040408.toInt()))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                LazyColumn(
                    state = logScrollState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    items(logEntries.takeLast(8)) { entry ->
                        Text(
                            text = entry.message,
                            color = if (entry.isPlayer) Color(0xFF00E676) else Color(0xFFFF5252),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            // Bottom-right: Player ghost
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.22f)
                    .background(Color(0x2200E676.toInt()))
            ) {
                // Player ghost image
                playerGhost?.let { ghost ->
                    val resId = context.resources.getIdentifier(
                        ghost.ghostType.resourceName, "drawable", context.packageName
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .offset(y = playerFloat.dp, x = playerShakeX.value.dp)
                            .scale(playerScale.value)
                            .alpha(1f - playerFlash.value * 0.6f)
                            .size(130.dp)
                            .padding(end = 24.dp)
                    ) {
                        if (resId != 0) {
                            AsyncImage(
                                model = resId,
                                contentDescription = ghost.ghostType.displayName,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                // Player HP bar (bottom-right)
                playerGhost?.let { ghost ->
                    val hp = playerHpDisplay[activePlayerIdx] ?: 0
                    val maxHp = ghost.hp
                    GhostBattleCard(
                        ghost = ghost,
                        currentHp = hp,
                        maxHp = maxHp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp)
                            .fillMaxWidth(0.55f)
                    )
                }
            }

            // Move buttons
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.18f)
                    .background(Color(0xEE040408.toInt()))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MoveButton(
                        label = "SERANG",
                        subLabel = "1x damage",
                        color = Color(0xFF2979FF),
                        enabled = !isAnimating && battleResult == BattleResult.ONGOING,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            scope.launch {
                                val logs = battleManager.playerAttack()
                                animateAttack(true, logs)
                            }
                        }
                    )
                    MoveButton(
                        label = "SERANG KUAT",
                        subLabel = "1.5x damage",
                        color = Color(0xFFFF5722.toInt()),
                        enabled = !isAnimating && battleResult == BattleResult.ONGOING,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            scope.launch {
                                val logs = battleManager.playerHeavyAttack()
                                animateAttack(true, logs)
                            }
                        }
                    )
                    MoveButton(
                        label = "GANTI",
                        subLabel = "Hantu lain",
                        color = Color(0xFF7B1FA2),
                        enabled = !isAnimating && battleResult == BattleResult.ONGOING,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            scope.launch {
                                val logs = battleManager.playerSwitchGhost()
                                animateAttack(false, logs)
                            }
                        }
                    )
                }
            }
        }

        // Result overlay
        if (showResultOverlay) {
            val won = battleResult == BattleResult.PLAYER_WON
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xEE000000.toInt())),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF07070F))
                        .padding(36.dp)
                ) {
                    Text(
                        text = if (won) "KEMENANGAN!" else "KEKALAHAN!",
                        color = if (won) Color(0xFF00E676) else Color(0xFFFF1744.toInt()),
                        fontSize = 28.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (won) "Level berikutnya telah terbuka!" else "Coba lagi dengan tim yang berbeda",
                        color = Color(0xFF666666),
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = { onBattleEnd(won) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (won) Color(0xFF00E676) else Color(0xFFFF1744.toInt()),
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = if (won) "LANJUT" else "KEMBALI",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            letterSpacing = 2.sp,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GhostBattleCard(
    ghost: CapturedGhost,
    currentHp: Int,
    maxHp: Int,
    modifier: Modifier = Modifier
) {
    val rarityColor = Color(ghost.ghostType.rarity.rarityColor)
    val hpFraction = (currentHp.toFloat() / maxHp).coerceIn(0f, 1f)
    val hpColor = when {
        hpFraction > 0.5f -> Color(0xFF00E676)
        hpFraction > 0.25f -> Color(0xFFFFAB00)
        else -> Color(0xFFFF1744.toInt())
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xCC07070F.toInt()))
            .padding(10.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = ghost.ghostType.displayName,
                    color = rarityColor,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(rarityColor.copy(alpha = 0.15f))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = ghost.ghostType.rarity.displayName,
                        color = rarityColor,
                        fontSize = 7.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
            Spacer(modifier = Modifier.height(5.dp))
            // HP label
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "HP",
                    color = Color(0xFF444444),
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "$currentHp / $maxHp",
                    color = hpColor,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            // HP bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF1A1A2A))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(hpFraction)
                        .height(6.dp)
                        .background(hpColor, RoundedCornerShape(3.dp))
                )
            }
        }
    }
}

@Composable
private fun MoveButton(
    label: String,
    subLabel: String,
    color: Color,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxSize(),
        colors = ButtonDefaults.buttonColors(
            containerColor = color.copy(alpha = 0.2f),
            disabledContainerColor = color.copy(alpha = 0.06f),
            contentColor = color,
            disabledContentColor = color.copy(alpha = 0.3f)
        ),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(6.dp),
        border = BorderStroke(1.dp, color.copy(alpha = if (enabled) 0.5f else 0.15f))
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 0.5.sp,
                textAlign = TextAlign.Center
            )
            Text(
                text = subLabel,
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
                textAlign = TextAlign.Center,
                color = color.copy(alpha = 0.6f)
            )
        }
    }
}
