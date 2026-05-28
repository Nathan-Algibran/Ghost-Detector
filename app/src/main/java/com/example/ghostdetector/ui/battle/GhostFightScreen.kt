package com.example.ghostdetector.ui.battle

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ghostdetector.domain.BattleManager
import com.example.ghostdetector.model.BattleLevel

/**
 * Ghost Fight level selection screen.
 * Shows 5 levels with locked/unlocked/completed states.
 */
@Composable
fun GhostFightScreen(
    battleManager: BattleManager,
    onLevelSelected: (Int) -> Unit,
    onBack: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "fight")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse),
        label = "glow"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A0004), Color(0xFF0C0008), Color(0xFF06000A))
                )
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .background(Color(0xCC04000A.toInt()))
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Button(
                    onClick = onBack,
                    modifier = Modifier.align(Alignment.CenterStart),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0x33FFFFFF), contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("< KEMBALI", fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Column(modifier = Modifier.align(Alignment.Center)) {
                    Text(
                        text = "GHOST FIGHT",
                        color = Color(0xFFFF1744.toInt()),
                        fontSize = 20.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.sp,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                    Text(
                        text = "Pilih level pertarungan",
                        color = Color(0xFF555555),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }

            // Levels list
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(battleManager.levels) { level ->
                    LevelCard(
                        level = level,
                        glowAlpha = glowAlpha,
                        onClick = {
                            if (level.isUnlocked) {
                                onLevelSelected(level.levelNumber - 1)
                            }
                        }
                    )
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun LevelCard(level: BattleLevel, glowAlpha: Float, onClick: () -> Unit) {
    val accentColor = when {
        level.levelNumber == 5 -> Color(0xFFFF1744.toInt())
        !level.isUnlocked -> Color(0xFF333333)
        level.isCompleted -> Color(0xFF00E676)
        else -> Color(0xFF2979FF)
    }

    val bgColor = when {
        !level.isUnlocked -> Color(0xFF0A0A0A)
        level.levelNumber == 5 -> Color(0xFF140006)
        else -> Color(0xFF07070F)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(
                width = if (level.isUnlocked) 1.5.dp else 1.dp,
                color = if (level.isUnlocked && !level.isCompleted)
                    accentColor.copy(alpha = glowAlpha)
                else
                    accentColor.copy(alpha = 0.3f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(enabled = level.isUnlocked) { onClick() }
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Level number badge
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.15f))
                    .border(2.dp, accentColor.copy(alpha = if (level.isUnlocked) 0.8f else 0.3f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (!level.isUnlocked) {
                    Text(
                        text = "X",
                        color = Color(0xFF333333),
                        fontSize = 18.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Text(
                        text = "${level.levelNumber}",
                        color = accentColor,
                        fontSize = 22.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = level.levelName.uppercase(),
                        color = if (level.isUnlocked) Color.White else Color(0xFF333333),
                        fontSize = 14.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    if (level.isCompleted) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0xFF00E676).copy(alpha = 0.15f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "SELESAI",
                                color = Color(0xFF00E676),
                                fontSize = 8.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Kesulitan: ${level.difficulty}",
                    color = if (level.isUnlocked) accentColor.copy(alpha = 0.8f) else Color(0xFF2A2A2A),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Musuh: ${level.enemies.joinToString(", ") { it.ghostType.displayName }}",
                    color = if (level.isUnlocked) Color(0xFF555555) else Color(0xFF222222),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            // Arrow or lock
            if (!level.isUnlocked) {
                Text(
                    text = "TERKUNCI",
                    color = Color(0xFF2A2A2A),
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace
                )
            } else {
                Text(
                    text = ">",
                    color = accentColor,
                    fontSize = 20.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Special badge for level 5
        if (level.levelNumber == 5) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .clip(RoundedCornerShape(bottomStart = 12.dp, topEnd = 14.dp))
                    .background(Color(0xFFFF1744.toInt()).copy(alpha = if (level.isUnlocked) glowAlpha * 0.8f else 0.3f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "BOSS",
                    color = Color.White,
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
        }
    }
}
