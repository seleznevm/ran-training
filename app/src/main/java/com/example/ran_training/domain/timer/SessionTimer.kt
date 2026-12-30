package com.example.ran_training.domain.timer

import com.example.ran_training.domain.model.TimerMode

/**
 * Lifecycle state of [SessionTimer].
 */
enum class TimerStatus {
    IDLE,
    RUNNING,
    PAUSED,
    FINISHED
}

/**
 * Immutable point-in-time snapshot of timer state for UI consumption.
 */
data class TimerSnapshot(
    val status: TimerStatus = TimerStatus.IDLE,
    val mode: TimerMode = TimerMode.STOPWATCH,
    val elapsedMs: Long = 0L,
    val remainingMs: Long = 0L,
    val countdownDurationMs: Long = 0L,
    val countdownProgress: Float = 0f
) {
    val isRunning: Boolean get() = status == TimerStatus.RUNNING
    val isPaused: Boolean get() = status == TimerStatus.PAUSED
    val isFinished: Boolean get() = status == TimerStatus.FINISHED
}

/**
 * High-precision monotonic stopwatch and countdown timer with zero pause drift.
 *
 * Uses [TimeProvider.elapsedRealtimeMs] exclusively so NTP syncs, timezone shifts,
 * or manual clock adjustments never affect clinical timing measurements.
 */
class SessionTimer(
    private val timeProvider: TimeProvider
) {
    private var status: TimerStatus = TimerStatus.IDLE
    private var mode: TimerMode = TimerMode.STOPWATCH
    private var countdownDurationMs: Long = 0L
    private var accumulatedMs: Long = 0L
    private var segmentStartMs: Long? = null

    val currentStatus: TimerStatus
        get() {
            checkCountdownExpiration()
            return status
        }

    val currentMode: TimerMode
        get() = mode

    fun configure(mode: TimerMode, countdownDurationMs: Long = 0L) {
        this.mode = mode
        this.countdownDurationMs = countdownDurationMs.coerceAtLeast(0L)
        reset()
    }

    fun start(
        mode: TimerMode = this.mode,
        countdownDurationMs: Long = this.countdownDurationMs
    ) {
        this.mode = mode
        this.countdownDurationMs = countdownDurationMs.coerceAtLeast(0L)
        accumulatedMs = 0L
        segmentStartMs = timeProvider.elapsedRealtimeMs()
        status = TimerStatus.RUNNING
        checkCountdownExpiration()
    }

    fun pause() {
        checkCountdownExpiration()
        if (status != TimerStatus.RUNNING) return
        val start = segmentStartMs ?: return
        val delta = (timeProvider.elapsedRealtimeMs() - start).coerceAtLeast(0L)
        accumulatedMs += delta
        segmentStartMs = null
        status = TimerStatus.PAUSED
    }

    fun resume() {
        if (status != TimerStatus.PAUSED) return
        segmentStartMs = timeProvider.elapsedRealtimeMs()
        status = TimerStatus.RUNNING
        checkCountdownExpiration()
    }

    /**
     * Stops the timer, flushes any active running segment, transitions to [TimerStatus.FINISHED],
     * and returns the exact elapsed active duration in milliseconds.
     */
    fun stop(): Long {
        checkCountdownExpiration()
        if (status == TimerStatus.RUNNING) {
            val start = segmentStartMs
            if (start != null) {
                val delta = (timeProvider.elapsedRealtimeMs() - start).coerceAtLeast(0L)
                accumulatedMs += delta
            }
            segmentStartMs = null
        }
        if (mode == TimerMode.COUNTDOWN && countdownDurationMs > 0L) {
            accumulatedMs = accumulatedMs.coerceAtMost(countdownDurationMs)
        }
        status = TimerStatus.FINISHED
        return accumulatedMs
    }

    /**
     * Alias for [stop].
     */
    fun finish(): Long = stop()

    fun reset() {
        accumulatedMs = 0L
        segmentStartMs = null
        status = TimerStatus.IDLE
    }

    fun currentElapsedMs(): Long {
        checkCountdownExpiration()
        val raw = when (status) {
            TimerStatus.RUNNING -> {
                val start = segmentStartMs ?: return accumulatedMs
                accumulatedMs + (timeProvider.elapsedRealtimeMs() - start).coerceAtLeast(0L)
            }
            else -> accumulatedMs
        }
        return if (mode == TimerMode.COUNTDOWN && countdownDurationMs > 0L) {
            raw.coerceAtMost(countdownDurationMs)
        } else {
            raw
        }
    }

    fun remainingMs(): Long {
        if (mode != TimerMode.COUNTDOWN) return 0L
        return (countdownDurationMs - currentElapsedMs()).coerceAtLeast(0L)
    }

    fun countdownProgress(): Float {
        if (mode != TimerMode.COUNTDOWN) return 0f
        return TimeFormatter.calculateCountdownProgress(currentElapsedMs(), countdownDurationMs)
    }

    fun snapshot(): TimerSnapshot {
        val elapsed = currentElapsedMs()
        val remaining = if (mode == TimerMode.COUNTDOWN) {
            (countdownDurationMs - elapsed).coerceAtLeast(0L)
        } else {
            0L
        }
        val progress = if (mode == TimerMode.COUNTDOWN) {
            TimeFormatter.calculateCountdownProgress(elapsed, countdownDurationMs)
        } else {
            0f
        }
        return TimerSnapshot(
            status = status,
            mode = mode,
            elapsedMs = elapsed,
            remainingMs = remaining,
            countdownDurationMs = countdownDurationMs,
            countdownProgress = progress
        )
    }

    private fun checkCountdownExpiration() {
        if (status != TimerStatus.RUNNING || mode != TimerMode.COUNTDOWN) return
        val start = segmentStartMs ?: return
        val elapsed = accumulatedMs + (timeProvider.elapsedRealtimeMs() - start).coerceAtLeast(0L)
        if (elapsed >= countdownDurationMs) {
            accumulatedMs = countdownDurationMs
            segmentStartMs = null
            status = TimerStatus.FINISHED
        }
    }
}
