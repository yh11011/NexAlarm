package com.nexalarm.app.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nexalarm.app.data.SettingsManager
import com.nexalarm.app.data.model.FocusSchedule
import com.nexalarm.app.ui.components.AlarmReliabilityCard
import com.nexalarm.app.ui.components.NexBackTopBar
import com.nexalarm.app.ui.components.NexSectionHeader
import com.nexalarm.app.ui.components.NexToggle
import com.nexalarm.app.ui.components.ReliabilityCheckRow
import com.nexalarm.app.ui.components.rememberNotificationPermissionAction
import com.nexalarm.app.ui.components.settings.*
import com.nexalarm.app.ui.theme.*
import com.nexalarm.app.util.AlarmReliabilityChecker
import com.nexalarm.app.util.FocusModeScheduler
import com.nexalarm.app.util.ReliabilityLevel
import com.nexalarm.app.util.TestAlarmScheduler
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    onOpenThemeStudio: () -> Unit = {},
    onOpenReliability: () -> Unit = {},
    onOpenFocusMode: () -> Unit = {},
) {
    val openMenu = LocalMenuAction.current
    val context = LocalContext.current
    val settingsManager = remember { SettingsManager(context) }
    var showTimezoneDialog by remember { mutableStateOf(false) }
    var selectedTimezoneId by remember { mutableStateOf(settingsManager.timeZoneId) }
    var showLanguageMenu by remember { mutableStateOf(false) }
    val billing = remember { (context.applicationContext as com.nexalarm.app.NexAlarmApp).billingManager }
    val premium by billing.isPremium.collectAsState()
    var showAiDialog by remember { mutableStateOf(false) }

    // Collapsible inline preview states — collapsed by default so all entries stay visible above the fold
    var reliabilityExpanded by remember { mutableStateOf(false) }
    var focusExpanded by remember { mutableStateOf(false) }
    var syncExpanded by remember { mutableStateOf(false) }
    var updateExpanded by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    var reliabilityState by remember { mutableStateOf(AlarmReliabilityChecker.evaluate(context)) }
    var focusMode by remember { mutableStateOf(FocusModeScheduler.syncIfNeeded(context)) }
    var focusSchedules by remember { mutableStateOf(settingsManager.focusSchedules) }
    var nextFocusTransition by remember { mutableStateOf(FocusModeScheduler.getNextTransition(context)) }
    var inFocusWindow by remember { mutableStateOf(FocusModeScheduler.isCurrentlyInScheduledWindow(context)) }
    var showFocusDialog by remember { mutableStateOf(false) }
    var editingFocusSchedule by remember { mutableStateOf<FocusSchedule?>(null) }

    fun refreshFocusState() {
        focusMode = FocusModeScheduler.syncAndSchedule(context)
        focusSchedules = settingsManager.focusSchedules
        nextFocusTransition = FocusModeScheduler.getNextTransition(context)
        inFocusWindow = FocusModeScheduler.isCurrentlyInScheduledWindow(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                reliabilityState = AlarmReliabilityChecker.evaluate(context)
                refreshFocusState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(nextFocusTransition?.triggerAtMillis) {
        val triggerAt = nextFocusTransition?.triggerAtMillis ?: return@LaunchedEffect
        val waitMs = triggerAt - System.currentTimeMillis()
        if (waitMs in -5_000L..(24L * 60L * 60L * 1000L)) {
            delay((waitMs + 300L).coerceAtLeast(300L))
            refreshFocusState()
        }
    }

    val scheduleTestAlarmWithPermission = rememberNotificationPermissionAction {
        TestAlarmScheduler.schedule(context)
        Toast.makeText(context, S.testAlarmScheduled, Toast.LENGTH_LONG).show()
    }

    val currentPack = LocalThemePack.current
    val activeThemeName = if (isAppEnglish) currentPack.displayNameEn else currentPack.displayNameZh
    val tzDisplayText = if (selectedTimezoneId == null) {
        S.timezoneSystem
    } else {
        formatTimezoneDisplay(selectedTimezoneId!!)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SettingsHeader(openMenu = openMenu)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // ── Section 1: Safeguards & Mode ──
            NexSectionHeader(
                title = S.settingsReliabilitySection,
                modifier = Modifier.padding(horizontal = 0.dp),
            )
            SettingsGroupContainer {
                // Reliability collapsible row
                val ready = reliabilityState.level == ReliabilityLevel.READY
                val reliabilityAccent = if (ready) PrimaryBlue else DangerRed
                val reliabilitySummary = buildString {
                    append(if (ready) S.reliabilityReady else S.reliabilityNeedsAttention)
                    append(" · ")
                    append(reliabilityState.scoreText)
                }
                SettingsExpandableRow(
                    icon = if (ready) Icons.Default.CheckCircle else Icons.Default.Warning,
                    iconTint = reliabilityAccent,
                    title = S.reliabilityTitle,
                    subtitle = reliabilitySummary,
                    subtitleColor = if (ready) TextSecondary else DangerRed,
                    expanded = reliabilityExpanded,
                    onToggle = { reliabilityExpanded = !reliabilityExpanded },
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 62.dp, end = 16.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ReliabilityCheckRow(S.reliabilityNotifications, "notifications", reliabilityState) {
                                AlarmReliabilityChecker.openFixSettings(context, it)
                            }
                            ReliabilityCheckRow(S.reliabilityExactAlarm, "exact_alarm", reliabilityState) {
                                AlarmReliabilityChecker.openFixSettings(context, it)
                            }
                            ReliabilityCheckRow(S.reliabilityFullScreen, "full_screen", reliabilityState) {
                                AlarmReliabilityChecker.openFixSettings(context, it)
                            }
                            ReliabilityCheckRow(S.reliabilityBattery, "battery", reliabilityState) {
                                AlarmReliabilityChecker.openFixSettings(context, it)
                            }
                            ReliabilityCheckRow(S.reliabilityBoot, "boot_reschedule", reliabilityState) {
                                AlarmReliabilityChecker.openFixSettings(context, it)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(
                                onClick = scheduleTestAlarmWithPermission,
                                shape = RoundedCornerShape(NexCornerRadius.control),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp),
                                border = BorderStroke(1.dp, DarkBorder.copy(alpha = 0.8f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = DarkCard,
                                    contentColor = PrimaryBlue,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(S.testAlarm, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            SettingsInlineNavLink(label = S.openFullPage, onClick = onOpenReliability)
                        }
                    }
                }

                SettingsRowDivider()

                // Focus mode collapsible row with quick toggle
                val focusAccent = if (focusMode) PrimaryBlue else TextSecondary
                val focusHint = buildFocusStatusHint(
                    focusMode = focusMode,
                    inScheduledWindow = inFocusWindow,
                    nextTransition = nextFocusTransition,
                    timeZoneId = settingsManager.timeZoneId,
                )
                val focusSubtitle = buildString {
                    append(if (focusMode) S.statusOn else S.statusOff)
                    if (focusSchedules.isNotEmpty()) {
                        append(" · ")
                        append(S.focusScheduleCount(focusSchedules.size))
                    }
                    if (!focusHint.isNullOrBlank()) {
                        append(" · ")
                        append(focusHint)
                    }
                }
                SettingsExpandableRow(
                    icon = Icons.Default.DoNotDisturbOn,
                    iconTint = focusAccent,
                    title = S.meetingMode,
                    subtitle = focusSubtitle,
                    subtitleColor = if (focusMode) PrimaryBlue else TextSecondary,
                    expanded = focusExpanded,
                    onToggle = { focusExpanded = !focusExpanded },
                    trailingControl = {
                        NexToggle(
                            checked = focusMode,
                            onCheckedChange = { enabled ->
                                FocusModeScheduler.setManualFocusMode(context, enabled)
                                refreshFocusState()
                            },
                        )
                    },
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 62.dp, end = 16.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = S.meetingModeDesc,
                            fontSize = 12.sp,
                            color = TextSecondary,
                            lineHeight = 17.sp,
                        )
                        if (focusSchedules.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                focusSchedules.take(3).forEach { schedule ->
                                    val timeRange = "${formatHourMinute(schedule.startHour, schedule.startMinute)} – ${formatHourMinute(schedule.endHour, schedule.endMinute)}"
                                    val daysText = formatRepeatDaysSummary(schedule.effectiveDays())
                                    val labelText = if (schedule.label.isNotBlank()) "${schedule.label} · $daysText" else daysText
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(NexCornerRadius.compact))
                                            .background(DarkCard.copy(alpha = 0.55f))
                                            .clickable {
                                                editingFocusSchedule = schedule
                                                showFocusDialog = true
                                            }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                            Text(
                                                text = timeRange,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (schedule.isEnabled) TextPrimary else TextTertiary,
                                            )
                                            Text(
                                                text = labelText,
                                                fontSize = 11.sp,
                                                color = TextTertiary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        NexToggle(
                                            checked = schedule.isEnabled,
                                            onCheckedChange = { enabled ->
                                                val updated = focusSchedules.map {
                                                    if (it.id == schedule.id) it.copy(isEnabled = enabled) else it
                                                }
                                                FocusModeScheduler.updateSchedules(context, updated)
                                                refreshFocusState()
                                            },
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = S.focusNoSchedules,
                                fontSize = 12.sp,
                                color = TextTertiary,
                                lineHeight = 16.sp,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(NexCornerRadius.compact))
                                    .background(PrimaryBlue.copy(alpha = 0.14f))
                                    .clickable {
                                        editingFocusSchedule = null
                                        showFocusDialog = true
                                    }
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = S.focusAddSchedule,
                                    tint = PrimaryBlue,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = S.focusAddSchedule,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PrimaryBlue,
                                )
                            }
                            SettingsInlineNavLink(label = S.manageSchedules, onClick = onOpenFocusMode)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // ── Section 2: Appearance & Region ──
            NexSectionHeader(
                title = S.settingsAppearanceSection,
                modifier = Modifier.padding(horizontal = 0.dp),
            )
            SettingsGroupContainer {
                // Theme row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenThemeStudio)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ActiveThemeSwatch(
                        pack = currentPack,
                        modifier = Modifier.size(34.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = S.themePersonalization,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = activeThemeName,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = PrimaryBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = TextTertiary,
                        modifier = Modifier.size(19.dp),
                    )
                }

                SettingsRowDivider()

                // Language dropdown row
                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showLanguageMenu = true }
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SettingsRowIconBadge(icon = Icons.Default.Language, tint = TextSecondary)
                        Text(
                            text = S.language,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = if (isAppEnglish) "English" else "中文",
                            fontSize = 13.sp,
                            color = TextSecondary,
                        )
                        Icon(
                            imageVector = Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = TextTertiary,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = showLanguageMenu,
                        onDismissRequest = { showLanguageMenu = false },
                        containerColor = DarkCard,
                    ) {
                        listOf("中文" to false, "English" to true).forEach { (label, english) ->
                            val selected = isAppEnglish == english
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = label,
                                        color = if (selected) PrimaryBlue else TextPrimary,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                },
                                trailingIcon = if (selected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = PrimaryBlue,
                                            modifier = Modifier.size(17.dp),
                                        )
                                    }
                                } else null,
                                onClick = {
                                    isAppEnglish = english
                                    settingsManager.isEnglish = english
                                    showLanguageMenu = false
                                },
                            )
                        }
                    }
                }

                SettingsRowDivider()

                // Timezone row
                SettingsNavRow(
                    icon = Icons.Default.Public,
                    iconTint = TextSecondary,
                    title = S.timezone,
                    subtitle = tzDisplayText,
                    onClick = { showTimezoneDialog = true },
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            // ── Section 3: Sync & Maintenance ──
            NexSectionHeader(
                title = S.settingsCloudSection,
                modifier = Modifier.padding(horizontal = 0.dp),
            )
            SettingsGroupContainer {
                SyncStatusRow(
                    expanded = syncExpanded,
                    onToggleExpand = { syncExpanded = !syncExpanded },
                )
                if (premium) {
                    SettingsRowDivider()
                    SettingsNavRow(
                        icon = Icons.Default.AutoAwesome,
                        iconTint = PrimaryBlue,
                        title = S.aiIntegration,
                        subtitle = S.aiIntegrationDesc,
                        onClick = { showAiDialog = true },
                    )
                }
                SettingsRowDivider()
                AppUpdateRow(
                    expanded = updateExpanded,
                    onToggleExpand = { updateExpanded = !updateExpanded },
                )
            }

            Spacer(modifier = Modifier.height(88.dp))
        }
    }

    if (showFocusDialog) {
        FocusScheduleDialog(
            initialSchedule = editingFocusSchedule,
            onSave = { saved ->
                val updated = if (editingFocusSchedule == null) {
                    focusSchedules + saved
                } else {
                    focusSchedules.map { if (it.id == saved.id) saved else it }
                }
                FocusModeScheduler.updateSchedules(context, updated)
                refreshFocusState()
                showFocusDialog = false
                editingFocusSchedule = null
            },
            onDelete = { toDelete ->
                val updated = focusSchedules.filterNot { it.id == toDelete.id }
                FocusModeScheduler.updateSchedules(context, updated)
                refreshFocusState()
                showFocusDialog = false
                editingFocusSchedule = null
            },
            onDismiss = {
                showFocusDialog = false
                editingFocusSchedule = null
            },
        )
    }

    if (showAiDialog && premium) {
        AiConnectionDialog(
            authToken = settingsManager.authToken,
            onDismiss = { showAiDialog = false },
            onOpenUrl = { url ->
                showAiDialog = false
                CustomTabsIntent.Builder()
                    .setShowTitle(false)
                    .build()
                    .launchUrl(context, Uri.parse(url))
            }
        )
    }

    if (showTimezoneDialog) {
        TimezonePickerDialog(
            currentTimezoneId = selectedTimezoneId,
            onSelect = { tzId ->
                selectedTimezoneId = tzId
                settingsManager.timeZoneId = tzId
                com.nexalarm.app.util.AppSettingsProvider.setTimeZoneId(tzId)
                com.nexalarm.app.util.FolderScheduleController.rescheduleAllForTimeZoneChangeAsync(context)
                showTimezoneDialog = false
            },
            onReset = {
                selectedTimezoneId = null
                settingsManager.timeZoneId = null
                com.nexalarm.app.util.AppSettingsProvider.setTimeZoneId(null)
                com.nexalarm.app.util.FolderScheduleController.rescheduleAllForTimeZoneChangeAsync(context)
                showTimezoneDialog = false
            },
            onDismiss = { showTimezoneDialog = false }
        )
    }
}

