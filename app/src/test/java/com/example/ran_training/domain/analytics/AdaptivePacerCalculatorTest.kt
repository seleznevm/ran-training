package com.example.ran_training.domain.analytics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptivePacerCalculatorTest {

    private val calculator = AdaptivePacerCalculator()

    @Test
    fun zeroErrors_increasesPaceByTenth() {
        val result = calculator.calculateNextPace(currentPace = 1.5f, errorCount = 0)
        assertEquals(1.6f, result.newPace, 0.001f)
        assertEquals(0.1f, result.delta, 0.001f)
        assertTrue(result.changed)
    }

    @Test
    fun threeOrMoreErrors_decreasesPaceByTenth() {
        val result = calculator.calculateNextPace(currentPace = 1.5f, errorCount = 3)
        assertEquals(1.4f, result.newPace, 0.001f)
        assertEquals(-0.1f, result.delta, 0.001f)
        assertTrue(result.changed)
    }

    @Test
    fun oneOrTwoErrors_keepsPaceSteady() {
        val result = calculator.calculateNextPace(currentPace = 1.5f, errorCount = 2)
        assertEquals(1.5f, result.newPace, 0.001f)
        assertFalse(result.changed)
    }

    @Test
    fun clampsWithinMinAndMaxBounds() {
        val atMax = calculator.calculateNextPace(currentPace = 4.0f, errorCount = 0)
        assertEquals(4.0f, atMax.newPace, 0.001f)
        assertFalse(atMax.changed)

        val atMin = calculator.calculateNextPace(currentPace = 0.5f, errorCount = 5)
        assertEquals(0.5f, atMin.newPace, 0.001f)
        assertFalse(atMin.changed)
    }
}
