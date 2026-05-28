package com.example.ghostdetector.ui.ar

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.ghostdetector.domain.GhostManager
import com.example.ghostdetector.model.Ghost
import com.google.ar.core.Config
import com.google.ar.core.Frame
import com.google.ar.core.Pose
import com.google.ar.core.Session
import com.google.ar.core.TrackingState
import io.github.sceneview.ar.ARScene
import io.github.sceneview.ar.arcore.configure

/**
 * AR Scene layer wrapping SceneView's ARScene composable.
 * Handles AR session, ghost spawning triggers, and look-at detection.
 *
 * @param ghostManager The GhostManager instance controlling ghost state
 * @param onGhostDetected Callback when camera looks directly at an un-found ghost
 * @param onTrackingStateChanged Callback for AR tracking state changes
 * @param onCameraPoseUpdated Callback with current camera pose for UI updates
 */
@Composable
fun ARSceneLayer(
    ghostManager: GhostManager,
    onGhostDetected: (Ghost) -> Unit,
    onTrackingStateChanged: (Boolean) -> Unit,
    onCameraPoseUpdated: (Pose) -> Unit
) {
    var isTracking by remember { mutableStateOf(false) }
    var lastDetectionTime by remember { mutableStateOf(0L) }

    ARScene(
        modifier = Modifier.fillMaxSize(),
        sessionConfiguration = { session, config ->
            config.planeFindingMode = Config.PlaneFindingMode.DISABLED
            config.lightEstimationMode = Config.LightEstimationMode.DISABLED
            config.depthMode = Config.DepthMode.DISABLED
            config.updateMode = Config.UpdateMode.LATEST_CAMERA_IMAGE
        },
        onSessionUpdated = { session: Session, frame: Frame ->
            val camera = frame.camera
            val currentTracking = camera.trackingState == TrackingState.TRACKING

            if (currentTracking != isTracking) {
                isTracking = currentTracking
                onTrackingStateChanged(currentTracking)
            }

            if (!currentTracking) return@ARScene

            val cameraPose = camera.displayOrientedPose
            onCameraPoseUpdated(cameraPose)

            // Spawn ghosts on first tracking frame
            if (!ghostManager.hasSpawned) {
                ghostManager.spawnGhosts(session, cameraPose)
            }

            // Check if looking at ghost (with cooldown to prevent rapid re-triggers)
            val now = System.currentTimeMillis()
            if (now - lastDetectionTime > 3000) { // 3s cooldown between detections
                val detectedGhost = ghostManager.checkLookingAtGhost(cameraPose)
                if (detectedGhost != null) {
                    lastDetectionTime = now
                    onGhostDetected(detectedGhost)
                }
            }
        }
    )
}