@Composable
fun SettingsReliabilityScreen(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        NexBackTopBar(
            title = S.reliabilityTitle,
            subtitle = reliabilityState.scoreText,
            onBack = onBack,
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AlarmReliabilityCard(
                state = reliabilityState,
                showDetails = true,
                onTestAlarm = scheduleTestAlarmWithPermission,
                onFixItem = { key -> AlarmReliabilityChecker.openFixSettings(context, key) },
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun SettingsFocusModeScreen(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val settingsManager = remember { SettingsManager(context) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        NexBackTopBar(
            title = S.meetingMode,
            subtitle = S.focusSchedulesTitle,
            onBack = onBack,
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MeetingModeCard(settingsManager = settingsManager)
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SettingsGroupContainer(
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .nexGlassSurface(NexCornerRadius.card),
        content = content,
    )
}

@Composable
private fun SettingsRowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 62.dp, end = 16.dp),
        color = DarkBorder.copy(alpha = 0.4f),
        thickness = 0.75.dp,
    )
}

@Composable
private fun SettingsRowIconBadge(
    icon: ImageVector,
    tint: Color,
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .background(tint.copy(alpha = 0.14f), RoundedCornerShape(NexCornerRadius.compact)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsRowIconBadge(icon = icon, tint = iconTint)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = TextTertiary,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun SettingsExpandableRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    subtitleColor: Color,
    expanded: Boolean,
    onToggle: () -> Unit,
    trailingControl: (@Composable () -> Unit)? = null,
    expandedContent: @Composable () -> Unit,
) {
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(180),
        label = "settingsExpandArrow",
    )
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 16.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingsRowIconBadge(icon = icon, tint = iconTint)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (trailingControl != null) {
                trailingControl()
            }
            Icon(
                imageVector = Icons.Default.ExpandMore,
                contentDescription = null,
                tint = TextTertiary,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(arrowRotation),
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(180)) + fadeIn(tween(150)),
            exit = shrinkVertically(tween(160)) + fadeOut(tween(120)),
        ) {
            expandedContent()
        }
    }
}

