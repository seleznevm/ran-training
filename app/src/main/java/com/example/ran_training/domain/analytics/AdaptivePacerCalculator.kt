package com.example.ran_training.domain.analytics

/**
 * Computes the next recommended Pacer speed based on session accuracy.
 *
 * - 0 errors -> increase pace by +0.1 items/sec (up to MAX_PACE)
 * - >= 3 errors -> decrease pace by -0.1 items/sec (down to MIN_PACE)
 * - 1..2 errors -> keep pace steady
 */
class AdaptivePacerCalculator {

    data class AdaptationResult(
        val previousPace: Float,
        val newPace: Float,
        val delta: Float
    ) {
        val changed: Boolean get() = delta != 0f
    }

    fun calculateNextPace(
        currentPace: Float,
        errorCount: Int
    ): AdaptationResult {
        val clampedCurrent = roundTenth(currentPace.coerceIn(MIN_PACE, MAX_PACE))
        val delta = when {
            errorCount == 0 -> STEP
            errorCount >= ERROR_SLOWDOWN_THRESHOLD -> -STEP
            else -> 0f
        }
        val next = roundTenth((clampedCurrent + delta).coerceIn(MIN_PACE, MAX_PACE))
        val actualDelta = roundTenth(next - clampedCurrent)
        return AdaptationResult(
            previousPace = clampedCurrent,
            newPace = next,
            delta = actualDelta
        )
    }

    private fun roundTenth(value: Float): Float =
        kotlin.math.round(value * 10f) / 10f

    companion object {
        const val MIN_PACE = 0.5f
        const val MAX_PACE = 4.0f
        const val STEP = 0.1f
        const val ERROR_SLOWDOWN_THRESHOLD = 3
    }
}
