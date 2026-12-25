package com.nexalarm.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LiveUpdateSpecTest {

    @Test
    fun alarmChipTextShowsTimeWhenNoCustomLabel() {
        assertEquals(
            "07:30",
            LiveUpdateSpec.resolveAlarmChipText(
                timeText = "07:30",
                customLabel = null,
                meetingModeActive = false,
            ),
        )
    }

    @Test
    fun alarmChipTextPrefersVeryShortPlainTitle() {
        assertEquals(
            "吃藥",
            LiveUpdateSpec.resolveAlarmChipText(
                timeText = "08:00",
                customLabel = "吃藥",
                meetingModeActive = false,
            ),
        )
        assertEquals(
            "起床打卡",
            LiveUpdateSpec.resolveAlarmChipText(
                timeText = "08:00",
                customLabel = "起床打卡",
                meetingModeActive = false,
            ),
        )
    }

    @Test
    fun alarmChipTextFallsBackToTimeForLongOrGroupedLabel() {
        assertEquals(
            "09:15",
            LiveUpdateSpec.resolveAlarmChipText(
                timeText = "09:15",
                customLabel = "週會準備簡報",
                meetingModeActive = false,
            ),
        )
        assertEquals(
            "09:15",
            LiveUpdateSpec.resolveAlarmChipText(
                timeText = "09:15",
                customLabel = "吃藥 (早)",
                meetingModeActive = false,
            ),
        )
    }

    @Test
    fun alarmChipTextShowsMutedInMeetingMode() {
        assertEquals(
            "靜音",
            LiveUpdateSpec.resolveAlarmChipText(
                timeText = "10:00",
                customLabel = "吃藥",
                meetingModeActive = true,
            ),
        )
    }

    @Test
    fun alarmChipTextNeverExceedsMaxLength() {
        val result = LiveUpdateSpec.resolveAlarmChipText(
            timeText = "12:34:56:78",
            customLabel = null,
            meetingModeActive = false,
        )
        assertTrue(result.length <= LiveUpdateSpec.MAX_CHIP_TEXT_LENGTH)
    }

    @Test
    fun timerChipTextIsNullWhileRunningToPreserveChronometer() {
        assertNull(LiveUpdateSpec.resolveTimerChipText(remainingSeconds = 120, running = true))
        assertNull(LiveUpdateSpec.resolveTimerChipText(remainingSeconds = 0, running = false))
    }

    @Test
    fun timerChipTextShowsRemainingTimeWhileRunningWhenOemRequiresExplicitChip() {
        assertEquals(
            "02:00",
            LiveUpdateSpec.resolveTimerChipText(
                remainingSeconds = 120,
                running = true,
                showChipWhenRunning = true,
            ),
        )
        assertNull(
            LiveUpdateSpec.resolveTimerChipText(
                remainingSeconds = 0,
                running = true,
                showChipWhenRunning = true,
            ),
        )
    }

    @Test
    fun timerChipTextFormatsPausedRemainingTimeWithinChipLimit() {
        assertEquals("04:32", LiveUpdateSpec.resolveTimerChipText(remainingSeconds = 272, running = false))
        assertEquals("1:05:09", LiveUpdateSpec.resolveTimerChipText(remainingSeconds = 3909, running = false))
        val longDuration = LiveUpdateSpec.resolveTimerChipText(remainingSeconds = 36_060, running = false)
        assertEquals("10h01m", longDuration)
        assertTrue((longDuration ?: "").length <= LiveUpdateSpec.MAX_CHIP_TEXT_LENGTH)
    }

    @Test
    fun stopwatchChipTextIsNullWhileRunningAndFormattedWhenPaused() {
        assertNull(LiveUpdateSpec.resolveStopwatchChipText(elapsedMillis = 12_000L, running = true))
        assertNull(LiveUpdateSpec.resolveStopwatchChipText(elapsedMillis = 0L, running = false))
        assertEquals("00:01", LiveUpdateSpec.resolveStopwatchChipText(elapsedMillis = 400L, running = false))
        assertEquals("01:23", LiveUpdateSpec.resolveStopwatchChipText(elapsedMillis = 83_000L, running = false))
    }

    @Test
    fun stopwatchChipTextShowsElapsedTimeWhileRunningWhenOemRequiresExplicitChip() {
        assertEquals(
            "00:00",
            LiveUpdateSpec.resolveStopwatchChipText(
                elapsedMillis = 0L,
                running = true,
                showChipWhenRunning = true,
            ),
        )
        assertEquals(
            "00:12",
            LiveUpdateSpec.resolveStopwatchChipText(
                elapsedMillis = 12_400L,
                running = true,
                showChipWhenRunning = true,
            ),
        )
        assertEquals(
            "1:01:01",
            LiveUpdateSpec.resolveStopwatchChipText(
                elapsedMillis = 3_661_000L,
                running = true,
                showChipWhenRunning = true,
            ),
        )
    }

    @Test
    fun oemRunningChipPolicyMatchesXiaomiFamilyAndThrottlesByScreenState() {
        assertTrue(LiveUpdateSpec.requiresExplicitRunningChipText(manufacturer = "Xiaomi", brand = "Xiaomi"))
        assertTrue(LiveUpdateSpec.requiresExplicitRunningChipText(manufacturer = "Xiaomi", brand = "Redmi"))
        assertTrue(LiveUpdateSpec.requiresExplicitRunningChipText(manufacturer = "POCO", brand = "poco"))
        assertFalse(LiveUpdateSpec.requiresExplicitRunningChipText(manufacturer = "Google", brand = "google"))
        assertFalse(LiveUpdateSpec.requiresExplicitRunningChipText(manufacturer = "samsung", brand = "samsung"))
        assertFalse(LiveUpdateSpec.requiresExplicitRunningChipText(manufacturer = null, brand = null))

        assertEquals(
            LiveUpdateSpec.RUNNING_CHIP_INTERACTIVE_TICK_INTERVAL_MS,
            LiveUpdateSpec.computeRunningChipTickIntervalMs(isInteractive = true),
        )
        assertEquals(
            LiveUpdateSpec.RUNNING_CHIP_SCREEN_OFF_TICK_INTERVAL_MS,
            LiveUpdateSpec.computeRunningChipTickIntervalMs(isInteractive = false),
        )

        assertFalse(
            LiveUpdateSpec.shouldPostLiveUpdate(
                lastPostedProgress = 25,
                currentProgress = 25,
                lastPostedChipText = "00:45",
                currentChipText = "00:45",
            ),
        )
        assertTrue(
            LiveUpdateSpec.shouldPostLiveUpdate(
                lastPostedProgress = 25,
                currentProgress = 25,
                lastPostedChipText = "00:45",
                currentChipText = "00:44",
            ),
        )
        assertTrue(
            LiveUpdateSpec.shouldPostLiveUpdate(
                lastPostedProgress = 25,
                currentProgress = 26,
                lastPostedChipText = null,
                currentChipText = null,
            ),
        )
    }

    @Test
    fun timerProgressComputationAndThrottlingWorkAtBoundaries() {
        assertEquals(0, LiveUpdateSpec.computeTimerProgress(totalSeconds = 300, remainingSeconds = 300))
        assertEquals(50, LiveUpdateSpec.computeTimerProgress(totalSeconds = 300, remainingSeconds = 150))
        assertEquals(100, LiveUpdateSpec.computeTimerProgress(totalSeconds = 300, remainingSeconds = 0))
        assertEquals(100, LiveUpdateSpec.computeTimerProgress(totalSeconds = 0, remainingSeconds = 0))

        // +1 分鐘後總時長與剩餘時間同步增加，進度正確重算
        assertEquals(25, LiveUpdateSpec.computeTimerProgress(totalSeconds = 360, remainingSeconds = 270))

        assertEquals(
            LiveUpdateSpec.FAST_PROGRESS_TICK_INTERVAL_MS,
            LiveUpdateSpec.computeTimerProgressTickIntervalMs(60),
        )
        assertEquals(
            LiveUpdateSpec.NORMAL_PROGRESS_TICK_INTERVAL_MS,
            LiveUpdateSpec.computeTimerProgressTickIntervalMs(61),
        )

        assertTrue(LiveUpdateSpec.shouldPostProgressUpdate(lastPostedProgress = null, currentProgress = 0))
        assertFalse(LiveUpdateSpec.shouldPostProgressUpdate(lastPostedProgress = 25, currentProgress = 25))
        assertTrue(LiveUpdateSpec.shouldPostProgressUpdate(lastPostedProgress = 25, currentProgress = 26))
    }

    @Test
    fun formatSdkIntFullDistinguishesMinorVersionsAndLegacyApis() {
        assertEquals("n/a", LiveUpdateSpec.formatSdkIntFull(sdkInt = 35, sdkIntFull = null))
        assertEquals("36.0", LiveUpdateSpec.formatSdkIntFull(sdkInt = 36, sdkIntFull = 3_600_000))
        assertEquals("36.1", LiveUpdateSpec.formatSdkIntFull(sdkInt = 36, sdkIntFull = 3_600_001))
    }

    @Test
    fun runSafelyIsolatesRuntimeExceptionAndLinkageErrorWithoutBreakingCaller() {
        var captured: Throwable? = null
        val runtimeResult = LiveUpdateNotificationBridge.runSafely(
            operation = "test_runtime",
            onError = { captured = it },
        ) {
            throw IllegalStateException("simulated promotion failure")
        }
        assertFalse(runtimeResult)
        assertTrue(captured is IllegalStateException)

        captured = null
        val errorResult = LiveUpdateNotificationBridge.runSafely(
            operation = "test_error",
            onError = { captured = it },
        ) {
            throw NoSuchMethodError("simulated missing API on OEM ROM")
        }
        assertFalse(errorResult)
        assertTrue(captured is NoSuchMethodError)

        val okResult = LiveUpdateNotificationBridge.runSafely(operation = "test_ok") { }
        assertTrue(okResult)
    }

    @Test
    fun manifestDeclaresPostPromotedNotificationsPermission() {
        val candidates = listOf(
            File("src/main/AndroidManifest.xml"),
            File("app/src/main/AndroidManifest.xml"),
        )
        val manifest = candidates.firstOrNull { it.exists() }
            ?: error("AndroidManifest.xml not found from working directory ${File(".").absolutePath}")
        val content = manifest.readText()
        assertTrue(
            "AndroidManifest.xml must declare android.permission.POST_PROMOTED_NOTIFICATIONS",
            content.contains("android.permission.POST_PROMOTED_NOTIFICATIONS"),
        )
    }
}
