package com.example.ghostdetector.domain

import com.example.ghostdetector.model.BattleLevel
import com.example.ghostdetector.model.BattleLevelConfig
import com.example.ghostdetector.model.CapturedGhost
import kotlin.math.max
import kotlin.random.Random

enum class BattleTurn { PLAYER, ENEMY }
enum class BattleResult { ONGOING, PLAYER_WON, PLAYER_LOST }

data class BattleLogEntry(val message: String, val isPlayer: Boolean)

/**
 * Manages Ghost Fight battle logic.
 * Turn-based combat system — lightweight, no heavy frameworks.
 */
class BattleManager {

    private val _levels = BattleLevelConfig.createLevels().toMutableList()
    val levels: List<BattleLevel> get() = _levels.toList()

    // Current battle state
    var playerTeam: MutableList<CapturedGhost> = mutableListOf()
        private set
    var enemyTeam: MutableList<CapturedGhost> = mutableListOf()
        private set

    var playerHpMap: MutableMap<Int, Int> = mutableMapOf()
        private set
    var enemyHpMap: MutableMap<Int, Int> = mutableMapOf()
        private set

    var activePlayerIndex: Int = 0
        private set
    var activeEnemyIndex: Int = 0
        private set

    var currentTurn: BattleTurn = BattleTurn.PLAYER
        private set
    var battleResult: BattleResult = BattleResult.ONGOING
        private set

    val battleLog: MutableList<BattleLogEntry> = mutableListOf()
    var currentLevelIndex: Int = 0
        private set

    val activePlayer: CapturedGhost? get() = playerTeam.getOrNull(activePlayerIndex)
    val activeEnemy: CapturedGhost? get() = enemyTeam.getOrNull(activeEnemyIndex)
    val playerHp: Int get() = playerHpMap[activePlayerIndex] ?: 0
    val enemyHp: Int get() = enemyHpMap[activeEnemyIndex] ?: 0
    val activePlayerMaxHp: Int get() = activePlayer?.hp ?: 1
    val activeEnemyMaxHp: Int get() = activeEnemy?.hp ?: 1

    fun startBattle(levelIndex: Int, selectedTeam: List<CapturedGhost>) {
        currentLevelIndex = levelIndex
        val level = _levels[levelIndex]
        playerTeam = selectedTeam.toMutableList()
        enemyTeam = level.enemies.toMutableList()
        playerHpMap = mutableMapOf<Int, Int>().also { map ->
            selectedTeam.forEachIndexed { i, g -> map[i] = g.hp }
        }
        enemyHpMap = mutableMapOf<Int, Int>().also { map ->
            level.enemies.forEachIndexed { i, g -> map[i] = g.hp }
        }
        activePlayerIndex = 0
        activeEnemyIndex = 0
        currentTurn = BattleTurn.PLAYER
        battleResult = BattleResult.ONGOING
        battleLog.clear()
        battleLog.add(BattleLogEntry("Pertarungan dimulai! ${level.levelName}", true))
    }

    /** Player performs a normal attack */
    fun playerAttack(): List<BattleLogEntry> {
        if (currentTurn != BattleTurn.PLAYER || battleResult != BattleResult.ONGOING) return emptyList()
        val player = activePlayer ?: return emptyList()
        val damage = calcDamage(player.attack, activeEnemy?.defense ?: 0, 1.0f)
        applyDamageToEnemy(damage)
        val log = BattleLogEntry("${player.ghostType.displayName} menyerang! Damage: $damage", true)
        battleLog.add(log)
        checkBattleEnd()
        if (battleResult == BattleResult.ONGOING) enemyTurn()
        return battleLog.takeLast(3)
    }

    /** Player performs a heavy attack (1.5x damage) */
    fun playerHeavyAttack(): List<BattleLogEntry> {
        if (currentTurn != BattleTurn.PLAYER || battleResult != BattleResult.ONGOING) return emptyList()
        val player = activePlayer ?: return emptyList()
        val damage = calcDamage(player.attack, activeEnemy?.defense ?: 0, 1.5f)
        applyDamageToEnemy(damage)
        val log = BattleLogEntry("${player.ghostType.displayName} serangan kuat! Damage: $damage", true)
        battleLog.add(log)
        checkBattleEnd()
        if (battleResult == BattleResult.ONGOING) enemyTurn()
        return battleLog.takeLast(3)
    }

