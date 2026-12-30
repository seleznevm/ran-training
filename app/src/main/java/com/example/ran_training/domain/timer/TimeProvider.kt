package com.example.ran_training.domain.timer

/**
 * Abstraction over system clocks to enable high-precision monotonic timing
 * and deterministic unit testing.
 */
interface TimeProvider {
    /**
     * Monotonic elapsed time in milliseconds (maps to SystemClock.elapsedRealtime() on Android).
     * Unaffected by wall-clock adjustments or NTP jumps.
     */
    fun elapsedRealtimeMs(): Long

    /**
     * Wall-clock epoch time in milliseconds (maps to System.currentTimeMillis()).
     */
    fun currentTimeMillis(): Long
}
