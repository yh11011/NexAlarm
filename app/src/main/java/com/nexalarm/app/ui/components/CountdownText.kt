package com.nexalarm.app.ui.components

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.nexalarm.app.data.model.AlarmEntity
import com.nexalarm.app.data.model.FolderEntity
import com.nexalarm.app.ui.theme.isAppEnglish
import com.nexalarm.app.util.AlarmScheduler
import com.nexalarm.app.util.ScheduleGroupPlanner
import kotlinx.coroutines.delay

data class NextAlarmDisplayInfo(
    val nextAlarm: AlarmEntity?,
    val triggerAtMs: Long?,
    val countdownText: String,
    val activeFutureCount: Int,
)

@Composable
fun rememberNextAlarmInfo(
    alarms: List<AlarmEntity>,
    folders: List<FolderEntity> = emptyList(),
): NextAlarmDisplayInfo {
    val context = LocalContext.current
    val scheduler = remember(context) { AlarmScheduler(context) }
    var tick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            tick++
        }
    }
    val english = isAppEnglish
    val timeZoneId = com.nexalarm.app.util.AppSettingsProvider.timeZoneIdMutableState.value
    return remember(alarms, folders, tick, english, timeZoneId) {
        val now = System.currentTimeMillis()
        val summary = ScheduleGroupPlanner.findNextAlarmSummary(
            alarms = alarms,
            groups = folders,
            nowMs = now,
            triggerTimeProvider = { scheduler.getNextTriggerTime(it) },
        )
        val next = summary.next
        NextAlarmDisplayInfo(
            nextAlarm = next?.alarm,
            triggerAtMs = next?.triggerAtMs,
            countdownText = if (next == null) "" else AlarmScheduler.formatTimeUntil(next.triggerAtMs, now, english),
            activeFutureCount = summary.activeFutureCount,
        )
    }
}

@Composable
fun rememberCountdownText(alarms: List<AlarmEntity>, folders: List<FolderEntity> = emptyList()): String =
    rememberNextAlarmInfo(alarms, folders).countdownText
