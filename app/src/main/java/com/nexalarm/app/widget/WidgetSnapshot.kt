package com.nexalarm.app.widget

import android.content.Context
import com.nexalarm.app.data.SettingsManager
import com.nexalarm.app.data.database.NexAlarmDatabase
import com.nexalarm.app.data.model.AlarmEntity
import com.nexalarm.app.data.model.FolderEntity
import com.nexalarm.app.service.TimeActivityMath
import com.nexalarm.app.util.AlarmScheduler
import com.nexalarm.app.util.FocusModeScheduler
import com.nexalarm.app.util.ScheduleGroupPlanner
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class NextAlarmSnapshot(
    val alarmId: Long,
    val timeText: String,
    val title: String,
    val triggerAtMs: Long,
    val countdownText: String,
    val isEnabled: Boolean,
)

data class AlarmListItemSnapshot(
    val alarmId: Long,
    val timeText: String,
    val title: String,
    val subtitle: String,
    val isEnabled: Boolean,
    val isFolderDisabled: Boolean,
)

data class FolderToggleSnapshot(
    val folderId: Long,
    val name: String,
    val isEnabled: Boolean,
    val totalAlarmCount: Int,
    val enabledAlarmCount: Int,
)

data class TimerSnapshot(
    val totalSec: Int,
    val remainingSec: Int,
    val isRunning: Boolean,
    val isPaused: Boolean,
    val isFinished: Boolean,
) {
    val isActive: Boolean
        get() = (isRunning || isPaused) && remainingSec > 0 && !isFinished
}

data class WidgetDataSnapshot(
    val nextAlarm: NextAlarmSnapshot?,
    val alarms: List<AlarmListItemSnapshot>,
    val enabledAlarmCount: Int,
    val folders: List<FolderToggleSnapshot>,
    val isFocusModeActive: Boolean,
    val timer: TimerSnapshot,
    val isEnglish: Boolean,
) {
    companion object {
        fun samplePreview(isEnglish: Boolean = false): WidgetDataSnapshot = WidgetDataSnapshot(
            nextAlarm = NextAlarmSnapshot(
                alarmId = 1L,
                timeText = "07:30",
                title = if (isEnglish) "Morning Wake Up" else "晨間鬧鐘",
                triggerAtMs = System.currentTimeMillis() + 7L * 3_600_000L + 15L * 60_000L,
                countdownText = if (isEnglish) "in 7h 15m" else "7 小時 15 分後",
                isEnabled = true,
            ),
            alarms = listOf(
                AlarmListItemSnapshot(
                    alarmId = 1L,
                    timeText = "07:30",
                    title = if (isEnglish) "Morning Wake Up" else "晨間鬧鐘",
                    subtitle = if (isEnglish) "Weekdays" else "平日",
                    isEnabled = true,
                    isFolderDisabled = false,
                ),
                AlarmListItemSnapshot(
                    alarmId = 2L,
                    timeText = "08:15",
                    title = if (isEnglish) "Standup Meeting" else "出門提醒",
                    subtitle = if (isEnglish) "Every day" else "每天",
                    isEnabled = false,
                    isFolderDisabled = false,
                ),
            ),
            enabledAlarmCount = 1,
            folders = listOf(
                FolderToggleSnapshot(1L, if (isEnglish) "Workdays" else "上班日", true, 3, 3),
                FolderToggleSnapshot(2L, if (isEnglish) "Weekend" else "休假日", false, 2, 1),
                FolderToggleSnapshot(3L, if (isEnglish) "Gym" else "運動", true, 1, 1),
            ),
            isFocusModeActive = false,
            timer = TimerSnapshot(
                totalSec = 900,
                remainingSec = 0,
                isRunning = false,
                isPaused = false,
                isFinished = false,
            ),
            isEnglish = isEnglish,
        )
    }
}

object WidgetSnapshotMath {

