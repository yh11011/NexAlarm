package com.nexalarm.app.service

/**
 * 計時器與碼錶前景服務（Android 12+）啟動預檢與早退契約的純 Kotlin 決策。
 * 兩層防護：
 * 1. 呼叫端（sync / WidgetActionReceiver）：無進行中工作或僅需結束／重置時，不呼叫 startForegroundService。
 * 2. 服務端（onStartCommand / refresh）：凡經由 startForegroundService 啟動的入口，
 *    任何提早結束分支皆先滿足 startForeground 契約再停止，徹底杜絕 ForegroundServiceDidNotStartInTimeException。
 */
object LiveActivityForegroundPolicy {

    enum class LaunchMode {
        /** 確實需要前台通知與持續追蹤，改走 startForegroundService */
        START_FOREGROUND_SERVICE,
        /** 計時器已倒數歸零但尚未標記完成：不走 FGS，直接落地完成狀態並停止服務 */
        FINISH_WITHOUT_FGS,
        /** 無進行中任務、已完成或僅需重置：不走 FGS，直接清理與停止服務 */
        STOP_WITHOUT_FGS,
    }

    enum class ForegroundExitAction {
        /** 非 startForegroundService 啟動，無須補呼 startForeground */
        NONE,
        /** 須先呼叫 startForeground 再 stopForeground(REMOVE) 並停止 */
        START_FOREGROUND_THEN_REMOVE,
        /** 須先呼叫 startForeground 再 stopForeground(DETACH) 保留完成通知並停止 */
        START_FOREGROUND_THEN_DETACH,
    }

    sealed interface TimerServiceHandling {
        data class RunForeground(
            val postForegroundNotification: Boolean,
            val scheduleCompletionAndTicker: Boolean,
        ) : TimerServiceHandling

        data class FinishAndStop(
            val foregroundContract: ForegroundExitAction,
        ) : TimerServiceHandling

        data class ResetAndStop(
            val foregroundContract: ForegroundExitAction,
        ) : TimerServiceHandling

        data class DismissNotificationOnly(
            val mustFulfillForegroundContractFirst: Boolean,
        ) : TimerServiceHandling
    }

    sealed interface StopwatchServiceHandling {
        data class RunForeground(
            val postForegroundNotification: Boolean,
            val startChipTicker: Boolean,
        ) : StopwatchServiceHandling

        data class StopIdle(
            val foregroundContract: ForegroundExitAction,
        ) : StopwatchServiceHandling

        data class ResetAndStop(
            val foregroundContract: ForegroundExitAction,
        ) : StopwatchServiceHandling

        data class DismissNotificationOnly(
            val mustFulfillForegroundContractFirst: Boolean,
        ) : StopwatchServiceHandling
    }

    /**
     * 計時器呼叫端啟動預檢（供 TimerLiveActivityService.sync 與 WidgetActionReceiver 使用）。
     */
    fun decideTimerLaunch(
        action: String,
        remainingSeconds: Int,
        isRunning: Boolean,
        isFinished: Boolean,
    ): LaunchMode = when (action) {
        TimerLiveActivityService.ACTION_RESET -> LaunchMode.STOP_WITHOUT_FGS
        TimerLiveActivityService.ACTION_ADD_MINUTE -> LaunchMode.START_FOREGROUND_SERVICE
        TimerLiveActivityService.ACTION_TOGGLE,
        TimerLiveActivityService.ACTION_SYNC,
        -> when {
            isFinished -> LaunchMode.STOP_WITHOUT_FGS
            remainingSeconds <= 0 && isRunning -> LaunchMode.FINISH_WITHOUT_FGS
            remainingSeconds <= 0 -> LaunchMode.STOP_WITHOUT_FGS
            else -> LaunchMode.START_FOREGROUND_SERVICE
        }
        else -> if (!isFinished && remainingSeconds > 0) {
            LaunchMode.START_FOREGROUND_SERVICE
        } else {
            LaunchMode.STOP_WITHOUT_FGS
        }
    }

