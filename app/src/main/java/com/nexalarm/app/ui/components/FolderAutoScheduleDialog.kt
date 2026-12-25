package com.nexalarm.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexalarm.app.data.model.FolderEntity
import com.nexalarm.app.ui.theme.*
import com.nexalarm.app.util.FolderScheduleEngine
import java.time.LocalDate

@Composable
fun FolderAutoScheduleDialog(
    folder: FolderEntity,
    isPremium: Boolean = false,
    onSave: (enabled: Boolean, activeDays: List<Int>, mode: String, activeDates: List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    var enabled by remember(folder.id, folder.autoScheduleEnabled) {
        mutableStateOf(folder.autoScheduleEnabled)
    }
    var scheduleMode by remember(folder.id, folder.autoScheduleMode, isPremium) {
        mutableStateOf(
            if (isPremium) FolderScheduleEngine.normalizeMode(folder.autoScheduleMode)
            else FolderScheduleEngine.MODE_WEEKDAYS
        )
    }
    var selectedDays by remember(folder.id, folder.autoActiveDays) {
        val initial = FolderScheduleEngine.normalizeDays(folder.autoActiveDays)
        mutableStateOf(if (initial.isEmpty()) FolderScheduleEngine.WEEKDAYS else initial)
    }
    var selectedDates by remember(folder.id, folder.autoActiveDates) {
        mutableStateOf(FolderScheduleEngine.normalizeDates(folder.autoActiveDates))
    }

    val isDateMode = isPremium && scheduleMode == FolderScheduleEngine.MODE_DATES
    val canSave = !enabled || if (isDateMode) selectedDates.isNotEmpty() else selectedDays.isNotEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        shape = RoundedCornerShape(NexCornerRadius.card),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = S.folderAutoSchedule,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                )
                Text(
                    text = folder.name,
                    fontSize = 13.sp,
                    color = TextSecondary,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { enabled = !enabled },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = S.folderAutoSchedule,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextPrimary,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = S.folderAutoScheduleDesc,
                            fontSize = 12.sp,
                            color = TextSecondary,
                        )
                    }
                    NexToggle(
                        checked = enabled,
                        onCheckedChange = { enabled = it },
                    )
                }

                if (enabled) {
                    // Pro 模式下提供「依星期｜指定日期」互斥 2 選 1 模式切換
                    if (isPremium) {
                        NexSegmentedRow(
                            options = listOf(S.scheduleModeWeekdays, S.scheduleModeDates),
                            selectedIndex = if (isDateMode) 1 else 0,
                            onSelect = { idx ->
                                scheduleMode = if (idx == 1) {
                                    FolderScheduleEngine.MODE_DATES
                                } else {
                                    FolderScheduleEngine.MODE_WEEKDAYS
                                }
                            },
                        )
                    }

                    if (isDateMode) {
                        InlineMultiDateCalendar(
                            selectedDates = selectedDates,
                            onSelectedDatesChange = { selectedDates = it },
                            allowPastDates = false,
                        )
                        if (selectedDates.isEmpty()) {
                            Text(
                                text = S.folderAutoScheduleSelectDateError,
                                fontSize = 12.sp,
                                color = DangerRed,
                            )
                        } else {
                            val today = remember { LocalDate.now() }
                            val upcoming = selectedDates.count { iso ->
                                !LocalDate.parse(iso).isBefore(today)
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(NexCornerRadius.compact))
                                    .background(DarkCard.copy(alpha = 0.65f))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = S.folderDateScheduleDetailHint(selectedDates.size, upcoming),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = PrimaryBlue,
                                    lineHeight = 17.sp,
                                )
                                Text(
                                    text = S.folderAutoScheduleManualHint,
                                    fontSize = 11.sp,
                                    color = TextTertiary,
                                    lineHeight = 16.sp,
                                )
                            }
                        }
                    } else {
                        FolderWeekdaySelector(
                            selectedDays = selectedDays,
                            onSelectedDaysChange = { selectedDays = it },
                        )

                        if (selectedDays.isEmpty()) {
                            Text(
                                text = S.folderAutoScheduleSelectDayError,
                                fontSize = 12.sp,
                                color = DangerRed,
                            )
                        } else {
                            val summary = if (selectedDays == FolderScheduleEngine.ALL_DAYS) {
                                S.folderAutoScheduleAllDaysHint
                            } else {
                                S.folderAutoScheduleSummary(formatFolderAutoDaysSummary(selectedDays))
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(NexCornerRadius.compact))
                                    .background(DarkCard.copy(alpha = 0.65f))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = summary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = PrimaryBlue,
                                    lineHeight = 17.sp,
                                )
                                Text(
                                    text = S.folderAutoScheduleManualHint,
                                    fontSize = 11.sp,
                                    color = TextTertiary,
                                    lineHeight = 16.sp,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSave,
                onClick = {
                    if (!enabled) {
                        onSave(false, emptyList(), FolderScheduleEngine.MODE_WEEKDAYS, emptyList())
                    } else if (isDateMode) {
                        onSave(
                            true,
                            emptyList(),
                            FolderScheduleEngine.MODE_DATES,
                            FolderScheduleEngine.normalizeDates(selectedDates),
                        )
                    } else {
                        onSave(
                            true,
                            FolderScheduleEngine.normalizeDays(selectedDays),
                            FolderScheduleEngine.MODE_WEEKDAYS,
                            emptyList(),
                        )
                    }
                },
            ) {
                Text(
                    text = S.save,
                    color = if (canSave) PrimaryBlue else TextTertiary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(S.cancel, color = TextSecondary)
            }
        },
    )
}

