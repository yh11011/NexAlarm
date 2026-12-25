package com.nexalarm.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexalarm.app.ui.theme.*
import com.nexalarm.app.util.FolderScheduleEngine

@Composable
fun NewFolderDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (name: String, emoji: String, autoScheduleEnabled: Boolean, autoActiveDays: List<Int>) -> Unit
) {
    if (!visible) return

    var name by remember { mutableStateOf("") }
    var selectedIconId by remember { mutableStateOf("briefcase") }
    var autoScheduleEnabled by remember { mutableStateOf(false) }
    var autoActiveDays by remember { mutableStateOf(FolderScheduleEngine.WEEKDAYS) }
    val canConfirm = name.isNotBlank() && (!autoScheduleEnabled || autoActiveDays.isNotEmpty())

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        shape = RoundedCornerShape(NexCornerRadius.card),
        title = {
            Text(
                text = S.newFolder,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text(S.folderNameHint, color = TextTertiary, fontSize = 14.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(NexCornerRadius.control),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = DarkCard,
                        focusedContainerColor = DarkCard,
                        unfocusedBorderColor = DarkBorder.copy(alpha = 0.6f),
                        focusedBorderColor = PrimaryBlue,
                        cursorColor = PrimaryBlue,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                LazyVerticalGrid(
                    columns = GridCells.Fixed(5),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(124.dp)
                ) {
                    items(scheduleGroupIconOptions) { option ->
                        val isSelected = option.id == selectedIconId
                        Box(
                            modifier = Modifier
                                .height(58.dp)
                                .clip(RoundedCornerShape(NexCornerRadius.compact))
                                .background(if (isSelected) AccentDim else DarkCard)
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) PrimaryBlue else DarkBorder.copy(alpha = 0.4f),
                                    shape = RoundedCornerShape(NexCornerRadius.compact)
                                )
                                .clickable { selectedIconId = option.id },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                ScheduleGroupIcon(
                                    savedValue = option.id,
                                    contentDescription = option.displayLabel,
                                    modifier = Modifier.size(19.dp),
                                    tint = if (isSelected) PrimaryBlue else TextSecondary
                                )
                                Text(
                                    text = option.displayLabel,
                                    fontSize = 10.sp,
                                    color = if (isSelected) PrimaryBlue else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = DarkBorder.copy(alpha = 0.45f))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { autoScheduleEnabled = !autoScheduleEnabled },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = S.folderAutoSchedule,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextPrimary,
                        )
                        Text(
                            text = S.folderAutoScheduleDesc,
                            fontSize = 11.sp,
                            color = TextSecondary,
                        )
                    }
                    NexToggle(
                        checked = autoScheduleEnabled,
                        onCheckedChange = { autoScheduleEnabled = it },
                    )
                }

                if (autoScheduleEnabled) {
                    FolderWeekdaySelector(
                        selectedDays = autoActiveDays,
                        onSelectedDaysChange = { autoActiveDays = it },
                    )
                    if (autoActiveDays.isEmpty()) {
                        Text(
                            text = S.folderAutoScheduleSelectDayError,
                            fontSize = 12.sp,
                            color = DangerRed,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (canConfirm) {
                        val days = if (autoScheduleEnabled) FolderScheduleEngine.normalizeDays(autoActiveDays) else emptyList()
                        onConfirm(name.trim(), selectedIconId, autoScheduleEnabled, days)
                    }
                },
                enabled = canConfirm,
                shape = RoundedCornerShape(NexCornerRadius.control),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryBlue,
                    contentColor = TextOnPrimary,
                    disabledContainerColor = DarkCard,
                    disabledContentColor = TextTertiary
                )
            ) {
                Text(S.create, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(S.cancel, color = TextSecondary)
            }
        }
    )
}
