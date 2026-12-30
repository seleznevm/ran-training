package com.example.ran_training.data.timer

import android.os.SystemClock
import com.example.ran_training.domain.timer.TimeProvider

/**
 * Android implementation of [TimeProvider] backed by [SystemClock.elapsedRealtime]
 * for drift-free monotonic session timing.
 */
class AndroidTimeProvider : TimeProvider {
    override fun elapsedRealtimeMs(): Long = SystemClock.elapsedRealtime()

    override fun currentTimeMillis(): Long = System.currentTimeMillis()
}
