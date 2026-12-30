package com.example.ran_training.domain.timer

import java.util.Locale

/**
 * Pure-Kotlin formatting and pace helpers for RAN/RAS session timing.
 */
object TimeFormatter {

    /**
     * Formats [millis] into `MM:SS.t` (default) or `MM:SS.hh` when [showHundredths] is true.
     * Example: `24_830L` -> `"00:24.8"` or `"00:24.83"`.
     */
    fun formatElapsed(millis: Long, showHundredths: Boolean = false): String {
        val safeMs = millis.coerceAtLeast(0L)
        val totalSeconds = safeMs / 1000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        val remainderMs = safeMs % 1000L

        return if (showHundredths) {
            val hundredths = remainderMs / 10L
            String.format(Locale.US, "%02d:%02d.%02d", minutes, seconds, hundredths)
        } else {
            val tenths = remainderMs / 100L
            String.format(Locale.US, "%02d:%02d.%d", minutes, seconds, tenths)
        }
    }

    /**
     * Formats remaining countdown time as `MM:SS` (ceiling to whole seconds when >= 10s,
     * or `MM:SS.t` below 10s for urgency clarity).
     */
    fun formatCountdown(remainingMs: Long): String {
        val safeMs = remainingMs.coerceAtLeast(0L)
        return if (safeMs < 10_000L && safeMs > 0L) {
            formatElapsed(safeMs, showHundredths = false)
        } else {
            val totalSeconds = (safeMs + 999L) / 1000L
            val minutes = totalSeconds / 60L
            val seconds = totalSeconds % 60L
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    /**
     * Compact human-readable duration (e.g., `"24.8s"` or `"1m 12s"`).
     */
    fun formatDurationShort(millis: Long): String {
        val safeMs = millis.coerceAtLeast(0L)
        val totalSeconds = safeMs / 1000.0
        return if (totalSeconds < 60.0) {
            String.format(Locale.US, "%.1fs", totalSeconds)
        } else {
            val minutes = (safeMs / 60_000L)
            val seconds = (safeMs % 60_000L) / 1000L
            "${minutes}m ${seconds}s"
        }
    }

    /**
     * Returns countdown progress in `[0f, 1f]` where `0f` is start and `1f` is complete.
     */
    fun calculateCountdownProgress(elapsedMs: Long, totalDurationMs: Long): Float {
        if (totalDurationMs <= 0L) return 0f
        return (elapsedMs.toDouble() / totalDurationMs.toDouble())
            .toFloat()
            .coerceIn(0f, 1f)
    }

    /**
     * Computes target naming pace in items per second needed to complete [totalItems]
     * within [targetDurationMs]. Returns `0.0` for non-positive inputs.
     */
    fun calculateTargetPace(totalItems: Int, targetDurationMs: Long): Double {
        if (totalItems <= 0 || targetDurationMs <= 0L) return 0.0
        return totalItems.toDouble() / (targetDurationMs.toDouble() / 1000.0)
    }
}
