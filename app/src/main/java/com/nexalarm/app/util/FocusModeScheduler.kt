package com.nexalarm.app.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.TileService
import android.util.Log
import com.nexalarm.app.data.SettingsManager
import com.nexalarm.app.data.model.FocusSchedule
import com.nexalarm.app.receiver.FocusModeReceiver
import com.nexalarm.app.service.AlarmService
import com.nexalarm.app.service.MeetingModeTileService
import java.util.Date
import java.util.TimeZone

/**
 * 專注模式自動排程與狀態同步控制器
 *
 * 負責：
 * 1. 根據排程清單計算下一次自動開／關時間並透過 AlarmManager 排程
 * 2. 在排程觸發、開機、時區變更、App 啟動或鬧鐘響鈴前同步最新狀態（保留手動覆蓋語意）
 * 3. 同步 AlarmService（即時靜音正在響鈴的鬧鐘）與 Quick Settings 磚片顯示
 */
object FocusModeScheduler {

    const val ACTION_FOCUS_MODE_TRANSITION = "com.nexalarm.app.FOCUS_MODE_TRANSITION"
    const val EXTRA_EXPECTED_TRIGGER_MS = "expected_trigger_ms"
    private const val REQUEST_CODE_FOCUS_TRANSITION = 900_001
    private const val TAG = "FocusModeScheduler"

    private fun resolveTimeZone(settingsManager: SettingsManager): TimeZone {
        val tzId = settingsManager.timeZoneId
        return if (tzId.isNullOrBlank()) TimeZone.getDefault() else TimeZone.getTimeZone(tzId)
    }

    /**
     * 使用者手動切換專注模式開關（來自設定頁或快速設定磚片）。
     */
    fun setManualFocusMode(context: Context, enabled: Boolean, nowMillis: Long = System.currentTimeMillis()) {
        val appContext = context.applicationContext
        val settings = SettingsManager(appContext)
        settings.isMeetingMode = enabled
        settings.focusLastEvaluatedAt = nowMillis
        AlarmService.syncMeetingMode(appContext)
        requestTileRefresh(appContext)
        scheduleNextTransition(appContext, settings, nowMillis)
    }

    /**
     * 更新專注模式排程清單：
     * 若目前時刻的排程覆蓋狀態因編輯而改變，立即同步開關；並重新排程下一次自動切換。
     */
    fun updateSchedules(
        context: Context,
        newSchedules: List<FocusSchedule>,
        nowMillis: Long = System.currentTimeMillis(),
    ): Boolean {
        val appContext = context.applicationContext
        val settings = SettingsManager(appContext)
        val timeZone = resolveTimeZone(settings)
        val oldSchedules = settings.focusSchedules

        val wasActiveBySchedule = FocusScheduleEngine.isAnyScheduleActive(oldSchedules, nowMillis, timeZone)
        val isNowActiveBySchedule = FocusScheduleEngine.isAnyScheduleActive(newSchedules, nowMillis, timeZone)

        settings.focusSchedules = newSchedules
        settings.focusLastEvaluatedAt = nowMillis

        if (isNowActiveBySchedule != wasActiveBySchedule) {
            settings.isMeetingMode = isNowActiveBySchedule
            AlarmService.syncMeetingMode(appContext)
            requestTileRefresh(appContext)
        }

        scheduleNextTransition(appContext, settings, nowMillis)
        return settings.isMeetingMode
    }

    /**
     * 檢查自上次評估以來是否跨越了排程邊界；若是則更新專注模式狀態並同步鬧鐘服務／磚片。
     * 適合在 AlarmService 響鈴前、TimerScreen 結束前、QS 磚片展開時快速呼叫。
     */
    fun syncIfNeeded(context: Context, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val appContext = context.applicationContext
        val settings = SettingsManager(appContext)
        val schedules = settings.focusSchedules
        if (schedules.none { it.isEnabled && it.isValid }) {
            return settings.isMeetingMode
        }

        val timeZone = resolveTimeZone(settings)
        val previous = settings.isMeetingMode
        val resolved = FocusScheduleEngine.resolveEffectiveState(
            currentManualState = previous,
            lastEvaluatedAtMillis = settings.focusLastEvaluatedAt,
            schedules = schedules,
            nowMillis = nowMillis,
            timeZone = timeZone,
        )

        val recentBoundary = FocusScheduleEngine.mostRecentBoundaryAtOrBefore(schedules, nowMillis, timeZone)
        if (recentBoundary != null && recentBoundary > settings.focusLastEvaluatedAt) {
            settings.isMeetingMode = resolved
            settings.focusLastEvaluatedAt = nowMillis
            if (resolved != previous) {
                AlarmService.syncMeetingMode(appContext)
                requestTileRefresh(appContext)
            }
            scheduleNextTransition(appContext, settings, nowMillis)
        }
        return settings.isMeetingMode
    }

