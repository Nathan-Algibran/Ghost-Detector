package com.example.ghostdetector.domain

import com.example.ghostdetector.model.CapturedGhost
import com.example.ghostdetector.model.GhostType

/**
 * Manages the player's ghost collection (in-memory).
 * Ghost yang sudah ditangkap tersimpan di sini untuk digunakan di battle.
 */
object CollectionManager {
    private val _captured = mutableListOf<CapturedGhost>()
    val captured: List<CapturedGhost> get() = _captured.toList()

    val count: Int get() = _captured.size

    fun addGhost(ghostType: GhostType) {
        _captured.add(CapturedGhost(ghostType))
    }

    fun hasAny(): Boolean = _captured.isNotEmpty()

    fun getForBattle(): List<CapturedGhost> = _captured.toList()

    fun clear() {
        _captured.clear()
    }
}
