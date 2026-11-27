package com.nexalarm.app.service

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeActivityMathTest {

    @Test
    fun remainingSecondsUsesWallClockAndStopsAtZero() {
        assertEquals(7, TimeActivityMath.remainingSeconds(10, 1_000L, 4_500L))
        assertEquals(0, TimeActivityMath.remainingSeconds(10, 1_000L, 20_000L))
    }

    @Test
    fun elapsedMillisIncludesAccumulatedTime() {
        assertEquals(7_500L, TimeActivityMath.elapsedMillis(5_000L, 10_000L, 12_500L))
    }

    @Test
    fun currentLapSubtractsPreviousLaps() {
        assertEquals(2_500L, TimeActivityMath.currentLapMillis(10_000L, listOf(3_000L, 4_500L)))
    }
}
