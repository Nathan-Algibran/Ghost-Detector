package com.example.ghostdetector.model

import com.google.ar.core.Anchor

data class Ghost(
    val id: Int,
    val anchor: Anchor,
    val worldPosition: FloatArray, // x, y, z
    val ghostType: GhostType,
    var isFound: Boolean = false
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Ghost) return false
        return id == other.id
    }

    override fun hashCode(): Int = id
}

enum class GhostType(val displayName: String, val drawableResName: String) {
    SHADOW("Shadow", "ghost_shadow"),
    WRAITH("Wraith", "ghost_wraith"),
    SPECTER("Specter", "ghost_specter"),
    PHANTOM("Phantom", "ghost_phantom"),
    BANSHEE("Banshee", "ghost_banshee")
}