    /**
     * 處理來自 AlarmManager 的排程切換廣播。
     * 套用提早觸發寬限（避免系統提早數十毫秒觸發導致漏判結束邊界）後同步狀態並排程下一筆切換。
     */
    fun handleScheduledTransition(
        context: Context,
        expectedTriggerMs: Long,
        nowMillis: Long = System.currentTimeMillis(),
    ): Boolean {
        val appContext = context.applicationContext
        val settings = SettingsManager(appContext)
        val effectiveNow = FocusScheduleEngine.effectiveNowForScheduledTrigger(nowMillis, expectedTriggerMs)
        val active = syncIfNeeded(appContext, effectiveNow)
        scheduleNextTransition(appContext, settings, effectiveNow)
        return active
    }

    /**
     * 同步狀態並重新向 AlarmManager 註冊下一次切換點。
     * 用於排程觸發、開機、時區變更、App 啟動等時機。
     */
    fun syncAndSchedule(context: Context, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val appContext = context.applicationContext
        val settings = SettingsManager(appContext)
        val active = syncIfNeeded(appContext, nowMillis)
        scheduleNextTransition(appContext, settings, nowMillis)
        return active
    }

    /**
     * 取得下一次自動排程切換資訊（供設定頁顯示摘要）。
     */
    fun getNextTransition(
        context: Context,
        nowMillis: Long = System.currentTimeMillis(),
    ): FocusScheduleEngine.ScheduledTransition? {
        val settings = SettingsManager(context.applicationContext)
        val timeZone = resolveTimeZone(settings)
        return FocusScheduleEngine.nextTransitionAfter(settings.focusSchedules, nowMillis, timeZone)
    }

    /**
     * 判斷目前時刻是否位於任一啟用排程時段內（供 UI 顯示「排程生效中」提示）。
     */
    fun isCurrentlyInScheduledWindow(
        context: Context,
        nowMillis: Long = System.currentTimeMillis(),
    ): Boolean {
        val settings = SettingsManager(context.applicationContext)
        val timeZone = resolveTimeZone(settings)
        return FocusScheduleEngine.isAnyScheduleActive(settings.focusSchedules, nowMillis, timeZone)
    }

    private fun scheduleNextTransition(
        context: Context,
        settings: SettingsManager,
        nowMillis: Long,
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val timeZone = resolveTimeZone(settings)
        val next = FocusScheduleEngine.nextTransitionAfter(settings.focusSchedules, nowMillis, timeZone)

        if (next == null) {
            val cancelIntent = buildPendingIntent(context)
            alarmManager.cancel(cancelIntent)
            cancelIntent.cancel()
            Log.d(TAG, "No enabled focus schedules; cancelled pending transition alarm")
            return
        }

        val triggerAt = next.triggerAtMillis
        val pendingIntent = buildPendingIntent(context, triggerAt)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
                Log.d(TAG, "Scheduled inexact focus transition (target=${next.targetActive}) at ${Date(triggerAt)}")
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
                Log.d(TAG, "Scheduled exact focus transition (target=${next.targetActive}) at ${Date(triggerAt)}")
            }
        }.onFailure { err ->
            Log.w(TAG, "Failed to schedule exact focus transition, falling back to inexact", err)
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }
        }
    }

    private fun buildPendingIntent(context: Context, expectedTriggerMs: Long = 0L): PendingIntent {
        val intent = Intent(context, FocusModeReceiver::class.java).apply {
            action = ACTION_FOCUS_MODE_TRANSITION
            putExtra(EXTRA_EXPECTED_TRIGGER_MS, expectedTriggerMs)
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_FOCUS_TRANSITION,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun requestTileRefresh(context: Context) {
        runCatching {
            TileService.requestListeningState(
                context.applicationContext,
                ComponentName(context.applicationContext, MeetingModeTileService::class.java),
            )
        }
    }
}
