package com.nexalarm.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.nexalarm.app.ui.components.NexEmptyState
import com.nexalarm.app.ui.components.NexSegmentedRow
import com.nexalarm.app.ui.components.NexTopBar
import com.nexalarm.app.ui.components.rememberCountdownText
import com.nexalarm.app.ui.theme.*

@Composable
fun AlarmScreen(
    alarms: List<AlarmEntity>,
    folders: List<FolderEntity>,
    onAlarmClick: (AlarmEntity) -> Unit,
    onAlarmToggle: (AlarmEntity) -> Unit
) {
    val openMenu = LocalMenuAction.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(S.single, S.repeat)

    val filteredAlarms = when (selectedTab) {
        0 -> alarms.filter { !it.isRecurring }
        1 -> alarms.filter { it.isRecurring }
        else -> alarms
    }
    val countdown = rememberCountdownText(filteredAlarms, folders)
    val enabledCount = filteredAlarms.count { alarm ->
        val folderEnabled = alarm.folderId?.let { id -> folders.find { it.id == id }?.isEnabled ?: true } ?: true
        alarm.isEnabled && folderEnabled
    }

    Column(modifier = Modifier.fillMaxSize()) {
        NexTopBar(title = S.alarm, onMenuClick = openMenu)

        NexSegmentedRow(
            options = tabs,
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
        )

        if (filteredAlarms.isEmpty()) {
            val title = when (selectedTab) {
                0 -> S.noSingleAlarms
                else -> S.noRepeatAlarms
            }
            NexEmptyState(
                title = title,
                subtitle = S.tapPlusToAdd,
                modifier = Modifier.weight(1f)
            )
        } else {
            AlarmHeroStatus(
                countdown = countdown,
                alarmCount = filteredAlarms.size,
                enabledCount = enabledCount
            )
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredAlarms, key = { it.id }) { alarm ->
                    AlarmCard(
                        alarm = alarm,
                        folder = folders.find { it.id == alarm.folderId },
                        onClick = { onAlarmClick(alarm) },
                        onToggle = { onAlarmToggle(alarm) }
                    )
                }
            }
        }
    }
}

/**
 * Clean, card-free editorial countdown header (inspired by modern Clock apps).
 * Eliminates the bulky bordered summary box while keeping next-alarm status prominent.
 */
@Composable
private fun AlarmHeroStatus(
    countdown: String,
    alarmCount: Int,
    enabledCount: Int
) {
    val hasActiveCountdown = countdown.isNotEmpty()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = S.nextAlarmShort,
                style = MaterialTheme.typography.labelSmall,
                color = if (hasActiveCountdown) PrimaryBlue else TextTertiary
            )
            Text(
                text = "$enabledCount / $alarmCount ${S.enabledShort}",
                fontSize = 12.sp,
                color = TextTertiary,
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
            )
        }
        Text(
            text = countdown.ifEmpty { S.allAlarmsOff },
            fontSize = if (hasActiveCountdown) 24.sp else 19.sp,
            fontWeight = if (hasActiveCountdown) FontWeight.SemiBold else FontWeight.Medium,
            color = if (hasActiveCountdown) TextPrimary else TextSecondary,
            lineHeight = 30.sp
        )
    }
}
