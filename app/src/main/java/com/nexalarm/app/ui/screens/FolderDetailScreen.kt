package com.nexalarm.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexalarm.app.data.model.AlarmEntity
import com.nexalarm.app.data.model.FolderEntity
import com.nexalarm.app.ui.components.AlarmCard
import com.nexalarm.app.ui.components.NexBackTopBar
import com.nexalarm.app.ui.components.NexEmptyState
import com.nexalarm.app.ui.components.NexToggle
import com.nexalarm.app.ui.theme.*

@Composable
fun FolderDetailScreen(
    folder: FolderEntity?,
    alarms: List<AlarmEntity>,
    onBack: () -> Unit,
    onToggleFolder: () -> Unit,
    onAddAlarm: () -> Unit,
    onAlarmClick: (AlarmEntity) -> Unit,
) {
    if (folder == null) return

    val folderAlarms = alarms.filter { it.folderId == folder.id }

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

        FloatingActionButton(
            onClick = onAddAlarm,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(16.dp),
            containerColor = PrimaryBlue,
            contentColor = TextOnPrimary,
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = S.newAlarm, tint = TextOnPrimary)
        }
    }
}
