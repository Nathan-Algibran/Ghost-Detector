package com.example.ghostdetector.model

import com.google.ar.core.Anchor

enum class GhostRarity(
    val displayName: String,
    val radarColor: Long,
    val rarityColor: Long,
    val catchRate: Float,
    val baseHp: Int,
    val baseAttack: Int,
    val baseDefense: Int
) {
    COMMON("Common", 0xFF00E676, 0xFF00E676, 0.70f, 80, 15, 10),
    RARE("Rare", 0xFF2979FF, 0xFF2979FF, 0.38f, 130, 28, 20),
    LEGENDARY("Legendary", 0xFFFF1744, 0xFFFF1744, 0.12f, 220, 50, 35)
}

enum class GhostType(
    val displayName: String,
    val resourceName: String,
    val isVideo: Boolean,
    val rarity: GhostRarity,
    val description: String
) {
    POCONG(
        "Pocong",
        "ghost_pocong",
        false,
        GhostRarity.COMMON,
        "Arwah yang terbungkus kain kafan. Melompat-lompat di kegelapan."
    ),
    KUNTILANAK(
        "Kuntilanak",
        "ghost_kuntilanak",
        false,
        GhostRarity.COMMON,
        "Hantu wanita berambut panjang. Tertawa di malam hari."
    ),
    GENDERUWO(
        "Genderuwo",
        "ghost_genderuwo",
        false,
        GhostRarity.RARE,
        "Makhluk raksasa berbulu. Menguasai tempat-tempat angker."
    ),
    SUNDEL_BOLONG(
        "Sundel Bolong",
        "ghost_sundel_bolong",
        false,
        GhostRarity.RARE,
        "Arwah wanita dengan lubang di punggungnya. Muncul di malam sunyi."
    ),
    HANTU_RIMBA(
        "Hantu Rimba",
        "ghost_hantu_rimba",
        false,
        GhostRarity.LEGENDARY,
        "Penguasa hutan tua yang tak terjamah. Kuno dan tak terbayangkan keseramannya."
    ),
    ALIEN_LINGKAR_BARAT(
        "Alien Lingkar Barat",
        "alien_lingkar_barat",
        true,
        GhostRarity.COMMON,
        "Makhluk luar angkasa yang mendarat di Lingkar Barat."
    ),
    VAMPIRE_NUSA_INDAH(
        "Vampire Nusa Indah",
        "vampire_nusa_indah",
        true,
        GhostRarity.COMMON,
        "Penghisap darah kuno yang bersemayam di Nusa Indah."
    ),
    BLOODLINE_LEMPUING(
        "Bloodline Lempuing",
        "bloodline_lempuing",
        true,
        GhostRarity.RARE,
        "Entitas berdarah yang menakutkan dari Lempuing."
    ),
    GENDERUWO_LINGKAR_BARAT(
        "Genderuwo Lingkar Barat",
        "genderuwo_lingkar_barat",
        true,
        GhostRarity.RARE,
        "Varian Genderuwo yang lebih buas dan agresif."
    ),
    HANTU_RIMBA_AWAKENED(
        "Hantu Rimba (Awakened)",
        "hantu_rimba_v2",
        true,
        GhostRarity.LEGENDARY,
        "Bentuk sejati sang penguasa rimba terlarang. Sangat berbahaya."
    )
}

data class Ghost(
    val id: Int,
    val anchor: Anchor,
    val worldPosition: FloatArray,
    val ghostType: GhostType,
    var isFound: Boolean = false,
    var isCaptured: Boolean = false
) {
    val rarity: GhostRarity get() = ghostType.rarity

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Ghost) return false
        return id == other.id
    }

    override fun hashCode(): Int = id
}

data class CapturedGhost(
    val ghostType: GhostType,
    val capturedAt: Long = System.currentTimeMillis(),
    val hp: Int = ghostType.rarity.baseHp,
    val attack: Int = ghostType.rarity.baseAttack,
    val defense: Int = ghostType.rarity.baseDefense
)
