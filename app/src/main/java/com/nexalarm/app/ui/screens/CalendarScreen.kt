package com.nexalarm.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexalarm.app.data.SettingsManager
import com.nexalarm.app.data.model.AlarmEntity
import com.nexalarm.app.data.model.FolderEntity
import com.nexalarm.app.ui.components.FolderAutoScheduleDialog
import com.nexalarm.app.ui.components.NexTopBar
import com.nexalarm.app.ui.components.NexToggle
import com.nexalarm.app.ui.components.ScheduleGroupIcon
import com.nexalarm.app.ui.theme.*
import com.nexalarm.app.util.CalendarSchedulePlanner
import com.nexalarm.app.util.FolderScheduleController
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

private const val CALENDAR_MONTH_RANGE = 240 // +/- 10 years
private const val CALENDAR_INITIAL_PAGE = CALENDAR_MONTH_RANGE / 2

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    alarms: List<AlarmEntity>,
    folders: List<FolderEntity>,
    onAlarmClick: (AlarmEntity) -> Unit,
    onAlarmToggle: (AlarmEntity) -> Unit,
    onAddAlarmForDate: (LocalDate) -> Unit,
    onToggleFolder: (Long) -> Unit,
    onUpdateFolderAutoSchedule: (Long, Boolean, List<Int>, String, List<String>) -> Unit,
) {
    val openMenu = LocalMenuAction.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val settings = remember(context) { SettingsManager(context) }
    val timeZoneId = com.nexalarm.app.util.AppSettingsProvider.timeZoneIdMutableState.value
    val zone = remember(timeZoneId) { FolderScheduleController.resolveTimeZone(settings).toZoneId() }
    val baseMonth = remember(zone) { YearMonth.now(zone) }
    val today = remember(zone) { LocalDate.now(zone) }

    val pagerState = rememberPagerState(
        initialPage = CALENDAR_INITIAL_PAGE,
        pageCount = { CALENDAR_MONTH_RANGE },
    )
    val visibleMonth by remember {
        derivedStateOf {
            baseMonth.plusMonths((pagerState.currentPage - CALENDAR_INITIAL_PAGE).toLong())
        }
    }

    val hasDatedSchedules = remember(alarms, folders) {
        CalendarSchedulePlanner.hasAnyDatedSchedule(alarms, folders)
    }
    var filterMode by remember { mutableStateOf(CalendarSchedulePlanner.FilterMode.AUTO) }
    val showingDatedOnly = remember(alarms, folders, filterMode) {
        CalendarSchedulePlanner.isShowingDatedOnly(alarms, folders, filterMode)
    }

    var selectedDay by remember { mutableStateOf<LocalDate?>(null) }
    var editingGroupSchedule by remember { mutableStateOf<FolderEntity?>(null) }

    val tabularStyle = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")

    Column(modifier = Modifier.fillMaxSize()) {
        NexTopBar(
            title = S.calendarMonthTitle(visibleMonth.year, visibleMonth.monthValue),
            onMenuClick = openMenu,
            trailing = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (visibleMonth != baseMonth) {
                        Text(
                            text = S.today,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryBlue,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(AccentDim)
                                .clickable {
                                    scope.launch { pagerState.animateScrollToPage(CALENDAR_INITIAL_PAGE) }
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                    if (hasDatedSchedules) {
                        val chipLabel = if (showingDatedOnly) S.calendarFilterDatedOnly else S.calendarFilterAll
                        Text(
                            text = chipLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (showingDatedOnly) PrimaryBlue else TextSecondary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (showingDatedOnly) AccentDim else DarkCard.copy(alpha = 0.72f))
                                .border(
                                    width = 1.dp,
                                    color = if (showingDatedOnly) PrimaryBlue.copy(alpha = 0.35f) else DarkBorder.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(999.dp),
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    filterMode = if (showingDatedOnly) {
                                        CalendarSchedulePlanner.FilterMode.ALL
                                    } else {
                                        CalendarSchedulePlanner.FilterMode.DATED_ONLY
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                    IconButton(
                        onClick = {
                            if (pagerState.currentPage > 0) {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                            }
                        },
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = null,
                            tint = TextSecondary,
                        )
                    }
                    IconButton(
                        onClick = {
                            if (pagerState.currentPage < CALENDAR_MONTH_RANGE - 1) {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                            }
                        },
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = TextSecondary,
                        )
                    }
                }
            },
        )

        // Subtle status hint when user hasn't started using dated schedules yet
        if (!hasDatedSchedules) {
            Text(
                text = S.calendarWeeklyHint,
                fontSize = 11.sp,
                color = TextTertiary,
                lineHeight = 15.sp,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp),
            )
        }

        // Weekday strip (Sun..Sat)
        val weekdayOrder = listOf(7, 1, 2, 3, 4, 5, 6)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            weekdayOrder.forEach { isoDay ->
                Text(
                    text = S.weekdayShort(isoDay),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isoDay == 6 || isoDay == 7) TextTertiary else TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        HorizontalDivider(color = DarkBorder.copy(alpha = 0.45f), thickness = 0.75.dp)

        // Swipeable Google-Calendar-style full-screen month grid
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) { page ->
            val month = baseMonth.plusMonths((page - CALENDAR_INITIAL_PAGE).toLong())
            val monthEntries = remember(month, alarms, folders, filterMode, zone) {
                CalendarSchedulePlanner.buildMonthEntries(
                    yearMonth = month,
                    alarms = alarms,
                    folders = folders,
                    filterMode = filterMode,
                    now = Instant.now(),
                    zone = zone,
                )
            }
            MonthGridPage(
                yearMonth = month,
                today = today,
                selectedDay = selectedDay,
                entriesByDate = monthEntries,
                tabularStyle = tabularStyle,
                onDayClick = { day ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    selectedDay = day
                },
            )
        }
    }

    // Day detail bottom sheet (Google Calendar style)
    val sheetDay = selectedDay
    if (sheetDay != null) {
        val dayEntries = remember(sheetDay, alarms, folders, filterMode, zone) {
            CalendarSchedulePlanner.buildMonthEntries(
                yearMonth = YearMonth.from(sheetDay),
                alarms = alarms,
                folders = folders,
                filterMode = filterMode,
                now = Instant.now(),
                zone = zone,
            )[sheetDay].orEmpty()
        }
        DayAlarmsBottomSheet(
            date = sheetDay,
            today = today,
            entries = dayEntries,
            onDismiss = { selectedDay = null },
            onAddAlarm = {
                selectedDay = null
                onAddAlarmForDate(sheetDay)
            },
            onAlarmClick = { alarm ->
                selectedDay = null
                onAlarmClick(alarm)
            },
            onAlarmToggle = onAlarmToggle,
            onToggleFolder = onToggleFolder,
            onEditFolderDates = { folder ->
                editingGroupSchedule = folder
            },
        )
    }

    editingGroupSchedule?.let { folder ->
        FolderAutoScheduleDialog(
            folder = folder,
            isPremium = true,
            onSave = { enabled, days, mode, dates ->
                onUpdateFolderAutoSchedule(folder.id, enabled, days, mode, dates)
                editingGroupSchedule = null
            },
            onDismiss = { editingGroupSchedule = null },
        )
    }
}

@Composable
private fun MonthGridPage(
    yearMonth: YearMonth,
    today: LocalDate,
    selectedDay: LocalDate?,
    entriesByDate: Map<LocalDate, List<CalendarSchedulePlanner.CalendarAlarmEntry>>,
    tabularStyle: androidx.compose.ui.text.TextStyle,
    onDayClick: (LocalDate) -> Unit,
) {
    val firstOfMonth = yearMonth.atDay(1)
    val leadingBlanks = if (firstOfMonth.dayOfWeek == DayOfWeek.SUNDAY) 0 else firstOfMonth.dayOfWeek.value
    val daysInMonth = yearMonth.lengthOfMonth()
    val weeks = ((leadingBlanks + daysInMonth + 6) / 7).coerceAtLeast(5)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp, vertical = 2.dp),
    ) {
        for (week in 0 until weeks) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                for (col in 0 until 7) {
                    val dayNum = week * 7 + col - leadingBlanks + 1
                    val date = if (dayNum in 1..daysInMonth) yearMonth.atDay(dayNum) else null
                    val entries = date?.let { entriesByDate[it] }.orEmpty()
                    val isToday = date == today
                    val isSelected = date != null && date == selectedDay

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(1.5.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                when {
                                    isSelected -> AccentDim.copy(alpha = 0.55f)
                                    date != null -> DarkSurface.copy(alpha = 0.35f)
                                    else -> Color.Transparent
                                }
                            )
                            .then(
                                if (isSelected) {
                                    Modifier.border(1.dp, PrimaryBlue.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                                } else if (date != null) {
                                    Modifier.border(0.5.dp, DarkBorder.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                } else {
                                    Modifier
                                }
                            )
                            .clickable(enabled = date != null) {
                                if (date != null) onDayClick(date)
                            }
                            .padding(horizontal = 2.dp, vertical = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (date != null) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(if (isToday) PrimaryBlue else Color.Transparent),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = dayNum.toString(),
                                    fontSize = 11.sp,
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                                    color = when {
                                        isToday -> TextOnPrimary
                                        date.isBefore(today) -> TextTertiary
                                        else -> TextPrimary
                                    },
                                    style = tabularStyle,
                                )
                            }

                            val maxPills = 3
                            val visible = entries.take(maxPills)
                            visible.forEach { entry ->
                                val baseColor = parseHexOrDefault(entry.accentColorHex, PrimaryBlue)
                                val pillAlpha = if (entry.isPast) 0.48f else 1f
                                val timeText = String.format(
                                    Locale.getDefault(),
                                    "%02d:%02d",
                                    entry.alarm.hour,
                                    entry.alarm.minute,
                                )
                                val shortTag = entry.alarm.title.ifBlank { entry.folder?.name.orEmpty() }
                                val display = if (shortTag.isNotBlank()) "$timeText $shortTag" else timeText

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .alpha(pillAlpha)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(baseColor.copy(alpha = 0.22f))
                                        .padding(horizontal = 3.dp, vertical = 1.dp),
                                ) {
                                    Text(
                                        text = display,
                                        fontSize = 9.sp,
                                        lineHeight = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (entry.isPast) TextSecondary else baseColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Clip,
                                        style = tabularStyle,
                                    )
                                }
                            }
                            if (entries.size > maxPills) {
                                Text(
                                    text = "+${entries.size - maxPills}",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextTertiary,
                                    style = tabularStyle,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DayAlarmsBottomSheet(
    date: LocalDate,
    today: LocalDate,
    entries: List<CalendarSchedulePlanner.CalendarAlarmEntry>,
    onDismiss: () -> Unit,
    onAddAlarm: () -> Unit,
    onAlarmClick: (AlarmEntity) -> Unit,
    onAlarmToggle: (AlarmEntity) -> Unit,
    onToggleFolder: (Long) -> Unit,
    onEditFolderDates: (FolderEntity) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tabularStyle = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")

    // Group entries that belong to a dated schedule group so the user sees shift context cleanly
    val datedGroupsOnDay = remember(entries) {
        entries.filter { it.source == CalendarSchedulePlanner.EntrySource.DATED_GROUP && it.folder != null }
            .mapNotNull { it.folder }
            .distinctBy { it.id }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DarkSurface,
        shape = RoundedCornerShape(topStart = NexCornerRadius.card, topEnd = NexCornerRadius.card),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = S.calendarDaySheetTitle(date.monthValue, date.dayOfMonth, date.dayOfWeek.value),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                    )
                    Text(
                        text = S.alarmCount(entries.size),
                        fontSize = 12.sp,
                        color = TextTertiary,
                    )
                }

                Button(
                    onClick = onAddAlarm,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(NexCornerRadius.control),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryBlue,
                        contentColor = TextOnPrimary,
                    ),
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(S.calendarAddForDay, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            if (datedGroupsOnDay.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    datedGroupsOnDay.forEach { folder ->
                        val groupColor = parseHexOrDefault(folder.color, PrimaryBlue)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(NexCornerRadius.compact))
                                .background(groupColor.copy(alpha = 0.12f))
                                .border(1.dp, groupColor.copy(alpha = 0.3f), RoundedCornerShape(NexCornerRadius.compact))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ScheduleGroupIcon(
                                savedValue = folder.emoji,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = groupColor,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = folder.name,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = S.calendarGroupBadge,
                                    fontSize = 11.sp,
                                    color = groupColor,
                                )
                            }
                            TextButton(
                                onClick = { onEditFolderDates(folder) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                Icon(
                                    Icons.Default.DateRange,
                                    contentDescription = null,
                                    tint = groupColor,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(S.calendarEditGroupDates, fontSize = 12.sp, color = groupColor)
                            }
                            if (date == today) {
                                NexToggle(
                                    checked = folder.isEnabled,
                                    onCheckedChange = { onToggleFolder(folder.id) },
                                )
                            }
                        }
                    }
                }
            }

            if (entries.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = S.calendarNoAlarmsOnDay,
                        fontSize = 14.sp,
                        color = TextTertiary,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(entries, key = { "${it.alarm.id}_${it.date}" }) { entry ->
                        val accent = parseHexOrDefault(entry.accentColorHex, PrimaryBlue)
                        val folderEffectiveOnDate = when {
                            entry.source == CalendarSchedulePlanner.EntrySource.DATED_GROUP && date != today -> true
                            else -> entry.folder?.isEnabled ?: true
                        }
                        val active = entry.alarm.isEnabled && folderEffectiveOnDate
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(NexCornerRadius.control))
                                .background(DarkCard.copy(alpha = if (entry.isPast) 0.5f else 0.9f))
                                .border(1.dp, DarkBorder.copy(alpha = 0.45f), RoundedCornerShape(NexCornerRadius.control))
                                .clickable { onAlarmClick(entry.alarm) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.5.dp)
                                    .height(34.dp)
                                    .clip(CircleShape)
                                    .background(if (active && !entry.isPast) accent else TextTertiary.copy(alpha = 0.4f)),
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = String.format(
                                            Locale.getDefault(),
                                            "%02d:%02d",
                                            entry.alarm.hour,
                                            entry.alarm.minute,
                                        ),
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (active && !entry.isPast) TextPrimary else TextTertiary,
                                        style = tabularStyle,
                                    )
                                    if (entry.isPast) {
                                        Text(
                                            text = S.calendarPastBadge,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = TextTertiary,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(DarkSurface)
                                                .padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    if (entry.alarm.title.isNotBlank()) {
                                        Text(
                                            text = entry.alarm.title,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (entry.isPast) TextTertiary else TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    entry.folder?.let { f ->
                                        Text(
                                            text = f.name,
                                            fontSize = 11.sp,
                                            color = accent,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(accent.copy(alpha = 0.14f))
                                                .padding(horizontal = 6.dp, vertical = 1.dp),
                                        )
                                    }
                                }
                            }
                            NexToggle(
                                checked = entry.alarm.isEnabled,
                                onCheckedChange = { onAlarmToggle(entry.alarm) },
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun parseHexOrDefault(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    return runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)
}
