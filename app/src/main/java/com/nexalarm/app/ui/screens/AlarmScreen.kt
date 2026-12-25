package com.nexalarm.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexalarm.app.data.model.AlarmEntity
import com.nexalarm.app.data.model.FolderEntity
import com.nexalarm.app.ui.components.AlarmCard
import com.nexalarm.app.ui.components.NexEmptyState
import com.nexalarm.app.ui.components.NexSectionHeader
import com.nexalarm.app.ui.components.NexSegmentedRow
import com.nexalarm.app.ui.components.NexTopBar
import com.nexalarm.app.ui.components.rememberCountdownText
import com.nexalarm.app.ui.components.settings.NexThemeGallerySheet
import com.nexalarm.app.ui.theme.*
import com.nexalarm.app.util.AlarmScheduler
import com.nexalarm.app.util.AppSettingsProvider
import com.nexalarm.app.util.ScheduleGroupPlanner
import java.util.Locale

@Composable
fun AlarmScreen(
    alarms: List<AlarmEntity>,
    folders: List<FolderEntity>,
    isPremium: Boolean = false,
    onAlarmClick: (AlarmEntity) -> Unit,
    onAlarmToggle: (AlarmEntity) -> Unit
) {
    val openMenu = LocalMenuAction.current
    val context = LocalContext.current
    val scheduler = remember(context) { AlarmScheduler(context) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var showThemeGallery by remember { mutableStateOf(false) }
    val currentTheme = AppSettingsProvider.currentThemeMutableState.value.toSupportedTheme()
    val tabs = listOf(S.single, S.repeat)

    val appZone = remember(context) {
        com.nexalarm.app.util.FolderScheduleController
            .resolveTimeZone(com.nexalarm.app.data.SettingsManager(context))
            .toZoneId()
    }
    // Exclude alarms belonging to user-created schedule groups so they only live inside their group
    val standaloneAlarms = remember(alarms, folders) {
        ScheduleGroupPlanner.standaloneAlarms(alarms, folders)
    }
    val filteredAlarms = remember(standaloneAlarms, selectedTab, isPremium, appZone) {
        val now = java.time.Instant.now()
        when (selectedTab) {
            0 -> standaloneAlarms.filter { alarm ->
                if (alarm.isRecurring) return@filter false
                // Pro 模式下，已完成且停用的過去日期鬧鐘留存於「日曆」歷史中，避免塞滿單次清單
                if (isPremium && alarm.hasScheduledDates() && !alarm.isEnabled &&
                    !com.nexalarm.app.util.AlarmTimeCalculator.hasFutureTrigger(alarm, now, appZone)
                ) {
                    return@filter false
                }
                true
            }
            1 -> standaloneAlarms.filter { it.isRecurring }
            else -> standaloneAlarms
        }
    }
    val folderById = remember(folders) { folders.associateBy { it.id } }
    val statusPartition = remember(filteredAlarms) {
        ScheduleGroupPlanner.partitionAlarmsByEnabled(filteredAlarms)
    }
    val countdown = rememberCountdownText(filteredAlarms, folders)
    val enabledAlarms = statusPartition.active
    val nextAlarmTimeText = remember(enabledAlarms) {
        val now = System.currentTimeMillis()
        val next = enabledAlarms
            .mapNotNull { alarm ->
                val trigger = scheduler.getNextTriggerTime(alarm)
                if (trigger > now) alarm to trigger else null
            }
            .minByOrNull { it.second }
            ?.first
        next?.let { String.format(Locale.getDefault(), "%02d:%02d", it.hour, it.minute) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        NexTopBar(
            title = S.alarm,
            onMenuClick = openMenu,
            trailing = {
                IconButton(onClick = { showThemeGallery = true }) {
                    ThemeAssetIcon(
                        asset = LocalThemePack.current.icons.themePalette,
                        contentDescription = S.quickThemeSwitch,
                        tint = PrimaryBlue,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        )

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
                nextAlarmTimeText = nextAlarmTimeText,
                alarmCount = filteredAlarms.size,
                enabledCount = enabledAlarms.size
            )
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (statusPartition.active.isNotEmpty()) {
                    item(key = "header_active") {
                        NexSectionHeader(
                            title = S.statusActive,
                            trailing = statusPartition.active.size.toString(),
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                    }
                    items(statusPartition.active, key = { it.id }) { alarm ->
                        AlarmCard(
                            alarm = alarm,
                            folder = alarm.folderId?.let { folderById[it] }?.takeIf { !it.isSystem },
                            onClick = { onAlarmClick(alarm) },
                            onToggle = { onAlarmToggle(alarm) }
                        )
                    }
                }
                if (statusPartition.inactive.isNotEmpty()) {
                    item(key = "header_inactive") {
                        NexSectionHeader(
                            title = S.statusInactive,
                            trailing = statusPartition.inactive.size.toString(),
                            modifier = Modifier.padding(
                                start = 4.dp,
                                end = 4.dp,
                                top = if (statusPartition.active.isNotEmpty()) 8.dp else 2.dp,
                                bottom = 2.dp,
                            ),
                        )
                    }
                    items(statusPartition.inactive, key = { it.id }) { alarm ->
                        AlarmCard(
                            alarm = alarm,
                            folder = alarm.folderId?.let { folderById[it] }?.takeIf { !it.isSystem },
                            onClick = { onAlarmClick(alarm) },
                            onToggle = { onAlarmToggle(alarm) }
                        )
                    }
                }
            }
        }
    }

    if (showThemeGallery) {
        NexThemeGallerySheet(
            currentTheme = currentTheme,
            onSelectTheme = { AppSettingsProvider.setTheme(it) },
            onDismiss = { showThemeGallery = false }
        )
    }
}

/**
 * Comfortable ambient status header summarizing next ring countdown, target clock,
 * and active alarm count without visual clutter.
 */
@Composable
private fun AlarmHeroStatus(
    countdown: String,
    nextAlarmTimeText: String?,
    alarmCount: Int,
    enabledCount: Int
) {
    val hasActiveCountdown = countdown.isNotEmpty()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .nexGlassSurface(NexCornerRadius.card, elevated = hasActiveCountdown)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (hasActiveCountdown) PrimaryBlue else TextTertiary.copy(alpha = 0.45f))
                )
                Text(
                    text = S.nextAlarmShort,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (hasActiveCountdown) PrimaryBlue else TextTertiary
                )
                if (hasActiveCountdown && nextAlarmTimeText != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(AccentDim)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = nextAlarmTimeText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryBlue,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (hasActiveCountdown) AccentDim else DarkCard.copy(alpha = 0.7f))
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "$enabledCount / $alarmCount ${S.enabledShort}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (hasActiveCountdown) PrimaryBlue else TextTertiary,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
            }
        }
        Text(
            text = countdown.ifEmpty { S.allAlarmsOff },
            fontSize = if (hasActiveCountdown) 21.sp else 17.sp,
            fontWeight = if (hasActiveCountdown) FontWeight.SemiBold else FontWeight.Medium,
            color = if (hasActiveCountdown) TextPrimary else TextSecondary,
            lineHeight = 28.sp
        )
    }
}
