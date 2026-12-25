package com.nexalarm.app.ui.components.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nexalarm.app.data.SettingsManager
import com.nexalarm.app.data.model.FocusSchedule
import com.nexalarm.app.ui.components.NexToggle
import com.nexalarm.app.ui.theme.*
import com.nexalarm.app.util.FocusModeScheduler
import java.util.Calendar
import java.util.TimeZone

@Composable
fun MeetingModeCard(settingsManager: SettingsManager) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var focusMode by remember { mutableStateOf(FocusModeScheduler.syncIfNeeded(context)) }
    var schedules by remember { mutableStateOf(settingsManager.focusSchedules) }
    var nextTransition by remember { mutableStateOf(FocusModeScheduler.getNextTransition(context)) }
    var inScheduledWindow by remember { mutableStateOf(FocusModeScheduler.isCurrentlyInScheduledWindow(context)) }

    var showDialog by remember { mutableStateOf(false) }
    var editingSchedule by remember { mutableStateOf<FocusSchedule?>(null) }

    fun refreshState() {
        focusMode = FocusModeScheduler.syncAndSchedule(context)
        schedules = settingsManager.focusSchedules
        nextTransition = FocusModeScheduler.getNextTransition(context)
        inScheduledWindow = FocusModeScheduler.isCurrentlyInScheduledWindow(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(nextTransition?.triggerAtMillis) {
        val triggerAt = nextTransition?.triggerAtMillis ?: return@LaunchedEffect
        val waitMs = triggerAt - System.currentTimeMillis()
        if (waitMs in -5_000L..(24L * 60L * 60L * 1000L)) {
            kotlinx.coroutines.delay((waitMs + 300L).coerceAtLeast(300L))
            refreshState()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .nexGlassSurface(NexCornerRadius.card)
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        // Main Focus Mode toggle row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    val next = !focusMode
                    FocusModeScheduler.setManualFocusMode(context, next)
                    refreshState()
                },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 14.dp)) {
                Text(
                    text = S.meetingMode,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextPrimary,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = S.meetingModeDesc,
                    fontSize = 13.sp,
                    color = TextSecondary,
                )
                val statusHint = buildFocusStatusHint(
                    focusMode = focusMode,
                    inScheduledWindow = inScheduledWindow,
                    nextTransition = nextTransition,
                    timeZoneId = settingsManager.timeZoneId,
                )
                if (statusHint != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = statusHint,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = PrimaryBlue,
                    )
                }
            }
            NexToggle(
                checked = focusMode,
                onCheckedChange = { enabled ->
                    FocusModeScheduler.setManualFocusMode(context, enabled)
                    refreshState()
                },
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = DarkBorder.copy(alpha = 0.45f))
        Spacer(modifier = Modifier.height(12.dp))

        // Auto schedule header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = S.focusSchedulesTitle,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextSecondary,
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(NexCornerRadius.compact))
                    .background(PrimaryBlue.copy(alpha = 0.14f))
                    .clickable {
                        editingSchedule = null
                        showDialog = true
                    }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = S.focusAddSchedule,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = S.focusAddSchedule,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryBlue,
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (schedules.isEmpty()) {
            Text(
                text = S.focusNoSchedules,
                fontSize = 12.sp,
                color = TextTertiary,
                lineHeight = 17.sp,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                schedules.forEach { schedule ->
                    FocusScheduleRow(
                        schedule = schedule,
                        onClick = {
                            editingSchedule = schedule
                            showDialog = true
                        },
                        onToggle = { enabled ->
                            val updated = schedules.map {
                                if (it.id == schedule.id) it.copy(isEnabled = enabled) else it
                            }
                            FocusModeScheduler.updateSchedules(context, updated)
                            refreshState()
                        },
                    )
                }
            }
        }
    }

    if (showDialog) {
        FocusScheduleDialog(
            initialSchedule = editingSchedule,
            onSave = { saved ->
                val updated = if (editingSchedule == null) {
                    schedules + saved
                } else {
                    schedules.map { if (it.id == saved.id) saved else it }
                }
                FocusModeScheduler.updateSchedules(context, updated)
                refreshState()
                showDialog = false
                editingSchedule = null
            },
            onDelete = { toDelete ->
                val updated = schedules.filterNot { it.id == toDelete.id }
                FocusModeScheduler.updateSchedules(context, updated)
                refreshState()
                showDialog = false
                editingSchedule = null
            },
            onDismiss = {
                showDialog = false
                editingSchedule = null
            },
        )
    }
}

@Composable
private fun FocusScheduleRow(
    schedule: FocusSchedule,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NexCornerRadius.compact))
            .background(DarkCard.copy(alpha = 0.55f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val startStr = formatHourMinute(schedule.startHour, schedule.startMinute)
                val endStr = formatHourMinute(schedule.endHour, schedule.endMinute)
                Text(
                    text = "$startStr – $endStr",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (schedule.isEnabled) TextPrimary else TextTertiary,
                )
                if (schedule.isOvernight) {
                    Text(
                        text = S.focusOvernightBadge,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = PrimaryBlue,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(PrimaryBlue.copy(alpha = 0.14f))
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            val daysSummary = formatRepeatDaysSummary(schedule.effectiveDays())
            val subtitle = if (schedule.label.isNotBlank()) {
                "${schedule.label} · $daysSummary"
            } else {
                daysSummary
            }
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = if (schedule.isEnabled) TextSecondary else TextTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        NexToggle(
            checked = schedule.isEnabled,
            onCheckedChange = onToggle,
        )
    }
}

internal fun formatRepeatDaysSummary(days: Set<Int>): String = when (days) {
    FocusSchedule.ALL_DAYS -> S.everyDay
    FocusSchedule.WEEKDAYS -> S.weekdays
    FocusSchedule.WEEKEND -> S.weekend
    else -> days.sorted().joinToString("、") { S.weekdayName(it) }
}

internal fun buildFocusStatusHint(
    focusMode: Boolean,
    inScheduledWindow: Boolean,
    nextTransition: com.nexalarm.app.util.FocusScheduleEngine.ScheduledTransition?,
    timeZoneId: String?,
): String? {
    if (nextTransition == null) return null
    val tz = if (timeZoneId.isNullOrBlank()) TimeZone.getDefault() else TimeZone.getTimeZone(timeZoneId)
    val cal = Calendar.getInstance(tz).apply { timeInMillis = nextTransition.triggerAtMillis }
    val timeText = formatHourMinute(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
    val nextText = if (nextTransition.targetActive) S.focusNextOn(timeText) else S.focusNextOff(timeText)
    return if (focusMode && inScheduledWindow) {
        "${S.focusActiveBySchedule} · $nextText"
    } else {
        nextText
    }
}
