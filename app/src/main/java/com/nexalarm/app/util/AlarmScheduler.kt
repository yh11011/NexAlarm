package com.nexalarm.app.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.nexalarm.app.data.SettingsManager
import com.nexalarm.app.data.model.AlarmEntity
import com.nexalarm.app.receiver.AlarmReceiver
import java.util.*

/**
 * 鬧鐘排程管理器
 * 負責使用 AlarmManager 設定精確的鬧鐘觸發時間
 */
class AlarmScheduler(private val context: Context) {
    data class ScheduleResult(val status: String, val triggerAt: Long? = null, val reason: String? = null)

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val settingsManager = SettingsManager(context.applicationContext ?: context)

    /**
     * 排程鬧鐘
     * @param alarm 鬧鐘實體
     */
    private val ledger = com.nexalarm.app.data.ScheduleLedger(context)

    fun schedule(
        alarm: AlarmEntity,
        folderEnabled: Boolean = true,
        folderUpdatedAt: Long = 0L
    ): ScheduleResult {
        val effectiveVersion = maxOf(alarm.updatedAt, folderUpdatedAt)
        return try {
            scheduleInternal(alarm, folderEnabled, effectiveVersion).also {
                ledger.record(alarm, it, effectiveVersion)
            }
        } catch (e: Exception) {
            ledger.record(alarm, ScheduleResult("failed", reason = "Android scheduler rejected the alarm"), effectiveVersion)
            throw e
        }
    }

