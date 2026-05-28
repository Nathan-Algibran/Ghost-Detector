package com.example.ghostdetector.domain

import com.example.ghostdetector.model.Ghost
import com.example.ghostdetector.model.GhostRarity
import com.example.ghostdetector.model.GhostType
import com.google.ar.core.Pose
import com.google.ar.core.Session
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Manages ghost spawning, proximity detection, capture, and radar position calculations.
 * Core game logic for the Ghost Detector AR experience.
 */
class GhostManager {
    private val _ghosts = mutableListOf<Ghost>()
    val ghosts: List<Ghost> get() = _ghosts.toList()

    private var _spawned = false
    val hasSpawned: Boolean get() = _spawned

    val foundCount: Int get() = _ghosts.count { it.isFound }
    val capturedCount: Int get() = _ghosts.count { it.isCaptured }
    val totalCount: Int get() = _ghosts.size
    val allFound: Boolean get() = _ghosts.isNotEmpty() && _ghosts.all { it.isFound }

    /**
     * Spawn ghosts with rarity distribution:
     * ~50% Common, ~33% Rare, ~17% Legendary
     */
    fun spawnGhosts(session: Session, cameraPose: Pose) {
        if (_spawned) return
        _spawned = true

        val ghostCount = Random.nextInt(4, 6) // 4-5 ghosts

        // Weighted rarity selection
        val weightedTypes = buildList {
            add(GhostType.POCONG)
            add(GhostType.POCONG)
            add(GhostType.KUNTILANAK)
            add(GhostType.KUNTILANAK)
            add(GhostType.ALIEN_LINGKAR_BARAT)
            add(GhostType.ALIEN_LINGKAR_BARAT)
            add(GhostType.VAMPIRE_NUSA_INDAH)
            add(GhostType.VAMPIRE_NUSA_INDAH)
            add(GhostType.GENDERUWO)
            add(GhostType.GENDERUWO)
            add(GhostType.SUNDEL_BOLONG)
            add(GhostType.BLOODLINE_LEMPUING)
            add(GhostType.GENDERUWO_LINGKAR_BARAT)
            add(GhostType.HANTU_RIMBA)
            add(GhostType.HANTU_RIMBA_AWAKENED)
        }

        val selectedTypes = weightedTypes.shuffled().take(ghostCount)

        for (i in 0 until ghostCount) {
            val angle = Random.nextFloat() * 2f * Math.PI.toFloat()
            val distance = 2.5f + Random.nextFloat() * 2.5f
            val heightOffset = -0.3f + Random.nextFloat() * 0.6f

            val cameraPos = cameraPose.translation
            val x = cameraPos[0] + distance * cos(angle)
            val y = cameraPos[1] + heightOffset
            val z = cameraPos[2] + distance * sin(angle)

            val pose = Pose(floatArrayOf(x, y, z), floatArrayOf(0f, 0f, 0f, 1f))
            val anchor = session.createAnchor(pose)

            _ghosts.add(
                Ghost(
                    id = i,
                    anchor = anchor,
                    worldPosition = floatArrayOf(x, y, z),
                    ghostType = selectedTypes[i]
                )
            )
        }
    }

    /**
     * Check if the camera is looking at any un-found ghost.
     * Returns the ghost if within ~18° cone and within 6m distance.
     */
    fun checkLookingAtGhost(cameraPose: Pose): Ghost? {
        val cameraPos = cameraPose.translation
        val cameraForward = rotateVector(cameraPose, floatArrayOf(0f, 0f, -1f))

        val fLen = sqrt(
            cameraForward[0] * cameraForward[0] +
                    cameraForward[1] * cameraForward[1] +
                    cameraForward[2] * cameraForward[2]
        )
        cameraForward[0] /= fLen
        cameraForward[1] /= fLen
        cameraForward[2] /= fLen

        for (ghost in _ghosts) {
            if (ghost.isFound) continue

            val gp = ghost.worldPosition
            val dx = gp[0] - cameraPos[0]
            val dy = gp[1] - cameraPos[1]
            val dz = gp[2] - cameraPos[2]
            val dist = sqrt(dx * dx + dy * dy + dz * dz)

            if (dist > 6f || dist < 0.5f) continue

            val ndx = dx / dist
            val ndy = dy / dist
            val ndz = dz / dist

            val dot = cameraForward[0] * ndx + cameraForward[1] * ndy + cameraForward[2] * ndz

            // cos(18°) ≈ 0.951 — slightly wider for easier detection
            if (dot > 0.951f) {
                return ghost
            }
        }
        return null
    }

    fun markGhostFound(ghostId: Int) {
        _ghosts.find { it.id == ghostId }?.isFound = true
    }

    fun markGhostCaptured(ghostId: Int): Boolean {
        val ghost = _ghosts.find { it.id == ghostId } ?: return false
        ghost.isCaptured = true
        ghost.isFound = true
        CollectionManager.addGhost(ghost.ghostType)
        return true
    }

    /**
     * Try to capture a ghost using a ghost ball throw.
     * Returns true if caught, false if escaped.
     */
    fun attemptCapture(ghost: Ghost): Boolean {
        val baseRate = ghost.rarity.catchRate
        val roll = Random.nextFloat()
        return roll < baseRate
    }

    /**
     * Get radar positions with rarity info for color-coded display.
     * Returns list of (relX, relZ, rarity, isFound).
     */
    fun getRadarPositions(cameraPose: Pose): List<RadarBlip> {
        val cameraPos = cameraPose.translation
        val cameraForward = rotateVector(cameraPose, floatArrayOf(0f, 0f, -1f))
        val cameraYaw = atan2(
            cameraForward[0].toDouble(),
            (-cameraForward[2]).toDouble()
        ).toFloat()

        return _ghosts.map { ghost ->
            val dx = ghost.worldPosition[0] - cameraPos[0]
            val dz = ghost.worldPosition[2] - cameraPos[2]

            val cosYaw = cos(-cameraYaw)
            val sinYaw = sin(-cameraYaw)
            val rotX = (dx * cosYaw - dz * sinYaw).toFloat()
            val rotZ = (dx * sinYaw + dz * cosYaw).toFloat()

            val scale = 1f / 5f
            RadarBlip(
                relX = rotX * scale,
                relZ = rotZ * scale,
                rarity = ghost.rarity,
                isFound = ghost.isFound
            )
        }
    }

    fun reset() {
        _ghosts.forEach { it.anchor.detach() }
        _ghosts.clear()
        _spawned = false
    }

    /**
     * Transform a local-space vector to world-space using pose's rotation quaternion.
     */
    private fun rotateVector(pose: Pose, vector: FloatArray): FloatArray {
        val q = pose.rotationQuaternion
        val qx = q[0]; val qy = q[1]; val qz = q[2]; val qw = q[3]
        val vx = vector[0]; val vy = vector[1]; val vz = vector[2]

        val tx = 2f * (qy * vz - qz * vy)
        val ty = 2f * (qz * vx - qx * vz)
        val tz = 2f * (qx * vy - qy * vx)

        return floatArrayOf(
            vx + qw * tx + qy * tz - qz * ty,
            vy + qw * ty + qz * tx - qx * tz,
            vz + qw * tz + qx * ty - qy * tx
        )
    }
}

data class RadarBlip(
    val relX: Float,
    val relZ: Float,
    val rarity: GhostRarity,
    val isFound: Boolean
)
