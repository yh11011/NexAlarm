package com.nexalarm.app.ui.components.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexalarm.app.data.model.FocusSchedule
import com.nexalarm.app.ui.components.WheelPicker
import com.nexalarm.app.ui.theme.*
import java.util.Locale

@Composable
fun FocusScheduleDialog(
    initialSchedule: FocusSchedule?,
    onSave: (FocusSchedule) -> Unit,
    onDelete: ((FocusSchedule) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    var label by remember(initialSchedule) { mutableStateOf(initialSchedule?.label ?: "") }
    var startHour by remember(initialSchedule) { mutableIntStateOf(initialSchedule?.startHour ?: 9) }
    var startMinute by remember(initialSchedule) { mutableIntStateOf(initialSchedule?.startMinute ?: 0) }
    var endHour by remember(initialSchedule) { mutableIntStateOf(initialSchedule?.endHour ?: 12) }
    var endMinute by remember(initialSchedule) { mutableIntStateOf(initialSchedule?.endMinute ?: 0) }
    var selectedDays by remember(initialSchedule) {
        mutableStateOf(initialSchedule?.repeatDays ?: FocusSchedule.WEEKDAYS)
    }
    var editingStart by remember { mutableStateOf(true) }

    val startTotal = startHour * 60 + startMinute
    val endTotal = endHour * 60 + endMinute
    val isSameTime = startTotal == endTotal
    val isOvernight = endTotal < startTotal
    val canSave = !isSameTime && selectedDays.isNotEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        shape = RoundedCornerShape(NexCornerRadius.card),
        title = {
            Text(
                text = if (initialSchedule == null) S.focusNewSchedule else S.focusEditSchedule,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { if (it.length <= 24) label = it },
                    placeholder = { Text(S.focusLabelHint, color = TextSecondary, fontSize = 13.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = PrimaryBlue,
                        unfocusedBorderColor = DarkBorder,
                    ),
                )

                // Start / End time selector tabs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TimeSlotTab(
                        title = S.focusStartTime,
                        timeText = formatHourMinute(startHour, startMinute),
                        selected = editingStart,
                        onClick = { editingStart = true },
                        modifier = Modifier.weight(1f),
                    )
                    TimeSlotTab(
                        title = S.focusEndTime,
                        timeText = formatHourMinute(endHour, endMinute),
                        selected = !editingStart,
                        onClick = { editingStart = false },
                        modifier = Modifier.weight(1f),
                    )
                }

                // Inline wheel picker for whichever slot is active
                key(editingStart) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(NexCornerRadius.compact))
                            .background(DarkCard.copy(alpha = 0.55f))
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        WheelPicker(
                            items = (0..23).toList(),
                            selectedItem = if (editingStart) startHour else endHour,
                            onItemSelected = { h ->
                                if (editingStart) startHour = h else endHour = h
                            },
                            label = S.hourFullLabel,
                            itemHeightDp = 38.dp,
                            visibleItemCount = 3,
                            selectedFontSize = 28.sp,
                            otherFontSize = 16.sp,
                            pickerWidth = 76.dp,
                        )
                        Text(
                            text = ":",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Light,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 14.dp),
                        )
                        WheelPicker(
                            items = (0..59).toList(),
                            selectedItem = if (editingStart) startMinute else endMinute,
                            onItemSelected = { m ->
                                if (editingStart) startMinute = m else endMinute = m
                            },
                            label = S.minuteFullLabel,
                            itemHeightDp = 38.dp,
                            visibleItemCount = 3,
                            selectedFontSize = 28.sp,
                            otherFontSize = 16.sp,
                            pickerWidth = 76.dp,
                        )
                    }
                }

                if (isOvernight) {
                    Text(
                        text = S.focusOvernightHint(formatHourMinute(endHour, endMinute)),
                        fontSize = 12.sp,
                        color = PrimaryBlue,
                    )
                } else if (isSameTime) {
                    Text(
                        text = S.focusSameTimeError,
                        fontSize = 12.sp,
                        color = DangerRed,
                    )
                }

                // Weekday quick presets
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PresetDayChip(
                            text = S.everyDay,
                            selected = selectedDays == FocusSchedule.ALL_DAYS,
                            onClick = { selectedDays = FocusSchedule.ALL_DAYS },
                            modifier = Modifier.weight(1f),
                        )
                        PresetDayChip(
                            text = S.weekdays,
                            selected = selectedDays == FocusSchedule.WEEKDAYS,
                            onClick = { selectedDays = FocusSchedule.WEEKDAYS },
                            modifier = Modifier.weight(1f),
                        )
                        PresetDayChip(
                            text = S.weekend,
                            selected = selectedDays == FocusSchedule.WEEKEND,
                            onClick = { selectedDays = FocusSchedule.WEEKEND },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Individual day chips (Mon..Sun = 1..7)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        (1..7).forEach { day ->
                            val isSelected = day in selectedDays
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
                                        selectedDays = if (isSelected) {
                                            selectedDays - day
                                        } else {
                                            selectedDays + day
                                        }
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

                    if (selectedDays.isEmpty()) {
                        Text(
                            text = S.focusSelectDayError,
                            fontSize = 12.sp,
                            color = DangerRed,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSave,
                onClick = {
                    val saved = FocusSchedule(
                        id = initialSchedule?.id ?: java.util.UUID.randomUUID().toString(),
                        label = label.trim(),
                        startHour = startHour,
                        startMinute = startMinute,
                        endHour = endHour,
                        endMinute = endMinute,
                        repeatDays = selectedDays,
                        isEnabled = initialSchedule?.isEnabled ?: true,
                    )
                    onSave(saved)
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
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (initialSchedule != null && onDelete != null) {
                    TextButton(onClick = { onDelete(initialSchedule) }) {
                        Text(S.focusDeleteSchedule, color = DangerRed)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(S.cancel, color = TextSecondary)
                }
            }
        },
    )
}

@Composable
private fun TimeSlotTab(
    title: String,
    timeText: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(NexCornerRadius.compact))
            .background(if (selected) PrimaryBlue.copy(alpha = 0.14f) else DarkCard.copy(alpha = 0.6f))
            .border(
                width = 1.dp,
                color = if (selected) PrimaryBlue else DarkBorder,
                shape = RoundedCornerShape(NexCornerRadius.compact),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = title,
            fontSize = 11.sp,
            color = if (selected) PrimaryBlue else TextSecondary,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = timeText,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) TextPrimary else TextSecondary,
        )
    }
}

@Composable
private fun PresetDayChip(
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

internal fun formatHourMinute(hour: Int, minute: Int): String =
    String.format(Locale.US, "%02d:%02d", hour, minute)
