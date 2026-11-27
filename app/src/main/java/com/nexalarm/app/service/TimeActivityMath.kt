package com.nexalarm.app.service

internal object TimeActivityMath {
    fun remainingSeconds(savedSeconds: Int, startedAtMs: Long, nowMs: Long): Int =
        (savedSeconds - ((nowMs - startedAtMs).coerceAtLeast(0L) / 1000L).toInt()).coerceAtLeast(0)

    fun elapsedMillis(accumulatedMs: Long, startedAtMs: Long, nowMs: Long): Long =
        accumulatedMs + (nowMs - startedAtMs).coerceAtLeast(0L)

    fun currentLapMillis(elapsedMs: Long, previousLaps: List<Long>): Long =
        (elapsedMs - previousLaps.sum()).coerceAtLeast(0L)
}