    private fun scheduleInternal(
        alarm: AlarmEntity,
        folderEnabled: Boolean,
        effectiveVersion: Long
    ): ScheduleResult {
        // 如果鬧鐘未啟用或所屬群組總開關關閉，取消排程（保留個別鬧鐘 isEnabled 記憶）
        if (!alarm.isEnabled || !folderEnabled) {
            val reason = if (alarm.isEnabled && !folderEnabled) "Group disabled" else null
            cancel(alarm, effectiveVersion = effectiveVersion, reason = reason)
            return ScheduleResult("cancelled", reason = reason)
        }

        // 計算下次觸發時間
        val triggerTime = calculateNextTriggerTime(alarm)
        if (triggerTime <= System.currentTimeMillis()) {
            cancel(alarm, effectiveVersion = effectiveVersion, reason = "Requested date/time has passed")
            return ScheduleResult("failed", reason = "Requested date/time has passed")
        }

        // 建立 PendingIntent
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_ALARM_TRIGGER
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarm.id)
            putExtra(AlarmReceiver.EXTRA_ALARM_TITLE, alarm.title)
            putExtra(AlarmReceiver.EXTRA_ALARM_VIBRATE_ONLY, alarm.vibrateOnly)
            putExtra(AlarmReceiver.EXTRA_ALARM_SNOOZE_ENABLED, alarm.snoozeEnabled)
            putExtra(AlarmReceiver.EXTRA_ALARM_VOLUME, alarm.volume)
            putExtra(AlarmReceiver.EXTRA_ALARM_RINGTONE_URI, alarm.ringtoneUri)
            putExtra(AlarmReceiver.EXTRA_FOLDER_ID, alarm.folderId ?: -1L)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarm.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // 設定鬧鐘，並記錄實際使用的 API 類型供測試工具解析
        val apiUsed: String
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            // 無精確鬧鐘權限：使用 setAndAllowWhileIdle 作為 fallback（精度較低但鬧鐘不會消失）
            // 權限引導由 MainActivity 在首次啟動時處理，排程器不重複彈出
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
            android.util.Log.w("AlarmScheduler",
                "No SCHEDULE_EXACT_ALARM permission, using inexact fallback for alarm ${alarm.id}")
            apiUsed = "setAndAllowWhileIdle"
        } else {
            // 正常路徑：使用 setAlarmClock 可 bypass Doze，是商業鬧鐘的標準做法
            val showIntent = PendingIntent.getActivity(
                context, alarm.id.toInt(),
                Intent(context, com.nexalarm.app.MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                NotificationHelper.creatorBackgroundActivityOptions()
            )
            alarmManager.setAlarmClock(
                AlarmManager.AlarmClockInfo(triggerTime, showIntent),
                pendingIntent
            )
            android.util.Log.d("AlarmScheduler",
                "Scheduled alarm ${alarm.id} at ${Date(triggerTime)}")
            apiUsed = "setAlarmClock"
        }

        // [NexAlarmTest] 事件 1/4：鬧鐘已寫入 AlarmManager
        android.util.Log.i("NexAlarmTest",
            "SCHEDULED|id=${alarm.id}|title=${alarm.title}" +
            "|triggerMs=$triggerTime|api=$apiUsed|ts=${System.currentTimeMillis()}")
        return ScheduleResult(if (apiUsed == "setAlarmClock") "scheduled" else "fallback", triggerTime)
    }

    /**
     * 取消鬧鐘排程
     */
    fun cancel(
        alarm: AlarmEntity,
        effectiveVersion: Long = alarm.updatedAt,
        reason: String? = null
    ) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_ALARM_TRIGGER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarm.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
        ledger.record(alarm, ScheduleResult("cancelled", reason = reason), effectiveVersion)

        android.util.Log.d("AlarmScheduler", "Cancelled alarm ${alarm.id}")
        // [NexAlarmTest] 事件 2/4：鬧鐘已從 AlarmManager 移除
        android.util.Log.i("NexAlarmTest",
            "CANCELLED|id=${alarm.id}|ts=${System.currentTimeMillis()}")
    }

    /**
     * 排程貪睡鬧鐘
     */
    fun scheduleSnooze(alarm: AlarmEntity, snoozeMinutes: Int) {
        try {
            val trigger = scheduleSnoozeInternal(alarm, snoozeMinutes)
            ledger.record(alarm, ScheduleResult(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) "fallback" else "scheduled", trigger))
        } catch (e: Exception) {
            ledger.record(alarm, ScheduleResult("failed", reason = "Android scheduler rejected snooze"))
            throw e
        }
    }

    private fun scheduleSnoozeInternal(alarm: AlarmEntity, snoozeMinutes: Int): Long {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            // 無精確權限：fallback 到非精確鬧鐘
            val triggerFallback = System.currentTimeMillis() + snoozeMinutes * 60 * 1000L
            val intentFallback = Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmReceiver.ACTION_ALARM_TRIGGER
                putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarm.id)
                putExtra(AlarmReceiver.EXTRA_ALARM_TITLE, alarm.title)
                putExtra(AlarmReceiver.EXTRA_ALARM_VIBRATE_ONLY, alarm.vibrateOnly)
                putExtra(AlarmReceiver.EXTRA_ALARM_SNOOZE_ENABLED, alarm.snoozeEnabled)
                putExtra(AlarmReceiver.EXTRA_ALARM_VOLUME, alarm.volume)
                putExtra(AlarmReceiver.EXTRA_ALARM_RINGTONE_URI, alarm.ringtoneUri)
            }
            val piFallback = PendingIntent.getBroadcast(
                context, alarm.id.toInt(), intentFallback,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerFallback, piFallback)
            return triggerFallback
        }

        val triggerTime = System.currentTimeMillis() + snoozeMinutes * 60 * 1000L

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_ALARM_TRIGGER
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarm.id)
            putExtra(AlarmReceiver.EXTRA_ALARM_TITLE, alarm.title)
            putExtra(AlarmReceiver.EXTRA_ALARM_VIBRATE_ONLY, alarm.vibrateOnly)
            putExtra(AlarmReceiver.EXTRA_ALARM_SNOOZE_ENABLED, alarm.snoozeEnabled)
            putExtra(AlarmReceiver.EXTRA_ALARM_VOLUME, alarm.volume)
            putExtra(AlarmReceiver.EXTRA_ALARM_RINGTONE_URI, alarm.ringtoneUri)
            putExtra(AlarmReceiver.EXTRA_FOLDER_ID, alarm.folderId ?: -1L)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarm.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // 貪睡也用 setAlarmClock，確保 bypass Doze
        val showIntent = PendingIntent.getActivity(
            context, alarm.id.toInt(),
            Intent(context, com.nexalarm.app.MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            NotificationHelper.creatorBackgroundActivityOptions()
        )
        alarmManager.setAlarmClock(
            AlarmManager.AlarmClockInfo(triggerTime, showIntent),
            pendingIntent
        )

        android.util.Log.d("AlarmScheduler",
            "Snoozed alarm ${alarm.id} for $snoozeMinutes min, fires at ${Date(triggerTime)}")
        return triggerTime
    }

    /**
     * 計算下次觸發時間
     */
    private fun calculateNextTriggerTime(alarm: AlarmEntity): Long {
        val timeZone = settingsManager.timeZoneId
            ?.let(TimeZone::getTimeZone)
            ?: TimeZone.getDefault()
        if (alarm.hasScheduledDates()) {
            return AlarmTimeCalculator.nextTrigger(alarm, zone = timeZone.toZoneId())
        }
        return AlarmTriggerCalculator.calculateNextTriggerTime(
            alarm = alarm,
            nowMs = System.currentTimeMillis(),
            timeZone = timeZone
        )
    }

    /**
     * 計算距離下次觸發的時間文字
     * @return 例如 "6小時30分鐘後" 或 "3天4小時後"
     */
    fun getTimeUntilText(alarm: AlarmEntity, isEnglish: Boolean = false): String {
        if (!alarm.isEnabled) return ""

        val triggerTime = calculateNextTriggerTime(alarm)
        val now = System.currentTimeMillis()
        val diff = triggerTime - now

        if (diff <= 0) return if (isEnglish) "Ringing now" else "即將響鈴"

        val totalHours = (diff / (1000 * 60 * 60)).toInt()
        val days = totalHours / 24
        val hours = totalHours % 24
        val minutes = ((diff % (1000 * 60 * 60)) / (1000 * 60)).toInt()

        return if (isEnglish) {
            when {
                days > 0 && hours > 0 -> "in ${days}d ${hours}h"
                days > 0 -> "in ${days}d"
                hours > 0 && minutes > 0 -> "in ${hours}h ${minutes}m"
                hours > 0 -> "in ${hours}h"
                minutes > 0 -> "in ${minutes}m"
                else -> "in < 1 min"
            }
        } else {
            when {
                days > 0 && hours > 0 -> "${days}天${hours}小時後"
                days > 0 -> "${days}天後"
                hours > 0 && minutes > 0 -> "${hours}小時${minutes}分鐘後"
                hours > 0 -> "${hours}小時後"
                minutes > 0 -> "${minutes}分鐘後"
                else -> "不到1分鐘"
            }
        }
    }

    /**
     * 取得下次觸發的時間戳記
     */
    fun getNextTriggerTime(alarm: AlarmEntity): Long {
        return if (alarm.isEnabled) {
            calculateNextTriggerTime(alarm)
        } else {
            0L
        }
    }

    companion object {
        /**
         * 快捷方法：建立實例並排程
         */
        fun schedule(context: Context, alarm: AlarmEntity) {
            AlarmScheduler(context).schedule(alarm)
        }

        /**
         * 快捷方法：建立實例並取消
         */
        fun cancel(context: Context, alarm: AlarmEntity) {
            AlarmScheduler(context).cancel(alarm)
        }

        /**
         * 快捷方法：建立實例並排程貪睡
         */
        fun scheduleSnooze(context: Context, alarm: AlarmEntity, snoozeMinutes: Int) {
            AlarmScheduler(context).scheduleSnooze(alarm, snoozeMinutes)
        }
    }
}