    fun computeNapAlarmHourMinute(
        nowMs: Long,
        minutesFromNow: Int,
        timeZone: TimeZone,
    ): Pair<Int, Int> {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMs
            add(Calendar.MINUTE, minutesFromNow)
        }
        return cal.get(Calendar.HOUR_OF_DAY) to cal.get(Calendar.MINUTE)
    }

    fun formatAlarmTime(hour: Int, minute: Int): String =
        String.format(Locale.US, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))

    fun formatCountdown(deltaMs: Long, isEnglish: Boolean): String {
        if (deltaMs <= 0L) return if (isEnglish) "Now" else "即將響鈴"
        val totalMinutes = ((deltaMs + 59_999L) / 60_000L).toInt()
        if (totalMinutes < 1) return if (isEnglish) "< 1m" else "不到 1 分鐘"
        val days = totalMinutes / (24 * 60)
        val hours = (totalMinutes % (24 * 60)) / 60
        val mins = totalMinutes % 60
        return if (isEnglish) {
            when {
                days > 0 && hours > 0 -> "in ${days}d ${hours}h"
                days > 0 -> "in ${days}d"
                hours > 0 && mins > 0 -> "in ${hours}h ${mins}m"
                hours > 0 -> "in ${hours}h"
                else -> "in ${mins}m"
            }
        } else {
            when {
                days > 0 && hours > 0 -> "${days} 天 ${hours} 小時後"
                days > 0 -> "${days} 天後"
                hours > 0 && mins > 0 -> "${hours} 小時 ${mins} 分後"
                hours > 0 -> "${hours} 小時後"
                else -> "${mins} 分鐘後"
            }
        }
    }

    fun formatTimerClock(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        val h = safe / 3600
        val m = (safe % 3600) / 60
        val s = safe % 60
        return if (h > 0) {
            String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "%02d:%02d", m, s)
        }
    }

    fun formatRepeatSummary(alarm: AlarmEntity, isEnglish: Boolean): String {
        if (!alarm.isRecurring || alarm.repeatDays.isEmpty()) {
            return if (isEnglish) "One-time" else "單次"
        }
        val days = alarm.repeatDays.distinct().sorted()
        if (days.size == 7) return if (isEnglish) "Every day" else "每天"
        if (days == listOf(1, 2, 3, 4, 5)) return if (isEnglish) "Weekdays" else "平日"
        if (days == listOf(6, 7)) return if (isEnglish) "Weekends" else "週末"
        val labels = if (isEnglish) {
            mapOf(1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat", 7 to "Sun")
        } else {
            mapOf(1 to "一", 2 to "二", 3 to "三", 4 to "四", 5 to "五", 6 to "六", 7 to "日")
        }
        val joined = days.mapNotNull { labels[it] }.joinToString(if (isEnglish) ", " else "、")
        return if (isEnglish) joined else "週$joined"
    }

    fun selectNextAlarm(
        alarms: List<AlarmEntity>,
        foldersById: Map<Long, FolderEntity>,
        nowMs: Long,
        isEnglish: Boolean,
        triggerTimeProvider: (AlarmEntity) -> Long,
    ): NextAlarmSnapshot? {
        val candidate = ScheduleGroupPlanner.findNextAlarm(
            alarms = alarms,
            groups = foldersById.values.toList(),
            nowMs = nowMs,
            triggerTimeProvider = triggerTimeProvider,
        ) ?: return null

        val alarm = candidate.alarm
        val triggerAtMs = candidate.triggerAtMs
        val defaultTitle = if (isEnglish) "Alarm" else "鬧鐘"
        return NextAlarmSnapshot(
            alarmId = alarm.id,
            timeText = formatAlarmTime(alarm.hour, alarm.minute),
            title = alarm.title.ifBlank { defaultTitle },
            triggerAtMs = triggerAtMs,
            countdownText = formatCountdown(triggerAtMs - nowMs, isEnglish),
            isEnabled = alarm.isEnabled,
        )
    }

    fun buildAlarmList(
        alarms: List<AlarmEntity>,
        foldersById: Map<Long, FolderEntity>,
        isEnglish: Boolean,
        limit: Int = 12,
    ): List<AlarmListItemSnapshot> {
        val defaultTitle = if (isEnglish) "Alarm" else "鬧鐘"
        return alarms
            .asSequence()
            .filter { !it.isDeleted }
            .sortedWith(compareByDescending<AlarmEntity> { it.isEnabled }.thenBy { it.hour }.thenBy { it.minute })
            .take(limit)
            .map { alarm ->
                val folder = alarm.folderId?.let { foldersById[it] }?.takeIf { !it.isDeleted }
                val folderDisabled = folder != null && !folder.isEnabled
                val baseSubtitle = formatRepeatSummary(alarm, isEnglish)
                val subtitle = if (folderDisabled) {
                    if (isEnglish) "$baseSubtitle · Group off" else "$baseSubtitle · 群組已關閉"
                } else {
                    baseSubtitle
                }
                AlarmListItemSnapshot(
                    alarmId = alarm.id,
                    timeText = formatAlarmTime(alarm.hour, alarm.minute),
                    title = alarm.title.ifBlank { defaultTitle },
                    subtitle = subtitle,
                    isEnabled = alarm.isEnabled,
                    isFolderDisabled = folderDisabled,
                )
            }
            .toList()
    }

    fun buildFolderSnapshots(
        folders: List<FolderEntity>,
        alarms: List<AlarmEntity>,
    ): List<FolderToggleSnapshot> {
        val activeAlarms = alarms.filter { !it.isDeleted }
        return folders
            .asSequence()
            .filter { !it.isDeleted }
            .map { folder ->
                val inFolder = activeAlarms.filter { it.folderId == folder.id }
                FolderToggleSnapshot(
                    folderId = folder.id,
                    name = folder.name,
                    isEnabled = folder.isEnabled,
                    totalAlarmCount = inFolder.size,
                    enabledAlarmCount = inFolder.count { it.isEnabled },
                )
            }
            .toList()
    }

    fun computeTimerSnapshot(
        totalSec: Int,
        savedRemainingSec: Int,
        isRunning: Boolean,
        isFinished: Boolean,
        startedAtMs: Long,
        nowMs: Long,
    ): TimerSnapshot {
        val safeTotal = totalSec.coerceAtLeast(1)
        val remaining = if (isRunning) {
            TimeActivityMath.remainingSeconds(savedRemainingSec, startedAtMs, nowMs)
        } else {
            savedRemainingSec.coerceAtLeast(0)
        }
        val stillRunning = isRunning && remaining > 0 && !isFinished
        val paused = !isRunning && remaining > 0 && remaining < safeTotal && !isFinished
        return TimerSnapshot(
            totalSec = safeTotal,
            remainingSec = remaining,
            isRunning = stillRunning,
            isPaused = paused,
            isFinished = isFinished || (isRunning && remaining <= 0),
        )
    }
}