    /**
     * 碼錶呼叫端啟動預檢（供 StopwatchLiveActivityService.sync 使用）。
     */
    fun decideStopwatchLaunch(
        action: String,
        elapsedMillis: Long,
        isRunning: Boolean,
    ): LaunchMode = when (action) {
        StopwatchLiveActivityService.ACTION_RESET -> LaunchMode.STOP_WITHOUT_FGS
        StopwatchLiveActivityService.ACTION_TOGGLE -> {
            if (!isRunning || elapsedMillis > 0L) {
                LaunchMode.START_FOREGROUND_SERVICE
            } else {
                LaunchMode.STOP_WITHOUT_FGS
            }
        }
        StopwatchLiveActivityService.ACTION_LAP,
        StopwatchLiveActivityService.ACTION_SYNC,
        -> {
            if (isRunning || elapsedMillis > 0L) {
                LaunchMode.START_FOREGROUND_SERVICE
            } else {
                LaunchMode.STOP_WITHOUT_FGS
            }
        }
        else -> if (isRunning || elapsedMillis > 0L) {
            LaunchMode.START_FOREGROUND_SERVICE
        } else {
            LaunchMode.STOP_WITHOUT_FGS
        }
    }

    /**
     * 計時器服務端早退與前景契約判斷。
     */
    fun decideTimerServiceHandling(
        action: String?,
        remainingSeconds: Int,
        isRunning: Boolean,
        isFinished: Boolean,
        notificationDismissedByUser: Boolean,
        startedAsForeground: Boolean,
    ): TimerServiceHandling {
        if (action == TimerLiveActivityService.ACTION_RESET) {
            return TimerServiceHandling.ResetAndStop(
                foregroundContract = if (startedAsForeground) {
                    ForegroundExitAction.START_FOREGROUND_THEN_REMOVE
                } else {
                    ForegroundExitAction.NONE
                },
            )
        }
        if (action == TimerLiveActivityService.ACTION_NOTIFICATION_DISMISSED) {
            return TimerServiceHandling.DismissNotificationOnly(
                mustFulfillForegroundContractFirst = startedAsForeground,
            )
        }

        val activeRunning = isRunning && remainingSeconds > 0 && !isFinished
        if (isFinished || (!activeRunning && remainingSeconds <= 0)) {
            return TimerServiceHandling.FinishAndStop(
                foregroundContract = if (startedAsForeground) {
                    ForegroundExitAction.START_FOREGROUND_THEN_DETACH
                } else {
                    ForegroundExitAction.NONE
                },
            )
        }

        val postForeground = !notificationDismissedByUser || startedAsForeground
        return TimerServiceHandling.RunForeground(
            postForegroundNotification = postForeground,
            scheduleCompletionAndTicker = activeRunning,
        )
    }

    /**
     * 碼錶服務端早退與前景契約判斷。
     */
    fun decideStopwatchServiceHandling(
        action: String?,
        elapsedMillis: Long,
        isRunning: Boolean,
        notificationDismissedByUser: Boolean,
        startedAsForeground: Boolean,
    ): StopwatchServiceHandling {
        if (action == StopwatchLiveActivityService.ACTION_RESET) {
            return StopwatchServiceHandling.ResetAndStop(
                foregroundContract = if (startedAsForeground) {
                    ForegroundExitAction.START_FOREGROUND_THEN_REMOVE
                } else {
                    ForegroundExitAction.NONE
                },
            )
        }
        if (action == StopwatchLiveActivityService.ACTION_NOTIFICATION_DISMISSED) {
            return StopwatchServiceHandling.DismissNotificationOnly(
                mustFulfillForegroundContractFirst = startedAsForeground,
            )
        }

        if (!isRunning && elapsedMillis <= 0L) {
            return StopwatchServiceHandling.StopIdle(
                foregroundContract = if (startedAsForeground) {
                    ForegroundExitAction.START_FOREGROUND_THEN_REMOVE
                } else {
                    ForegroundExitAction.NONE
                },
            )
        }

        val postForeground = !notificationDismissedByUser || startedAsForeground
        return StopwatchServiceHandling.RunForeground(
            postForegroundNotification = postForeground,
            startChipTicker = isRunning && postForeground,
        )
    }
}