    /** Player switches to next alive ghost */
    fun playerSwitchGhost(): List<BattleLogEntry> {
        if (currentTurn != BattleTurn.PLAYER || battleResult != BattleResult.ONGOING) return emptyList()
        val next = findNextAlivePlayer(activePlayerIndex + 1)
        if (next == -1) return listOf(BattleLogEntry("Tidak ada hantu lain!", true))
        activePlayerIndex = next
        val log = BattleLogEntry("Berganti ke ${activePlayer?.ghostType?.displayName}!", true)
        battleLog.add(log)
        if (battleResult == BattleResult.ONGOING) enemyTurn()
        return battleLog.takeLast(3)
    }

    private fun enemyTurn() {
        currentTurn = BattleTurn.ENEMY
        val enemy = activeEnemy ?: return
        val damage = calcDamage(enemy.attack, activePlayer?.defense ?: 0, 1.0f)
        applyDamageToPlayer(damage)
        battleLog.add(BattleLogEntry("${enemy.ghostType.displayName} balas menyerang! Damage: $damage", false))
        checkBattleEnd()
        if (battleResult == BattleResult.ONGOING) currentTurn = BattleTurn.PLAYER
    }

    private fun calcDamage(attack: Int, defense: Int, multiplier: Float): Int {
        val base = max(1, (attack - defense / 2))
        val variance = (base * 0.15f).toInt()
        return max(1, ((base + Random.nextInt(-variance, variance + 1)) * multiplier).toInt())
    }

    private fun applyDamageToEnemy(damage: Int) {
        val current = enemyHpMap[activeEnemyIndex] ?: 0
        enemyHpMap[activeEnemyIndex] = max(0, current - damage)
        if ((enemyHpMap[activeEnemyIndex] ?: 0) == 0) {
            val nextEnemy = findNextAliveEnemy(activeEnemyIndex + 1)
            if (nextEnemy != -1) {
                activeEnemyIndex = nextEnemy
                battleLog.add(BattleLogEntry("${activeEnemy?.ghostType?.displayName} muncul!", false))
            }
        }
    }

    private fun applyDamageToPlayer(damage: Int) {
        val current = playerHpMap[activePlayerIndex] ?: 0
        playerHpMap[activePlayerIndex] = max(0, current - damage)
        if ((playerHpMap[activePlayerIndex] ?: 0) == 0) {
            val nextPlayer = findNextAlivePlayer(activePlayerIndex + 1)
            if (nextPlayer != -1) {
                activePlayerIndex = nextPlayer
                battleLog.add(BattleLogEntry("${activePlayer?.ghostType?.displayName} maju!", true))
            }
        }
    }

    private fun findNextAlivePlayer(fromIndex: Int): Int {
        for (i in fromIndex until playerTeam.size) {
            if ((playerHpMap[i] ?: 0) > 0) return i
        }
        return -1
    }

    private fun findNextAliveEnemy(fromIndex: Int): Int {
        for (i in fromIndex until enemyTeam.size) {
            if ((enemyHpMap[i] ?: 0) > 0) return i
        }
        return -1
    }

    private fun checkBattleEnd() {
        val allEnemiesDead = enemyHpMap.values.all { it == 0 }
        val allPlayersDead = playerHpMap.values.all { it == 0 }
        when {
            allEnemiesDead -> {
                battleResult = BattleResult.PLAYER_WON
                battleLog.add(BattleLogEntry("Kemenangan! Semua hantu musuh dikalahkan!", true))
                unlockNextLevel()
            }
            allPlayersDead -> {
                battleResult = BattleResult.PLAYER_LOST
                battleLog.add(BattleLogEntry("Kekalahan! Tim hantu mu dikalahkan!", false))
            }
        }
    }

    private fun unlockNextLevel() {
        _levels[currentLevelIndex].isCompleted = true
        val nextIndex = currentLevelIndex + 1
        if (nextIndex < _levels.size) {
            _levels[nextIndex].isUnlocked = true
        }
    }
}