object WidgetSnapshotLoader {

    suspend fun load(context: Context): WidgetDataSnapshot {
        val appContext = context.applicationContext
        val db = NexAlarmDatabase.getDatabase(appContext)
        val alarms = db.alarmDao().getAllAlarmsList().filter { !it.isDeleted }
        val folders = db.folderDao().getAllFoldersList().filter { !it.isDeleted }
        val foldersById = folders.associateBy { it.id }
        val scheduler = AlarmScheduler(appContext)
        val settings = SettingsManager(appContext)
        val isEnglish = settings.isEnglish
        val nowMs = System.currentTimeMillis()

        val nextAlarm = WidgetSnapshotMath.selectNextAlarm(
            alarms = alarms,
            foldersById = foldersById,
            nowMs = nowMs,
            isEnglish = isEnglish,
            triggerTimeProvider = { scheduler.getNextTriggerTime(it) },
        )
        val alarmItems = WidgetSnapshotMath.buildAlarmList(
            alarms = alarms,
            foldersById = foldersById,
            isEnglish = isEnglish,
        )
        val folderSnapshots = WidgetSnapshotMath.buildFolderSnapshots(folders, alarms)
        val isFocusActive = runCatching {
            FocusModeScheduler.syncIfNeeded(appContext)
        }.getOrElse { settings.isMeetingMode }

        val timerPrefs = appContext.getSharedPreferences("timer_state", Context.MODE_PRIVATE)
        val timer = WidgetSnapshotMath.computeTimerSnapshot(
            totalSec = timerPrefs.getInt("totalSec", 300),
            savedRemainingSec = timerPrefs.getInt("remainingSec", 0),
            isRunning = timerPrefs.getBoolean("isRunning", false),
            isFinished = timerPrefs.getBoolean("isFinished", false),
            startedAtMs = timerPrefs.getLong("startedAt", 0L),
            nowMs = nowMs,
        )

        return WidgetDataSnapshot(
            nextAlarm = nextAlarm,
            alarms = alarmItems,
            enabledAlarmCount = alarms.count { it.isEnabled },
            folders = folderSnapshots,
            isFocusModeActive = isFocusActive,
            timer = timer,
            isEnglish = isEnglish,
        )
    }
}
