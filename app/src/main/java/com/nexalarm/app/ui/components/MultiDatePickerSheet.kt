package com.nexalarm.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexalarm.app.ui.theme.*
import com.nexalarm.app.util.AlarmTimeCalculator
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/**
 * 緊湊多選日期月曆組件（供 AlarmEditScreen 與 FolderAutoScheduleDialog 共用）
 */
@Composable
fun InlineMultiDateCalendar(
    selectedDates: List<String>,
    onSelectedDatesChange: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
    allowPastDates: Boolean = false,
) {
    val today = remember { LocalDate.now() }
    val normalized = remember(selectedDates) { AlarmTimeCalculator.normalizeDates(selectedDates) }
    val selectedSet = remember(normalized) { normalized.toHashSet() }
    val initialMonth = remember(normalized) {
        val firstUpcoming = normalized.map(LocalDate::parse).firstOrNull { !it.isBefore(today) }
            ?: normalized.firstOrNull()?.let(LocalDate::parse)
            ?: today
        YearMonth.from(firstUpcoming)
    }
    var visibleMonth by remember { mutableStateOf(initialMonth) }
    val haptic = LocalHapticFeedback.current
    val tabularStyle = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Month navigation header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(
                onClick = { visibleMonth = visibleMonth.minusMonths(1) },
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = null,
                    tint = TextSecondary,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = S.calendarMonthTitle(visibleMonth.year, visibleMonth.monthValue),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    style = tabularStyle,
                )
                if (visibleMonth != YearMonth.from(today)) {
                    Text(
                        text = S.today,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = PrimaryBlue,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(AccentDim)
                            .clickable { visibleMonth = YearMonth.from(today) }
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }

            IconButton(
                onClick = { visibleMonth = visibleMonth.plusMonths(1) },
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = TextSecondary,
                )
            }
        }

        // Weekday headers (Sun..Sat, matching Google Calendar layout)
        val weekdayOrder = listOf(7, 1, 2, 3, 4, 5, 6)
        Row(modifier = Modifier.fillMaxWidth()) {
            weekdayOrder.forEach { isoDay ->
                Text(
                    text = S.weekdayShort(isoDay),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Day grid
        val firstOfMonth = visibleMonth.atDay(1)
        val leadingBlanks = if (firstOfMonth.dayOfWeek == DayOfWeek.SUNDAY) 0 else firstOfMonth.dayOfWeek.value
        val daysInMonth = visibleMonth.lengthOfMonth()
        val totalCells = ((leadingBlanks + daysInMonth + 6) / 7) * 7
        val weeks = totalCells / 7

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (week in 0 until weeks) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    for (col in 0 until 7) {
                        val cellIndex = week * 7 + col
                        val dayNum = cellIndex - leadingBlanks + 1
                        if (dayNum !in 1..daysInMonth) {
                            Spacer(modifier = Modifier.weight(1f).height(36.dp))
                        } else {
                            val date = visibleMonth.atDay(dayNum)
                            val iso = date.toString()
                            val isSelected = iso in selectedSet
                            val isToday = date == today
                            val isPast = date.isBefore(today)
                            val clickable = allowPastDates || !isPast || isSelected

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isSelected -> PrimaryBlue
                                                isToday -> AccentDim
                                                else -> Color.Transparent
                                            }
                                        )
                                        .then(
                                            if (isToday && !isSelected) {
                                                Modifier.border(1.dp, PrimaryBlue.copy(alpha = 0.65f), CircleShape)
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clickable(enabled = clickable) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            val next = if (isSelected) {
                                                normalized - iso
                                            } else {
                                                (normalized + iso).distinct().sorted()
                                            }
                                            onSelectedDatesChange(next)
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = dayNum.toString(),
                                        fontSize = 13.sp,
                                        fontWeight = when {
                                            isSelected || isToday -> FontWeight.SemiBold
                                            else -> FontWeight.Normal
                                        },
                                        color = when {
                                            isSelected -> TextOnPrimary
                                            isPast -> TextTertiary.copy(alpha = 0.45f)
                                            isToday -> PrimaryBlue
                                            else -> TextPrimary
                                        },
                                        style = tabularStyle,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Compact footer summary + clear
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (normalized.isEmpty()) S.selectDatesHint else S.selectedDatesCount(normalized.size),
                fontSize = 12.sp,
                color = if (normalized.isEmpty()) TextTertiary else PrimaryBlue,
                fontWeight = if (normalized.isEmpty()) FontWeight.Normal else FontWeight.Medium,
            )
            if (normalized.isNotEmpty()) {
                Text(
                    text = S.clearDate,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DangerRed,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onSelectedDatesChange(emptyList()) }
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
    }
}

/**
 * 底部彈出式多選日期月曆（供 AlarmEditScreen 使用，保持編輯主頁簡潔）
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiDatePickerSheet(
    initialDates: List<String>,
    onConfirm: (List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    var draftDates by remember(initialDates) {
        mutableStateOf(AlarmTimeCalculator.normalizeDates(initialDates))
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = S.selectDates,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
            )

            InlineMultiDateCalendar(
                selectedDates = draftDates,
                onSelectedDatesChange = { draftDates = it },
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(NexCornerRadius.control),
                    border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder),
                ) {
                    Text(S.cancel, color = TextSecondary, fontWeight = FontWeight.Medium)
                }
                Button(
                    onClick = { onConfirm(draftDates) },
                    modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(NexCornerRadius.control),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryBlue,
                        contentColor = TextOnPrimary,
                    ),
                ) {
                    Text(S.confirm, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

fun formatShortDateLabel(isoDate: String): String {
    val parsed = runCatching { LocalDate.parse(isoDate) }.getOrNull() ?: return isoDate
    return "${parsed.monthValue}/${parsed.dayOfMonth}"
}
