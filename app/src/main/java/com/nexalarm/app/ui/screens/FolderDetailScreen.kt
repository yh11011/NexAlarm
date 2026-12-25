package com.nexalarm.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexalarm.app.data.model.AlarmEntity
import com.nexalarm.app.data.model.FolderEntity
import com.nexalarm.app.ui.components.AlarmCard
import com.nexalarm.app.ui.components.FolderAutoScheduleDialog
import com.nexalarm.app.ui.components.NexBackTopBar
import com.nexalarm.app.ui.components.NexEmptyState
import com.nexalarm.app.ui.components.NexThemedFab
import com.nexalarm.app.ui.components.NexToggle
import com.nexalarm.app.ui.components.formatFolderAutoScheduleSummary
import com.nexalarm.app.ui.theme.*

@Composable
fun FolderDetailScreen(
    folder: FolderEntity?,
    alarms: List<AlarmEntity>,
    isPremium: Boolean = false,
    onBack: () -> Unit,
    onToggleFolder: () -> Unit,
    onAddAlarm: () -> Unit,
    onAlarmClick: (AlarmEntity) -> Unit,
    onUpdateAutoSchedule: (Boolean, List<Int>, String, List<String>) -> Unit = { _, _, _, _ -> },
) {
    if (folder == null) return

    val folderAlarms = alarms.filter { it.folderId == folder.id }
    var showAutoScheduleDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            NexBackTopBar(
                title = folder.name,
                subtitle = S.alarmCount(folderAlarms.size),
                onBack = onBack,
                trailing = {
                    NexToggle(
                        checked = folder.isEnabled,
                        onCheckedChange = { onToggleFolder() }
                    )
                }
            )

            if (!folder.isSystem) {
                val hasAuto = folder.hasActiveAutoSchedule
                val scheduleText = formatFolderAutoScheduleSummary(folder)
                NexThemedCardBox(
                    active = hasAuto,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clickable { showAutoScheduleDialog = true },
                    contentPaddingModifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            contentDescription = null,
                            tint = if (hasAuto) PrimaryBlue else TextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = S.folderAutoSchedule,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextPrimary,
                            )
                            Text(
                                text = scheduleText,
                                fontSize = 12.sp,
                                color = if (hasAuto) PrimaryBlue else TextTertiary,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = TextTertiary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            if (!folder.isEnabled && folderAlarms.isNotEmpty()) {
                Text(
                    text = S.groupPausedHint,
                    fontSize = 13.sp,
                    color = TextTertiary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                )
            }

            if (folderAlarms.isEmpty()) {
                NexEmptyState(
                    title = S.emptyFolder,
                    subtitle = S.tapPlusToAdd,
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(folderAlarms, key = { it.id }) { alarm ->
                        AlarmCard(
                            alarm = alarm,
                            folder = null,
                            onClick = { onAlarmClick(alarm) },
                            onToggle = {},
                            showToggle = false,
                            groupEnabled = folder.isEnabled
                        )
                    }
                }
            }
        }

        NexThemedFab(
            onClick = onAddAlarm,
            contentDescription = S.newAlarm,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(16.dp),
        )
    }

    if (showAutoScheduleDialog) {
        FolderAutoScheduleDialog(
            folder = folder,
            isPremium = isPremium,
            onSave = { enabled, days, mode, dates ->
                onUpdateAutoSchedule(enabled, days, mode, dates)
                showAutoScheduleDialog = false
            },
            onDismiss = { showAutoScheduleDialog = false },
        )
    }
}