@Composable
internal fun FolderWeekdaySelector(
    selectedDays: List<Int>,
    onSelectedDaysChange: (List<Int>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val normalized = FolderScheduleEngine.normalizeDays(selectedDays)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FolderPresetChip(
                text = S.weekdays,
                selected = normalized == FolderScheduleEngine.WEEKDAYS,
                onClick = { onSelectedDaysChange(FolderScheduleEngine.WEEKDAYS) },
                modifier = Modifier.weight(1f),
            )
            FolderPresetChip(
                text = S.weekend,
                selected = normalized == FolderScheduleEngine.WEEKEND,
                onClick = { onSelectedDaysChange(FolderScheduleEngine.WEEKEND) },
                modifier = Modifier.weight(1f),
            )
            FolderPresetChip(
                text = S.everyDay,
                selected = normalized == FolderScheduleEngine.ALL_DAYS,
                onClick = { onSelectedDaysChange(FolderScheduleEngine.ALL_DAYS) },
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            (1..7).forEach { day ->
                val isSelected = day in normalized
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) PrimaryBlue else DarkCard)
                        .border(
                            width = 1.dp,
                            color = if (isSelected) PrimaryBlue else DarkBorder,
                            shape = CircleShape,
                        )
                        .clickable {
                            val next = if (isSelected) {
                                normalized - day
                            } else {
                                (normalized + day).sorted()
                            }
                            onSelectedDaysChange(next)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = S.weekdayShort(day),
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) TextOnPrimary else TextSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun FolderPresetChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(NexCornerRadius.compact))
            .background(if (selected) PrimaryBlue.copy(alpha = 0.16f) else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (selected) PrimaryBlue else DarkBorder,
                shape = RoundedCornerShape(NexCornerRadius.compact),
            )
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            color = if (selected) PrimaryBlue else TextSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

fun formatFolderAutoDaysSummary(days: List<Int>): String {
    val normalized = FolderScheduleEngine.normalizeDays(days)
    return when (normalized) {
        FolderScheduleEngine.ALL_DAYS -> S.everyDay
        FolderScheduleEngine.WEEKDAYS -> S.weekdays
        FolderScheduleEngine.WEEKEND -> S.weekend
        else -> normalized.joinToString("、") { S.weekdayName(it) }
    }
}

fun formatFolderAutoScheduleSummary(folder: FolderEntity, today: LocalDate = LocalDate.now()): String {
    if (!folder.hasActiveAutoSchedule) return S.folderAutoScheduleOff
    if (folder.isDateScheduleMode) {
        val dates = FolderScheduleEngine.normalizeDates(folder.autoActiveDates)
        val next = dates.firstOrNull { iso -> !LocalDate.parse(iso).isBefore(today) }
        return S.folderDateScheduleSummary(dates.size, next?.let(::formatShortDateLabel))
    }
    return formatFolderAutoDaysSummary(folder.autoActiveDays)
}
