package com.example.ghostdetector.model

/**
 * Represents a battle level in Ghost Fight mode.
 * Each level has enemy ghosts with increasing difficulty.
 */
data class BattleLevel(
    val levelNumber: Int,
    val levelName: String,
    val backgroundResName: String,
    val enemies: List<CapturedGhost>,
    var isUnlocked: Boolean = false,
    var isCompleted: Boolean = false
) {
    val difficulty: String get() = when (levelNumber) {
        1, 6 -> "Mudah"
        2, 7 -> "Normal"
        3, 8 -> "Sulit"
        4, 9 -> "Sangat Sulit"
        5, 10 -> "Legenda"
        else -> "Unknown"
    }
}

object BattleLevelConfig {
    fun createLevels(): List<BattleLevel> = listOf(
        BattleLevel(
            levelNumber = 1,
            levelName = "Hutan Terbengkalai",
            backgroundResName = "bg_hutan_terbengkalai",
            enemies = listOf(
                CapturedGhost(GhostType.POCONG, hp = 60, attack = 10, defense = 5),
                CapturedGhost(GhostType.POCONG, hp = 60, attack = 12, defense = 5)
            ),
            isUnlocked = true
        ),
        BattleLevel(
            levelNumber = 2,
            levelName = "Desa Malam",
            backgroundResName = "bg_desa_malam",
            enemies = listOf(
                CapturedGhost(GhostType.KUNTILANAK, hp = 90, attack = 18, defense = 8),
                CapturedGhost(GhostType.POCONG, hp = 70, attack = 15, defense = 6)
            )
        ),
        BattleLevel(
            levelNumber = 3,
            levelName = "Kuburan Tua",
            backgroundResName = "bg_kuburan_tua",
            enemies = listOf(
                CapturedGhost(GhostType.GENDERUWO, hp = 140, attack = 30, defense = 18),
                CapturedGhost(GhostType.KUNTILANAK, hp = 100, attack = 20, defense = 10)
            )
        ),
        BattleLevel(
            levelNumber = 4,
            levelName = "Pabrik Mati",
            backgroundResName = "bg_pabrik_mati",
            enemies = listOf(
                CapturedGhost(GhostType.SUNDEL_BOLONG, hp = 160, attack = 35, defense = 22),
                CapturedGhost(GhostType.GENDERUWO, hp = 150, attack = 32, defense = 20),
                CapturedGhost(GhostType.KUNTILANAK, hp = 110, attack = 22, defense = 12)
            )
        ),
        BattleLevel(
            levelNumber = 5,
            levelName = "Rimba Terlarang",
            backgroundResName = "bg_rimba_terlarang",
            enemies = listOf(
                CapturedGhost(GhostType.HANTU_RIMBA, hp = 350, attack = 65, defense = 40)
            )
        ),
        BattleLevel(
            levelNumber = 6,
            levelName = "Invasi Hutan Terbengkalai",
            backgroundResName = "bg_hutan_terbengkalai",
            enemies = listOf(
                CapturedGhost(GhostType.ALIEN_LINGKAR_BARAT, hp = 200, attack = 45, defense = 25),
                CapturedGhost(GhostType.POCONG, hp = 100, attack = 20, defense = 10)
            )
        ),
        BattleLevel(
            levelNumber = 7,
            levelName = "Malam Darah Nusa Indah",
            backgroundResName = "bg_desa_malam",
            enemies = listOf(
                CapturedGhost(GhostType.VAMPIRE_NUSA_INDAH, hp = 250, attack = 55, defense = 30),
                CapturedGhost(GhostType.ALIEN_LINGKAR_BARAT, hp = 150, attack = 35, defense = 20)
            )
        ),
        BattleLevel(
            levelNumber = 8,
            levelName = "Kutukan Kuburan Lempuing",
            backgroundResName = "bg_kuburan_tua",
            enemies = listOf(
                CapturedGhost(GhostType.BLOODLINE_LEMPUING, hp = 300, attack = 65, defense = 35),
                CapturedGhost(GhostType.VAMPIRE_NUSA_INDAH, hp = 200, attack = 45, defense = 25)
            )
        ),
        BattleLevel(
            levelNumber = 9,
            levelName = "Teror Pabrik Mati",
            backgroundResName = "bg_pabrik_mati",
            enemies = listOf(
                CapturedGhost(GhostType.GENDERUWO_LINGKAR_BARAT, hp = 400, attack = 80, defense = 45),
                CapturedGhost(GhostType.BLOODLINE_LEMPUING, hp = 250, attack = 55, defense = 30),
                CapturedGhost(GhostType.SUNDEL_BOLONG, hp = 200, attack = 40, defense = 25)
            )
        ),
        BattleLevel(
            levelNumber = 10,
            levelName = "Kiamat Rimba Terlarang",
            backgroundResName = "bg_rimba_terlarang",
            enemies = listOf(
                CapturedGhost(GhostType.HANTU_RIMBA_AWAKENED, hp = 600, attack = 110, defense = 60),
                CapturedGhost(GhostType.GENDERUWO_LINGKAR_BARAT, hp = 300, attack = 60, defense = 35)
            )
        )
    )
}
