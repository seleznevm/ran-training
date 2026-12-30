package com.example.ran_training.ui.navigation

import com.example.ran_training.domain.model.MatrixConfig
import com.example.ran_training.domain.model.StimulusItem

/**
 * Presentation-layer launch request passed between Home / Summary and the Training Session screen.
 */
data class SessionLaunchRequest(
    val config: MatrixConfig = MatrixConfig(),
    val explicitPool: List<StimulusItem>? = null,
    val coloredOverlayEnabled: Boolean = false,
    val practiceRowEnabled: Boolean = false,
    val rowHighlightEnabled: Boolean = false,
    val pacerEnabled: Boolean = false,
    val pacerItemsPerSec: Float = 1.5f,
    val hideTimer: Boolean = false,
    val audioRecordingEnabled: Boolean = false
)

/**
 * Coordinates launching a training session with full typed [MatrixConfig] and optional exact seed
 * (for "Repeat Same Matrix" and "New Matrix" from Summary).
 */
class SessionLaunchCoordinator {
    @Volatile
    private var currentRequest: SessionLaunchRequest = SessionLaunchRequest()

    fun setRequest(request: SessionLaunchRequest) {
        currentRequest = request
    }

    fun getRequest(): SessionLaunchRequest = currentRequest

    fun repeatWithSeed(seed: Long): SessionLaunchRequest {
        val updated = currentRequest.copy(config = currentRequest.config.copy(seed = seed))
        currentRequest = updated
        return updated
    }

    fun newMatrixSameConfig(): SessionLaunchRequest {
        val updated = currentRequest.copy(config = currentRequest.config.copy(seed = null))
        currentRequest = updated
        return updated
    }
}
