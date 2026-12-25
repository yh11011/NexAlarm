package com.nexalarm.app.widget

import com.nexalarm.app.data.model.AlarmEntity
import com.nexalarm.app.data.model.FolderEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetSnapshotMathTest {

    @Test
    fun `selectNextAlarm ignores deleted alarms and disabled folders`() {
        val now = 1_000_000L
        val folders = mapOf(
            10L to FolderEntity(id = 10L, name = "Work", isEnabled = false),
            20L to FolderEntity(id = 20L, name = "Home", isEnabled = true),
        )
        val alarms = listOf(
            AlarmEntity(id = 1L, hour = 6, minute = 0, title = "Deleted", isEnabled = true, isDeleted = true),
            AlarmEntity(id = 2L, hour = 6, minute = 30, title = "GroupOff", isEnabled = true, folderId = 10L),
            AlarmEntity(id = 3L, hour = 7, minute = 0, title = "Disabled", isEnabled = false, folderId = 20L),
            AlarmEntity(id = 4L, hour = 7, minute = 30, title = "WakeUp", isEnabled = true, folderId = 20L),
            AlarmEntity(id = 5L, hour = 8, minute = 0, title = "Later", isEnabled = true),
        )

        val next = WidgetSnapshotMath.selectNextAlarm(
            alarms = alarms,
            foldersById = folders,
            nowMs = now,
            isEnglish = false,
            triggerTimeProvider = { alarm -> now + alarm.id * 3_600_000L },
        )

        assertNotNull(next)
        assertEquals(4L, next!!.alarmId)
        assertEquals("07:30", next.timeText)
        assertEquals("WakeUp", next.title)
        assertEquals("4 小時後", next.countdownText)
    }

    @Test
    fun `selectNextAlarm returns null when no active future alarm exists`() {
        val now = 5_000_000L
        val alarms = listOf(
            AlarmEntity(id = 1L, hour = 7, minute = 0, isEnabled = false),
            AlarmEntity(id = 2L, hour = 8, minute = 0, isEnabled = true),
        )

        val next = WidgetSnapshotMath.selectNextAlarm(
            alarms = alarms,
            foldersById = emptyMap(),
            nowMs = now,
            isEnglish = true,
            triggerTimeProvider = { now - 1000L },
        )

        assertNull(next)
    }

    @Test
    fun `formatCountdown formats minutes hours and days in zh and en`() {
        assertEquals("15 分鐘後", WidgetSnapshotMath.formatCountdown(15 * 60_000L, isEnglish = false))
        assertEquals("2 小時 30 分後", WidgetSnapshotMath.formatCountdown((2 * 60 + 30) * 60_000L, isEnglish = false))
        assertEquals("1 天 2 小時後", WidgetSnapshotMath.formatCountdown((26 * 60) * 60_000L, isEnglish = false))

        assertEquals("in 15m", WidgetSnapshotMath.formatCountdown(15 * 60_000L, isEnglish = true))
        assertEquals("in 2h 30m", WidgetSnapshotMath.formatCountdown((2 * 60 + 30) * 60_000L, isEnglish = true))
        assertEquals("in 1d 2h", WidgetSnapshotMath.formatCountdown((26 * 60) * 60_000L, isEnglish = true))
    }

    @Test
    fun `computeTimerSnapshot distinguishes running paused and idle states`() {
        val now = 100_000L
        val running = WidgetSnapshotMath.computeTimerSnapshot(
            totalSec = 900,
            savedRemainingSec = 900,
            isRunning = true,
            isFinished = false,
            startedAtMs = now - 60_000L,
            nowMs = now,
        )
        assertTrue(running.isActive)
        assertTrue(running.isRunning)
        assertFalse(running.isPaused)
        assertEquals(840, running.remainingSec)

        val paused = WidgetSnapshotMath.computeTimerSnapshot(
            totalSec = 900,
            savedRemainingSec = 420,
            isRunning = false,
            isFinished = false,
            startedAtMs = 0L,
            nowMs = now,
        )
        assertTrue(paused.isActive)
        assertFalse(paused.isRunning)
        assertTrue(paused.isPaused)
        assertEquals("07:00", WidgetSnapshotMath.formatTimerClock(paused.remainingSec))

        val idle = WidgetSnapshotMath.computeTimerSnapshot(
            totalSec = 900,
            savedRemainingSec = 0,
            isRunning = false,
            isFinished = false,
            startedAtMs = 0L,
            nowMs = now,
        )
        assertFalse(idle.isActive)
    }

    @Test
    fun `WidgetConfig clamps alpha and sanitizes nap presets`() {
        val config = WidgetConfig(
            backgroundAlphaPercent = 180,
            napPresetsMinutes = listOf(-5, 15, 15, 30, 45, 90),
        )
        assertEquals(100, config.clampedAlphaPercent)
        assertEquals(listOf(15, 30, 45), config.effectivePresets)
    }
}