internal object AlarmTriggerCalculator {

    fun calculateNextTriggerTime(
        alarm: AlarmEntity,
        nowMs: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val calendar = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, alarm.hour)
            set(Calendar.MINUTE, alarm.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (alarm.isRecurring && alarm.repeatDays.isNotEmpty()) {
            val currentDayOfWeek = Calendar.getInstance(timeZone).apply {
                timeInMillis = nowMs
            }.get(Calendar.DAY_OF_WEEK)

            val targetDays = alarm.repeatDays
                .sorted()
                .map { repeatDayToCalendarDay(it) }

            for (daysToAdd in 0..7) {
                val checkDay = (currentDayOfWeek + daysToAdd - 1) % 7 + 1
                if (!targetDays.contains(checkDay)) continue

                val candidate = Calendar.getInstance(timeZone).apply {
                    timeInMillis = nowMs
                    set(Calendar.HOUR_OF_DAY, alarm.hour)
                    set(Calendar.MINUTE, alarm.minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    add(Calendar.DAY_OF_MONTH, daysToAdd)
                }

                if (daysToAdd == 0 && candidate.timeInMillis <= nowMs) {
                    continue
                }

                return candidate.timeInMillis
            }

            val firstDay = targetDays.first()
            val daysToAdd = (firstDay - currentDayOfWeek + 7) % 7
            calendar.add(Calendar.DAY_OF_MONTH, if (daysToAdd == 0) 7 else daysToAdd)
            return calendar.timeInMillis
        }

        if (calendar.timeInMillis <= nowMs) {
            calendar.add(Calendar.DAY_OF_MONTH, 1)
        }
        return calendar.timeInMillis
    }

    private fun repeatDayToCalendarDay(day: Int): Int {
        return when (day) {
            7 -> Calendar.SUNDAY
            else -> day + 1
        }
    }
}
