package com.nexalarm.app.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveActivityForegroundPolicyTest {

    @Test
    fun timerLaunchPrecheckAvoidsForegroundServiceWhenFinishedOrIdleOrReset() {
        assertEquals(
            LiveActivityForegroundPolicy.LaunchMode.STOP_WITHOUT_FGS,
            LiveActivityForegroundPolicy.decideTimerLaunch(
                action = TimerLiveActivityService.ACTION_RESET,
                remainingSeconds = 120,
                isRunning = true,
                isFinished = false,
            ),
        )
        assertEquals(
            LiveActivityForegroundPolicy.LaunchMode.STOP_WITHOUT_FGS,
            LiveActivityForegroundPolicy.decideTimerLaunch(
                action = TimerLiveActivityService.ACTION_SYNC,
                remainingSeconds = 0,
                isRunning = false,
                isFinished = false,
            ),
        )
        assertEquals(
            LiveActivityForegroundPolicy.LaunchMode.STOP_WITHOUT_FGS,
            LiveActivityForegroundPolicy.decideTimerLaunch(
                action = TimerLiveActivityService.ACTION_TOGGLE,
                remainingSeconds = 0,
                isRunning = false,
                isFinished = true,
            ),
        )
        assertEquals(
            LiveActivityForegroundPolicy.LaunchMode.FINISH_WITHOUT_FGS,
            LiveActivityForegroundPolicy.decideTimerLaunch(
                action = TimerLiveActivityService.ACTION_SYNC,
                remainingSeconds = 0,
                isRunning = true,
                isFinished = false,
            ),
        )
        assertEquals(
            LiveActivityForegroundPolicy.LaunchMode.FINISH_WITHOUT_FGS,
            LiveActivityForegroundPolicy.decideTimerLaunch(
                action = TimerLiveActivityService.ACTION_TOGGLE,
                remainingSeconds = 0,
                isRunning = true,
                isFinished = false,
            ),
        )
    }

    @Test
    fun timerLaunchPrecheckStartsForegroundServiceWhenActiveOrAddingMinute() {
        assertEquals(
            LiveActivityForegroundPolicy.LaunchMode.START_FOREGROUND_SERVICE,
            LiveActivityForegroundPolicy.decideTimerLaunch(
                action = TimerLiveActivityService.ACTION_SYNC,
                remainingSeconds = 45,
                isRunning = true,
                isFinished = false,
            ),
        )
        assertEquals(
            LiveActivityForegroundPolicy.LaunchMode.START_FOREGROUND_SERVICE,
            LiveActivityForegroundPolicy.decideTimerLaunch(
                action = TimerLiveActivityService.ACTION_TOGGLE,
                remainingSeconds = 45,
                isRunning = false,
                isFinished = false,
            ),
        )
        assertEquals(
            LiveActivityForegroundPolicy.LaunchMode.START_FOREGROUND_SERVICE,
            LiveActivityForegroundPolicy.decideTimerLaunch(
                action = TimerLiveActivityService.ACTION_ADD_MINUTE,
                remainingSeconds = 0,
                isRunning = false,
                isFinished = true,
            ),
        )
    }

    @Test
    fun timerServiceHandlingFulfillsForegroundContractBeforeEarlyExit() {
        val expiredFromFgs = LiveActivityForegroundPolicy.decideTimerServiceHandling(
            action = null,
            remainingSeconds = 0,
            isRunning = false,
            isFinished = false,
            notificationDismissedByUser = false,
            startedAsForeground = true,
        )
        assertEquals(
            LiveActivityForegroundPolicy.TimerServiceHandling.FinishAndStop(
                LiveActivityForegroundPolicy.ForegroundExitAction.START_FOREGROUND_THEN_DETACH,
            ),
            expiredFromFgs,
        )

        val finishedFromNonFgs = LiveActivityForegroundPolicy.decideTimerServiceHandling(
            action = null,
            remainingSeconds = 0,
            isRunning = false,
            isFinished = true,
            notificationDismissedByUser = false,
            startedAsForeground = false,
        )
        assertEquals(
            LiveActivityForegroundPolicy.TimerServiceHandling.FinishAndStop(
                LiveActivityForegroundPolicy.ForegroundExitAction.NONE,
            ),
            finishedFromNonFgs,
        )

        val resetFromFgs = LiveActivityForegroundPolicy.decideTimerServiceHandling(
            action = TimerLiveActivityService.ACTION_RESET,
            remainingSeconds = 10,
            isRunning = true,
            isFinished = false,
            notificationDismissedByUser = false,
            startedAsForeground = true,
        )
        assertEquals(
            LiveActivityForegroundPolicy.TimerServiceHandling.ResetAndStop(
                LiveActivityForegroundPolicy.ForegroundExitAction.START_FOREGROUND_THEN_REMOVE,
            ),
            resetFromFgs,
        )

        val dismissedButStartedAsFgs = LiveActivityForegroundPolicy.decideTimerServiceHandling(
            action = null,
            remainingSeconds = 60,
            isRunning = true,
            isFinished = false,
            notificationDismissedByUser = true,
            startedAsForeground = true,
        )
        assertTrue(dismissedButStartedAsFgs is LiveActivityForegroundPolicy.TimerServiceHandling.RunForeground)
        val runFgs = dismissedButStartedAsFgs as LiveActivityForegroundPolicy.TimerServiceHandling.RunForeground
        assertTrue(runFgs.postForegroundNotification)
        assertTrue(runFgs.scheduleCompletionAndTicker)

        val dismissedAndNotFgs = LiveActivityForegroundPolicy.decideTimerServiceHandling(
            action = null,
            remainingSeconds = 60,
            isRunning = true,
            isFinished = false,
            notificationDismissedByUser = true,
            startedAsForeground = false,
        ) as LiveActivityForegroundPolicy.TimerServiceHandling.RunForeground
        assertFalse(dismissedAndNotFgs.postForegroundNotification)
        assertTrue(dismissedAndNotFgs.scheduleCompletionAndTicker)
    }

    @Test
    fun stopwatchLaunchPrecheckAvoidsForegroundServiceWhenIdleOrReset() {
        assertEquals(
            LiveActivityForegroundPolicy.LaunchMode.STOP_WITHOUT_FGS,
            LiveActivityForegroundPolicy.decideStopwatchLaunch(
                action = StopwatchLiveActivityService.ACTION_SYNC,
                elapsedMillis = 0L,
                isRunning = false,
            ),
        )
        assertEquals(
            LiveActivityForegroundPolicy.LaunchMode.STOP_WITHOUT_FGS,
            LiveActivityForegroundPolicy.decideStopwatchLaunch(
                action = StopwatchLiveActivityService.ACTION_RESET,
                elapsedMillis = 5_000L,
                isRunning = true,
            ),
        )
        assertEquals(
            LiveActivityForegroundPolicy.LaunchMode.START_FOREGROUND_SERVICE,
            LiveActivityForegroundPolicy.decideStopwatchLaunch(
                action = StopwatchLiveActivityService.ACTION_SYNC,
                elapsedMillis = 0L,
                isRunning = true,
            ),
        )
        assertEquals(
            LiveActivityForegroundPolicy.LaunchMode.START_FOREGROUND_SERVICE,
            LiveActivityForegroundPolicy.decideStopwatchLaunch(
                action = StopwatchLiveActivityService.ACTION_SYNC,
                elapsedMillis = 2_500L,
                isRunning = false,
            ),
        )
    }

    @Test
    fun stopwatchServiceHandlingFulfillsForegroundContractBeforeStoppingIdle() {
        val idleFromFgs = LiveActivityForegroundPolicy.decideStopwatchServiceHandling(
            action = null,
            elapsedMillis = 0L,
            isRunning = false,
            notificationDismissedByUser = false,
            startedAsForeground = true,
        )
        assertEquals(
            LiveActivityForegroundPolicy.StopwatchServiceHandling.StopIdle(
                LiveActivityForegroundPolicy.ForegroundExitAction.START_FOREGROUND_THEN_REMOVE,
            ),
            idleFromFgs,
        )

        val idleFromRegularStart = LiveActivityForegroundPolicy.decideStopwatchServiceHandling(
            action = null,
            elapsedMillis = 0L,
            isRunning = false,
            notificationDismissedByUser = false,
            startedAsForeground = false,
        )
        assertEquals(
            LiveActivityForegroundPolicy.StopwatchServiceHandling.StopIdle(
                LiveActivityForegroundPolicy.ForegroundExitAction.NONE,
            ),
            idleFromRegularStart,
        )

        val resetFromFgs = LiveActivityForegroundPolicy.decideStopwatchServiceHandling(
            action = StopwatchLiveActivityService.ACTION_RESET,
            elapsedMillis = 1_000L,
            isRunning = true,
            notificationDismissedByUser = false,
            startedAsForeground = true,
        )
        assertEquals(
            LiveActivityForegroundPolicy.StopwatchServiceHandling.ResetAndStop(
                LiveActivityForegroundPolicy.ForegroundExitAction.START_FOREGROUND_THEN_REMOVE,
            ),
            resetFromFgs,
        )

        val runningAfterDismissedWithFgs = LiveActivityForegroundPolicy.decideStopwatchServiceHandling(
            action = null,
            elapsedMillis = 3_000L,
            isRunning = true,
            notificationDismissedByUser = true,
            startedAsForeground = true,
        ) as LiveActivityForegroundPolicy.StopwatchServiceHandling.RunForeground
        assertTrue(runningAfterDismissedWithFgs.postForegroundNotification)
        assertTrue(runningAfterDismissedWithFgs.startChipTicker)
    }
}
