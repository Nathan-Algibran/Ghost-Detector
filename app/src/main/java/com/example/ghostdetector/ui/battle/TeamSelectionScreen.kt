package com.example.ghostdetector.ui.battle

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.ghostdetector.model.CapturedGhost
import com.example.ghostdetector.model.GhostRarity

/**
 * Team selection screen: pick 3 ghosts from collection for battle.
 */
@Composable
fun TeamSelectionScreen(
    availableGhosts: List<CapturedGhost>,
    levelName: String,
    onTeamReady: (List<CapturedGhost>) -> Unit,
    onBack: () -> Unit
) {
    val selectedIndices = remember { mutableStateListOf<Int>() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF040410), Color(0xFF07071A), Color(0xFF040410))
                )
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .background(Color(0xCC04040E.toInt()))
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
                        text = "PILIH TIM",
                        color = Color(0xFF2979FF),
                        fontSize = 20.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.sp,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                    Text(
                        text = levelName,
                        color = Color(0xFF555555),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }

            // Selection counter
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0A0A14))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "Dipilih: ${selectedIndices.size} / 3",
                    color = if (selectedIndices.size == 3) Color(0xFF00E676) else Color(0xFF888888),
                    fontSize = 13.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }

            if (availableGhosts.isEmpty()) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "KOLEKSI KOSONG",
                            color = Color(0xFF333333),
                            fontSize = 18.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Tangkap hantu di AR mode dulu",
                            color = Color(0xFF222222),
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            } else {
                // Ghost grid
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    itemsIndexed(availableGhosts) { index, ghost ->
                        val isSelected = selectedIndices.contains(index)
                        SelectableGhostCard(
                            ghost = ghost,
                            isSelected = isSelected,
                            selectionOrder = if (isSelected) selectedIndices.indexOf(index) + 1 else -1,
                            onClick = {
                                if (isSelected) {
                                    selectedIndices.remove(index)
                                } else if (selectedIndices.size < 3) {
                                    selectedIndices.add(index)
                                }
                            }
                        )
                    }
                }
            }

            // Bottom: Start battle button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xCC040410.toInt()))
                    .padding(16.dp)
            ) {
                Button(
                    onClick = {
                        if (selectedIndices.size == 3) {
                            onTeamReady(selectedIndices.map { availableGhosts[it] })
                        }
                    },
                    enabled = selectedIndices.size == 3,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFF1744.toInt()),
                        disabledContainerColor = Color(0xFF2A0808),
                        contentColor = Color.White,
                        disabledContentColor = Color(0xFF553333)
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = if (selectedIndices.size == 3) "MULAI PERTARUNGAN" else "PILIH 3 HANTU",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        letterSpacing = 2.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectableGhostCard(
    ghost: CapturedGhost,
    isSelected: Boolean,
    selectionOrder: Int,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val resId = androidx.compose.runtime.remember(ghost.ghostType) {
        context.resources.getIdentifier(ghost.ghostType.resourceName, "drawable", context.packageName)
    }
    val rarityColor = Color(ghost.ghostType.rarity.rarityColor)

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) rarityColor.copy(alpha = 0.15f) else Color(0xFF0A0A16))
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) rarityColor else Color(0xFF1A1A2A),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
            .padding(8.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box {
                if (resId != 0) {
                    AsyncImage(
                        model = resId,
                        contentDescription = ghost.ghostType.displayName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(80.dp)
                    )
                } else {
                    Box(modifier = Modifier.size(80.dp).background(Color(0xFF111120), RoundedCornerShape(8.dp)))
                }

                // Selection order badge
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(20.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(rarityColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$selectionOrder",
                            color = Color.Black,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = ghost.ghostType.displayName,
                color = if (isSelected) rarityColor else Color(0xFF888888),
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                textAlign = TextAlign.Center,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(3.dp))

            // HP preview
            Text(
                text = "HP:${ghost.hp}",
                color = Color(0xFF444444),
                fontSize = 8.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}
