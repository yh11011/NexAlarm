package com.nexalarm.app.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nexalarm.app.data.model.AlarmEntity
import com.nexalarm.app.data.model.FolderEntity
import com.nexalarm.app.ui.components.AlarmReliabilityCard
import com.nexalarm.app.ui.components.NexToggle
import com.nexalarm.app.ui.components.NexTopBar
import com.nexalarm.app.ui.components.ScheduleGroupIcon
import com.nexalarm.app.ui.components.formatRepeatDays
import com.nexalarm.app.ui.components.rememberNotificationPermissionAction
import com.nexalarm.app.ui.components.settings.NexThemeGallerySheet
import com.nexalarm.app.ui.theme.*
import com.nexalarm.app.util.AlarmReliabilityChecker
import com.nexalarm.app.util.AlarmScheduler
import com.nexalarm.app.util.AppSettingsProvider
import com.nexalarm.app.util.ScheduleGroupPlanner
import com.nexalarm.app.util.TestAlarmScheduler
import java.util.Calendar
import java.util.Locale

@Composable
fun HomeScreen(
    alarms: List<AlarmEntity>,
    groups: List<FolderEntity>,
    onGoToAlarms: () -> Unit,
    onGoToGroups: () -> Unit = {},
    onAlarmClick: (AlarmEntity) -> Unit = {},
    onAlarmToggle: (AlarmEntity) -> Unit = {},
    onFolderClick: (FolderEntity) -> Unit = {},
    onFolderToggle: (Long) -> Unit = {},
) {
    val openMenu = LocalMenuAction.current
    val context = LocalContext.current
    val scheduler = remember(context) { AlarmScheduler(context) }
    var showThemeGallery by remember { mutableStateOf(false) }
    val currentTheme = AppSettingsProvider.currentThemeMutableState.value.toSupportedTheme()

    val enabledAlarms = remember(alarms, groups) {
        val now = System.currentTimeMillis()
        ScheduleGroupPlanner.activeAlarms(alarms, groups)
            .filter { scheduler.getNextTriggerTime(it) > now }
    }
    val nextAlarm = remember(enabledAlarms) {
        enabledAlarms.minByOrNull { scheduler.getNextTriggerTime(it) }
    }
    val timeUntil = nextAlarm?.let { scheduler.getTimeUntilText(it, isAppEnglish) } ?: ""

    // Partition standalone alarms and user-created groups consistently into active / inactive
    val standalonePartition = remember(alarms, groups) {
        ScheduleGroupPlanner.partitionAlarmsByEnabled(
            ScheduleGroupPlanner.standaloneAlarms(alarms, groups)
        )
    }
    val folderPartition = remember(groups) {
        ScheduleGroupPlanner.partitionFoldersByEnabled(groups)
    }
    val alarmCountByFolder = remember(alarms, groups) {
        groups.associate { folder -> folder.id to alarms.count { it.folderId == folder.id } }
    }

    var showInactiveAlarms by remember { mutableStateOf(false) }
    var showInactiveGroups by remember { mutableStateOf(false) }

    val nowCalendar = remember { Calendar.getInstance() }
    val greeting = S.circadianGreeting(nowCalendar.get(Calendar.HOUR_OF_DAY))
    val dateLine = S.ringingDate(
        nowCalendar.get(Calendar.MONTH) + 1,
        nowCalendar.get(Calendar.DAY_OF_MONTH),
        nowCalendar.get(Calendar.DAY_OF_WEEK),
    )

    val lifecycleOwner = LocalLifecycleOwner.current
    var reliabilityState by remember { mutableStateOf(AlarmReliabilityChecker.evaluate(context)) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                reliabilityState = AlarmReliabilityChecker.evaluate(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val scheduleTestAlarmWithPermission = rememberNotificationPermissionAction {
        TestAlarmScheduler.schedule(context)
        Toast.makeText(context, S.testAlarmScheduled, Toast.LENGTH_LONG).show()
    }
    val tabularStyle = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
    val themePack = LocalThemePack.current
    val bgSpec = themePack.background

    Column(modifier = Modifier.fillMaxSize()) {
        NexTopBar(
            title = S.home,
            onMenuClick = openMenu,
            trailing = {
                IconButton(onClick = { showThemeGallery = true }) {
                    ThemeAssetIcon(
                        asset = themePack.icons.themePalette,
                        contentDescription = S.quickThemeSwitch,
                        tint = PrimaryBlue,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = greeting,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                Text(
                    text = dateLine,
                    fontSize = 13.sp,
                    color = TextSecondary
                )
            }

            val heroSource = bgSpec.heroImage
            val heroContent: @Composable () -> Unit = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = S.homeNextAlarm,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondary
                        )
                        Text(
                            text = S.homeActiveCount(enabledAlarms.size),
                            fontSize = 13.sp,
                            color = TextTertiary,
                            style = tabularStyle
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (nextAlarm != null) {
                        Text(
                            text = String.format(Locale.getDefault(), "%02d:%02d", nextAlarm.hour, nextAlarm.minute),
                            fontSize = 58.sp,
                            fontFamily = themePack.typography.displayFontFamily,
                            fontWeight = themePack.typography.clockWeightActive,
                            color = TextPrimary,
                            letterSpacing = (themePack.typography.clockLetterSpacingSp * 1.5f).sp,
                            lineHeight = 62.sp,
                            style = tabularStyle
                        )
                        if (nextAlarm.title.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = nextAlarm.title,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = timeUntil,
                            fontSize = 14.sp,
                            color = PrimaryBlue,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else {
                        Text(
                            text = S.homeNoActiveAlarm,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondary,
                            lineHeight = 32.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = onGoToAlarms,
                        shape = RoundedCornerShape(NexCornerRadius.control),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryBlue,
                            contentColor = TextOnPrimary
                        )
                    ) {
                        Text(
                            text = S.goToAlarms,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (bgSpec.isLiving) {
                val shape = RoundedCornerShape(NexCornerRadius.panel)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .border(1.dp, DarkBorder.copy(alpha = 0.72f), shape)
                ) {
                    LivingAmbientBackdrop(
                        scene = bgSpec.livingScene,
                        colors = themePack.colors,
                        slot = NexBackgroundSlot.HOME_HERO,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    0.0f to DarkCard.copy(alpha = 0.84f),
                                    0.65f to DarkCard.copy(alpha = 0.64f),
                                    1.0f to DarkCard.copy(alpha = 0.24f),
                                )
                            )
                    )
                    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
                        heroContent()
                    }
                }
            } else if (heroSource != null) {
                val shape = RoundedCornerShape(NexCornerRadius.panel)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .border(1.dp, DarkBorder.copy(alpha = 0.72f), shape)
                ) {
                    ThemeAssetImage(
                        source = heroSource,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.Center,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    0.0f to DarkCard.copy(alpha = 0.88f),
                                    0.62f to DarkCard.copy(alpha = 0.72f),
                                    1.0f to DarkCard.copy(alpha = 0.32f),
                                )
                            )
                    )
                    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
                        heroContent()
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .nexGlassSurface(NexCornerRadius.panel, elevated = true)
                        .padding(horizontal = 20.dp, vertical = 20.dp)
                ) {
                    heroContent()
                }
            }

            // Balanced 2-column summary metrics showing Active / Inactive breakdown consistently
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HomeSummaryMetricCard(
                    title = S.homeStandaloneAlarmsTitle,
                    activeCount = standalonePartition.active.size,
                    inactiveCount = standalonePartition.inactive.size,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onGoToAlarms),
                )
                HomeSummaryMetricCard(
                    title = S.homeGroupsTitle,
                    activeCount = folderPartition.active.size,
                    inactiveCount = folderPartition.inactive.size,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onGoToGroups),
                )
            }

            // ── Standalone Alarms Section (Active / Inactive) ──
            HomeSectionBlock(
                title = S.homeStandaloneAlarmsTitle,
                actionLabel = S.viewAll,
                onActionClick = onGoToAlarms,
            ) {
                val activeAlarms = standalonePartition.active
                val inactiveAlarms = standalonePartition.inactive
                if (activeAlarms.isEmpty() && inactiveAlarms.isEmpty()) {
                    HomeEmptyHint(text = S.homeNoStandaloneAlarms)
                } else {
                    if (activeAlarms.isNotEmpty()) {
                        HomeStatusSubHeader(
                            label = S.statusActive,
                            count = activeAlarms.size,
                            active = true,
                        )
                        activeAlarms.forEachIndexed { index, alarm ->
                            if (index > 0) HomeRowDivider()
                            HomeAlarmRow(
                                alarm = alarm,
                                onClick = { onAlarmClick(alarm) },
                                onToggle = { onAlarmToggle(alarm) },
                            )
                        }
                    }
                    if (inactiveAlarms.isNotEmpty()) {
                        if (activeAlarms.isNotEmpty()) HomeRowDivider(fullWidth = true)
                        val autoShowInactive = activeAlarms.isEmpty() || showInactiveAlarms
                        HomeCollapsibleStatusHeader(
                            label = S.statusInactive,
                            count = inactiveAlarms.size,
                            expanded = autoShowInactive,
                            canToggle = activeAlarms.isNotEmpty(),
                            onToggle = { showInactiveAlarms = !showInactiveAlarms },
                        )
                        AnimatedVisibility(
                            visible = autoShowInactive,
                            enter = expandVertically(tween(180)) + fadeIn(tween(150)),
                            exit = shrinkVertically(tween(160)) + fadeOut(tween(120)),
                        ) {
                            Column {
                                inactiveAlarms.forEachIndexed { index, alarm ->
                                    if (index > 0) HomeRowDivider()
                                    HomeAlarmRow(
                                        alarm = alarm,
                                        onClick = { onAlarmClick(alarm) },
                                        onToggle = { onAlarmToggle(alarm) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ── Schedule Groups Section (Active / Inactive) ──
            HomeSectionBlock(
                title = S.homeGroupsTitle,
                actionLabel = S.viewAll,
                onActionClick = onGoToGroups,
            ) {
                val activeGroups = folderPartition.active
                val inactiveGroups = folderPartition.inactive
                if (activeGroups.isEmpty() && inactiveGroups.isEmpty()) {
                    HomeEmptyHint(text = S.noFoldersYet)
                } else {
                    if (activeGroups.isNotEmpty()) {
                        HomeStatusSubHeader(
                            label = S.statusActive,
                            count = activeGroups.size,
                            active = true,
                        )
                        activeGroups.forEachIndexed { index, folder ->
                            if (index > 0) HomeRowDivider()
                            HomeFolderRow(
                                folder = folder,
                                alarmCount = alarmCountByFolder[folder.id] ?: 0,
                                onClick = { onFolderClick(folder) },
                                onToggle = { onFolderToggle(folder.id) },
                            )
                        }
                    }
                    if (inactiveGroups.isNotEmpty()) {
                        if (activeGroups.isNotEmpty()) HomeRowDivider(fullWidth = true)
                        val autoShowInactive = activeGroups.isEmpty() || showInactiveGroups
                        HomeCollapsibleStatusHeader(
                            label = S.statusInactive,
                            count = inactiveGroups.size,
                            expanded = autoShowInactive,
                            canToggle = activeGroups.isNotEmpty(),
                            onToggle = { showInactiveGroups = !showInactiveGroups },
                        )
                        AnimatedVisibility(
                            visible = autoShowInactive,
                            enter = expandVertically(tween(180)) + fadeIn(tween(150)),
                            exit = shrinkVertically(tween(160)) + fadeOut(tween(120)),
                        ) {
                            Column {
                                inactiveGroups.forEachIndexed { index, folder ->
                                    if (index > 0) HomeRowDivider()
                                    HomeFolderRow(
                                        folder = folder,
                                        alarmCount = alarmCountByFolder[folder.id] ?: 0,
                                        onClick = { onFolderClick(folder) },
                                        onToggle = { onFolderToggle(folder.id) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AlarmReliabilityCard(
                state = reliabilityState,
                onTestAlarm = scheduleTestAlarmWithPermission,
                onFixItem = { key -> AlarmReliabilityChecker.openFixSettings(context, key) },
            )

            Spacer(modifier = Modifier.height(88.dp))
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

@Composable
private fun HomeSummaryMetricCard(
    title: String,
    activeCount: Int,
    inactiveCount: Int,
    modifier: Modifier = Modifier,
) {
    val elevated = activeCount > 0
    Box(
        modifier = modifier
            .nexGlassSurface(NexCornerRadius.card, elevated = elevated)
            .padding(horizontal = 15.dp, vertical = 13.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = title,
                fontSize = 12.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = activeCount.toString(),
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (elevated) TextPrimary else TextSecondary,
                maxLines = 1,
                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
            )
            Text(
                text = S.statusSummaryPair(activeCount, inactiveCount),
                fontSize = 11.sp,
                color = if (elevated) PrimaryBlue else TextTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
            )
        }
    }
}

@Composable
private fun HomeSectionBlock(
    title: String,
    actionLabel: String,
    onActionClick: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(NexCornerRadius.compact))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = actionLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = PrimaryBlue,
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .nexGlassSurface(NexCornerRadius.card),
            content = content,
        )
    }
}

@Composable
private fun HomeStatusSubHeader(
    label: String,
    count: Int,
    active: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (active) PrimaryBlue else TextTertiary,
        )
        Text(
            text = count.toString(),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (active) PrimaryBlue else TextTertiary,
            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
        )
    }
}

@Composable
private fun HomeCollapsibleStatusHeader(
    label: String,
    count: Int,
    expanded: Boolean,
    canToggle: Boolean,
    onToggle: () -> Unit,
) {
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(180),
        label = "homeInactiveExpandArrow",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (canToggle) Modifier.clickable(onClick = onToggle) else Modifier)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "$label ($count)",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextTertiary,
            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
        )
        if (canToggle) {
            Icon(
                imageVector = Icons.Default.ExpandMore,
                contentDescription = null,
                tint = TextTertiary,
                modifier = Modifier
                    .size(18.dp)
                    .rotate(arrowRotation),
            )
        }
    }
}

@Composable
private fun HomeRowDivider(fullWidth: Boolean = false) {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = if (fullWidth) 0.dp else 16.dp),
        color = DarkBorder.copy(alpha = 0.4f),
        thickness = 0.75.dp,
    )
}

@Composable
private fun HomeEmptyHint(text: String) {
    Text(
        text = text,
        fontSize = 13.sp,
        color = TextTertiary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp),
    )
}

@Composable
private fun HomeAlarmRow(
    alarm: AlarmEntity,
    onClick: () -> Unit,
    onToggle: () -> Unit,
) {
    val active = alarm.isEnabled
    val timeText = String.format(Locale.getDefault(), "%02d:%02d", alarm.hour, alarm.minute)
    val metaText = if (alarm.title.isNotBlank()) {
        "${alarm.title} · ${formatRepeatDays(alarm)}"
    } else {
        formatRepeatDays(alarm)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = timeText,
                    fontSize = 20.sp,
                    fontFamily = LocalThemePack.current.typography.displayFontFamily,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (active) TextPrimary else TextTertiary,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "lnum, tnum"),
                )
                Text(
                    text = S.dayPeriodLabel(alarm.hour),
                    fontSize = 11.sp,
                    color = if (active) PrimaryBlue else TextTertiary,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
            Text(
                text = metaText,
                fontSize = 12.sp,
                color = if (active) TextSecondary else TextTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        NexToggle(
            checked = active,
            onCheckedChange = { onToggle() },
        )
    }
}

@Composable
private fun HomeFolderRow(
    folder: FolderEntity,
    alarmCount: Int,
    onClick: () -> Unit,
    onToggle: () -> Unit,
) {
    val active = folder.isEnabled
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(
                    if (active) AccentDim else DarkCard,
                    RoundedCornerShape(NexCornerRadius.compact),
                ),
            contentAlignment = Alignment.Center,
        ) {
            ScheduleGroupIcon(
                savedValue = folder.emoji,
                contentDescription = null,
                modifier = Modifier.size(17.dp),
                tint = if (active) PrimaryBlue else TextTertiary,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = folder.name,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = if (active) TextPrimary else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = S.alarmCount(alarmCount),
                fontSize = 12.sp,
                color = TextTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        NexToggle(
            checked = active,
            onCheckedChange = { onToggle() },
        )
    }
}
