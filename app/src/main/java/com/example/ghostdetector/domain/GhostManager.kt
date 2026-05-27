package com.example.ghostdetector.domain

import com.example.ghostdetector.model.Ghost
import com.example.ghostdetector.model.GhostType
import com.google.ar.core.Pose
import com.google.ar.core.Session
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Manages ghost spawning, proximity detection, and radar position calculations.
 * Core game logic for the Ghost Detector AR experience.
 */
class GhostManager {
    private val _ghosts = mutableListOf<Ghost>()
    val ghosts: List<Ghost> get() = _ghosts.toList()

    private var _spawned = false
    val hasSpawned: Boolean get() = _spawned

    val foundCount: Int get() = _ghosts.count { it.isFound }
    val totalCount: Int get() = _ghosts.size
    val allFound: Boolean get() = _ghosts.isNotEmpty() && _ghosts.all { it.isFound }

    /**
     * Spawn 3-5 ghost anchors randomly around the camera.
     * Uses polar coordinates: random angle (0-360°) + random distance (2-5m).
     * Ghosts are placed near camera height with slight vertical variation.
     */
    fun spawnGhosts(session: Session, cameraPose: Pose) {
        if (_spawned) return
        _spawned = true

        val ghostCount = Random.nextInt(3, 6) // 3 to 5
        val ghostTypes = GhostType.entries.shuffled().take(ghostCount)

        for (i in 0 until ghostCount) {
            val angle = Random.nextFloat() * 2f * Math.PI.toFloat()
            val distance = 2f + Random.nextFloat() * 3f
            val heightOffset = -0.5f + Random.nextFloat() * 1f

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
                    ghostType = ghostTypes[i]
                )
            )
        }
    }

    /**
     * Check if the camera is looking directly at any un-found ghost.
     * Uses dot product between camera forward vector and direction-to-ghost.
     * Returns the ghost if within ~15° cone and within 6m distance.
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

            // cos(15°) ≈ 0.966 — using 0.94 for slightly wider detection
            if (dot > 0.94f) {
                return ghost
            }
        }
        return null
    }

    fun markGhostFound(ghostId: Int) {
        _ghosts.find { it.id == ghostId }?.isFound = true
    }

    /**
     * Get relative positions of all ghosts from camera for radar display.
     * Positions are rotated relative to camera yaw so radar is oriented correctly.
     */
    fun getRadarPositions(cameraPose: Pose): List<Triple<Float, Float, Boolean>> {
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
            val rotX = dx * cosYaw - dz * sinYaw
            val rotZ = dx * sinYaw + dz * cosYaw

            val scale = 1f / 5f
            Triple(rotX * scale, rotZ * scale, ghost.isFound)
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
