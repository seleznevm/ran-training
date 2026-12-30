package com.example.ran_training.domain.timer

import com.example.ran_training.domain.model.TimerMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SessionTimerTest {

    private lateinit var fakeTimeProvider: FakeTimeProvider
    private lateinit var timer: SessionTimer

    @Before
    fun setUp() {
        fakeTimeProvider = FakeTimeProvider(initialElapsedMs = 1_000L)
        timer = SessionTimer(fakeTimeProvider)
    }

    @Test
    fun stopwatch_startPauseResumeFinish_excludesPausedTime() {
        assertEquals(TimerStatus.IDLE, timer.currentStatus)

        timer.start(TimerMode.STOPWATCH)
        assertEquals(TimerStatus.RUNNING, timer.currentStatus)

        // Advance 2.5s while running
        fakeTimeProvider.advanceBy(2_500L)
        assertEquals(2_500L, timer.currentElapsedMs())

        // Pause and advance 10s -> must NOT be counted
        timer.pause()
        assertEquals(TimerStatus.PAUSED, timer.currentStatus)
        fakeTimeProvider.advanceBy(10_000L)
        assertEquals(2_500L, timer.currentElapsedMs())

        // Resume and advance 1.5s -> total 4.0s
        timer.resume()
        assertEquals(TimerStatus.RUNNING, timer.currentStatus)
        fakeTimeProvider.advanceBy(1_500L)
        assertEquals(4_000L, timer.currentElapsedMs())

        // Finish flushes active segment and locks elapsed time
        val finalElapsed = timer.finish()
        assertEquals(4_000L, finalElapsed)
        assertEquals(TimerStatus.FINISHED, timer.currentStatus)

        // Advancing clock after finish does not mutate elapsed time
        fakeTimeProvider.advanceBy(5_000L)
        assertEquals(4_000L, timer.currentElapsedMs())
    }

    @Test
    fun countdown_autoExpiresAndClampsToDuration() {
        timer.start(mode = TimerMode.COUNTDOWN, countdownDurationMs = 10_000L)
        assertEquals(TimerStatus.RUNNING, timer.currentStatus)
        assertEquals(10_000L, timer.remainingMs())

        fakeTimeProvider.advanceBy(4_000L)
        assertEquals(4_000L, timer.currentElapsedMs())
        assertEquals(6_000L, timer.remainingMs())
        assertEquals(0.4f, timer.countdownProgress(), 0.001f)

        // Pause during countdown should preserve remaining time
        timer.pause()
        fakeTimeProvider.advanceBy(20_000L)
        assertEquals(TimerStatus.PAUSED, timer.currentStatus)
        assertEquals(6_000L, timer.remainingMs())

        // Resume and advance past remaining 6s -> auto-expires
        timer.resume()
        fakeTimeProvider.advanceBy(8_500L)
        val snap = timer.snapshot()

        assertTrue(snap.isFinished)
        assertFalse(snap.isRunning)
        assertEquals(TimerStatus.FINISHED, snap.status)
        assertEquals(10_000L, snap.elapsedMs)
        assertEquals(0L, snap.remainingMs)
        assertEquals(1.0f, snap.countdownProgress, 0.001f)
    }

    @Test
    fun reset_returnsToIdleAndClearsAccumulatedTime() {
        timer.start(TimerMode.STOPWATCH)
        fakeTimeProvider.advanceBy(3_000L)
        timer.finish()
        assertEquals(3_000L, timer.currentElapsedMs())

        timer.reset()
        assertEquals(TimerStatus.IDLE, timer.currentStatus)
        assertEquals(0L, timer.currentElapsedMs())
    }

    private class FakeTimeProvider(initialElapsedMs: Long = 0L) : TimeProvider {
        private var elapsedMs: Long = initialElapsedMs
        private var wallMs: Long = 1_700_000_000_000L

        fun advanceBy(deltaMs: Long) {
            elapsedMs += deltaMs
            wallMs += deltaMs
        }

        override fun elapsedRealtimeMs(): Long = elapsedMs
        override fun currentTimeMillis(): Long = wallMs
    }
}