@Composable
private fun SettingsInlineNavLink(
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(NexCornerRadius.compact))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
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

@Composable
private fun AiConnectionDialog(
    authToken: String?,
    onDismiss: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var data by remember { mutableStateOf<org.json.JSONObject?>(null) }
    var error by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    val context = LocalContext.current

    LaunchedEffect(authToken, refresh) {
        if (authToken == null) return@LaunchedEffect
        busy = true
        error = false
        val result = runCatching {
            val response = com.nexalarm.app.data.ApiClient.get(
                "${com.nexalarm.app.data.AiDeviceRepository.BASE}/ai/connections",
                authToken
            )
            check(response.code in 200..299)
            org.json.JSONObject(response.body)
        }
        data = result.getOrNull()
        error = result.isFailure
        busy = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        shape = RoundedCornerShape(NexCornerRadius.card),
        title = {
            Text(
                text = S.aiIntegration,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(S.aiLocalTimeHint, fontSize = 13.sp, color = TextSecondary, lineHeight = 18.sp)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DarkCard, RoundedCornerShape(NexCornerRadius.compact))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text("https://login.nex11.me/mcp", fontSize = 12.sp, color = TextPrimary)
                }

                if (authToken == null) {
                    Text(S.aiLoginRequired, color = DangerRed, fontSize = 13.sp)
                }
                if (busy) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(3.dp),
                        color = PrimaryBlue,
                        trackColor = DarkCard
                    )
                }
                if (error) {
                    Text(S.aiSetupFailed, color = DangerRed, fontSize = 13.sp)
                }

                Button(
                    onClick = { onOpenUrl("https://login.nex11.me/mcp-connect") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(NexCornerRadius.control),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryBlue,
                        contentColor = TextOnPrimary
                    )
                ) {
                    Text(S.aiConnectionGuide, fontWeight = FontWeight.SemiBold)
                }

                HorizontalDivider(color = DarkBorder.copy(alpha = 0.5f))

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(S.aiDeviceStatus, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    val currentDeviceId = remember(authToken) {
                        if (authToken == null) null
                        else com.nexalarm.app.data.AiDeviceRepository.deviceId(context, com.nexalarm.app.data.SettingsManager(context))
                    }
                    val devices = data?.optJSONArray("devices")
                    if (devices == null || devices.length() == 0) {
                        Text(S.aiNoDevices, fontSize = 12.sp, color = TextTertiary)
                    } else {
                        for (i in 0 until devices.length()) {
                            val device = devices.getJSONObject(i)
                            val devId = device.optString("device_id")
                            val isCurrent = devId.isNotBlank() && devId == currentDeviceId
                            val appVer = device.optString("app_version")
                            val tz = device.optString("timezone")
                            val metaText = if (appVer.isNotBlank()) "v$appVer · $tz" else tz
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(device.getString("name"), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = TextSecondary)
                                        if (isCurrent) {
                                            Text(
                                                text = S.aiCurrentDevice,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = PrimaryBlue,
                                                modifier = Modifier
                                                    .background(PrimaryBlue.copy(alpha = 0.14f), RoundedCornerShape(4.dp))
                                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    Text(metaText, fontSize = 11.sp, color = TextTertiary)
                                }
                                if (!isCurrent && devId.isNotBlank() && authToken != null) {
                                    TextButton(
                                        enabled = !busy,
                                        onClick = {
                                            scope.launch {
                                                busy = true
                                                val result = runCatching {
                                                    val response = com.nexalarm.app.data.ApiClient.post(
                                                        "${com.nexalarm.app.data.AiDeviceRepository.BASE}/devices/$devId/unregister",
                                                        org.json.JSONObject(),
                                                        authToken
                                                    )
                                                    check(response.code in 200..299)
                                                }
                                                error = result.isFailure
                                                busy = false
                                                if (result.isSuccess) refresh++
                                            }
                                        }
                                    ) {
                                        Text(S.aiRemoveDevice, color = DangerRed, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(S.aiAuthorizedClients, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    val grants = data?.optJSONArray("connections")
                    if (grants == null || grants.length() == 0) {
                        Text(S.aiNoConnections, fontSize = 12.sp, color = TextTertiary)
                    } else {
                        for (i in 0 until grants.length()) {
                            val grant = grants.getJSONObject(i)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(grant.getString("client_name"), fontSize = 13.sp, color = TextPrimary)
                                TextButton(
                                    enabled = !busy,
                                    onClick = {
                                        scope.launch {
                                            busy = true
                                            val result = runCatching {
                                                val response = com.nexalarm.app.data.ApiClient.post(
                                                    "${com.nexalarm.app.data.AiDeviceRepository.BASE}/ai/connections/revoke",
                                                    org.json.JSONObject().put("client_id", grant.getString("client_id")),
                                                    authToken
                                                )
                                                check(response.code in 200..299)
                                            }
                                            error = result.isFailure
                                            busy = false
                                            if (result.isSuccess) refresh++
                                        }
                                    }
                                ) {
                                    Text(S.aiRevoke, color = DangerRed, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            if (authToken != null) {
                TextButton(
                    enabled = !busy,
                    onClick = {
                        com.nexalarm.app.data.AiDeviceRepository.enqueue(context)
                        refresh++
                    }
                ) {
                    Text(S.aiRefreshStatus, color = TextSecondary)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(S.confirm, color = PrimaryBlue, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
