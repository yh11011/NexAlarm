package com.nexalarm.app.ui.screens

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexalarm.app.data.model.AlarmEntity
import com.nexalarm.app.data.model.FolderEntity
import com.nexalarm.app.ui.components.NexBackTopBar
import com.nexalarm.app.ui.components.NexSectionHeader
import com.nexalarm.app.ui.components.NexToggle
import com.nexalarm.app.ui.components.ScheduleGroupIcon
import com.nexalarm.app.ui.components.WheelPicker
import com.nexalarm.app.ui.components.formatRepeatDays
import com.nexalarm.app.ui.theme.*
import java.util.Calendar

private const val SILENT_RINGTONE_URI = "__silent__"

@Composable
fun AlarmEditScreen(
    alarm: AlarmEntity?,
    folders: List<FolderEntity>,
    defaultFolderId: Long? = null,
    onSave: (AlarmEntity) -> Unit,
    onBack: () -> Unit,
    onDelete: ((AlarmEntity) -> Unit)? = null
) {
    val isEditing = alarm?.id?.let { it > 0 } == true
    key(alarm) {
        AlarmEditContent(alarm, isEditing, folders, defaultFolderId, onSave, onBack, onDelete)
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun AlarmEditContent(
    alarm: AlarmEntity?,
    isEditing: Boolean,
    folders: List<FolderEntity>,
    defaultFolderId: Long?,
    onSave: (AlarmEntity) -> Unit,
    onBack: () -> Unit,
    onDelete: ((AlarmEntity) -> Unit)?
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scheduler = remember(context) { com.nexalarm.app.util.AlarmScheduler(context) }
    val now = remember { Calendar.getInstance() }
    var hour by remember { mutableIntStateOf(alarm?.hour ?: now.get(Calendar.HOUR_OF_DAY)) }
    var minute by remember { mutableIntStateOf(alarm?.minute ?: now.get(Calendar.MINUTE)) }
    var scheduledDate by remember { mutableStateOf(alarm?.scheduledDate) }
    var showDatePicker by remember { mutableStateOf(false) }
    var dateError by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf(alarm?.title ?: "") }
    val startsInGroup = alarm?.folderId != null || defaultFolderId != null
    var isRecurring by remember { mutableStateOf(alarm?.isRecurring ?: startsInGroup) }
    var repeatDays by remember {
        mutableStateOf(alarm?.repeatDays ?: if (startsInGroup) (1..7).toList() else emptyList())
    }
    var selectedFolderId by remember { mutableStateOf(alarm?.folderId ?: defaultFolderId) }
    var vibrateOnly by remember { mutableStateOf(alarm?.vibrateOnly ?: false) }
    var snoozeEnabled by remember { mutableStateOf(alarm?.snoozeEnabled ?: true) }
    var snoozeDelay by remember { mutableIntStateOf(alarm?.snoozeDelay ?: 10) }
    var maxSnoozeCount by remember { mutableIntStateOf(alarm?.maxSnoozeCount ?: 3) }
    var keepAfterRinging by remember { mutableStateOf(alarm?.keepAfterRinging ?: startsInGroup) }
    var ringtoneUri by remember { mutableStateOf(alarm?.ringtoneUri ?: "") }
    var showFolderMenu by remember { mutableStateOf(false) }
    var showSnoozeDelayMenu by remember { mutableStateOf(false) }
    var showMaxSnoozeMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    // 選單只顯示非系統資料夾
    val userFolders = remember(folders) { folders.filter { !it.isSystem } }
    val selectedFolder = remember(userFolders, selectedFolderId) {
        userFolders.find { it.id == selectedFolderId }
    }
    val ringtoneTitle = remember(ringtoneUri, context) {
        getRingtoneDisplayName(context, ringtoneUri)
    }

    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val pickedUri = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(
                    RingtoneManager.EXTRA_RINGTONE_PICKED_URI,
                    Uri::class.java
                )
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            ringtoneUri = pickedUri?.toString() ?: SILENT_RINGTONE_URI
        }
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = scheduledDate?.let {
            java.time.LocalDate.parse(it).atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
        })
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let {
                            scheduledDate = java.time.Instant.ofEpochMilli(it)
                                .atZone(java.time.ZoneOffset.UTC)
                                .toLocalDate()
                                .toString()
                            repeatDays = emptyList()
                            isRecurring = false
                            dateError = false
                        }
                        showDatePicker = false
                    },
                    enabled = state.selectedDateMillis != null
                ) { Text(S.confirm) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(S.cancel) }
            }
        ) { DatePicker(state = state) }
    }

    val saveAlarm = {
        val candidate = AlarmEntity(
            id = alarm?.id ?: 0,
            hour = hour,
            minute = minute,
            title = title.trim(),
            isEnabled = if (selectedFolderId != null) true else alarm?.isEnabled ?: true,
            scheduledDate = scheduledDate,
            timePolicy = alarm?.timePolicy ?: "device_local",
            isRecurring = if (selectedFolderId != null) true else isRecurring,
            repeatDays = if (isRecurring) repeatDays else emptyList(),
            folderId = selectedFolderId,
            folderClientId = selectedFolder?.clientId,
            vibrateOnly = vibrateOnly,
            volume = alarm?.volume ?: 80,
            ringtoneUri = ringtoneUri,
            snoozeDelay = snoozeDelay,
            maxSnoozeCount = maxSnoozeCount,
            keepAfterRinging = if (selectedFolderId != null) true else keepAfterRinging,
            snoozeEnabled = snoozeEnabled,
            createdAt = alarm?.createdAt ?: System.currentTimeMillis(),
            clientId = alarm?.clientId ?: java.util.UUID.randomUUID().toString(),
            updatedAt = alarm?.updatedAt ?: System.currentTimeMillis(),
            isDeleted = alarm?.isDeleted ?: false
        )
        if (candidate.isEnabled && com.nexalarm.app.util.AlarmTimeCalculator.nextTrigger(candidate) <= System.currentTimeMillis()) {
            dateError = true
        } else {
            dateError = false
            onSave(candidate)
        }
    }

    val previewScheduleText = remember(scheduledDate, repeatDays) {
        formatRepeatDays(
            AlarmEntity(
                hour = hour,
                minute = minute,
                scheduledDate = scheduledDate,
                repeatDays = repeatDays,
                isRecurring = repeatDays.isNotEmpty()
            )
        )
    }

    val liveRingPreview = remember(hour, minute, scheduledDate, repeatDays, isAppEnglish) {
        val candidate = AlarmEntity(
            hour = hour,
            minute = minute,
            isEnabled = true,
            scheduledDate = scheduledDate,
            repeatDays = repeatDays,
            isRecurring = repeatDays.isNotEmpty()
        )
        if (com.nexalarm.app.util.AlarmTimeCalculator.nextTrigger(candidate) <= System.currentTimeMillis()) {
            ""
        } else {
            scheduler.getTimeUntilText(candidate, isAppEnglish)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        NexBackTopBar(
            title = if (isEditing) S.editAlarm else S.newAlarm,
            onBack = onBack,
            trailing = {
                Button(
                    onClick = saveAlarm,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                    modifier = Modifier.height(38.dp),
                    shape = RoundedCornerShape(NexCornerRadius.control),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryBlue,
                        contentColor = TextOnPrimary
                    )
                ) {
                    Text(S.save, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // ── Time Wheel Section ──
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WheelPicker(
                        items = (0..23).toList(),
                        selectedItem = hour,
                        onItemSelected = { hour = it },
                        label = S.hourFullLabel,
                        backgroundColor = DarkBackground,
                        selectedFontSize = 44.sp,
                        otherFontSize = 24.sp,
                        showDividers = false,
                        pickerWidth = 100.dp
                    )
                    Text(
                        text = ":",
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Light,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp).offset(y = 10.dp)
                    )
                    WheelPicker(
                        items = (0..59).toList(),
                        selectedItem = minute,
                        onItemSelected = { minute = it },
                        label = S.minuteFullLabel,
                        backgroundColor = DarkBackground,
                        selectedFontSize = 44.sp,
                        otherFontSize = 24.sp,
                        showDividers = false,
                        pickerWidth = 100.dp
                    )
                }
            }

            if (liveRingPreview.isNotBlank()) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(AccentDim)
                            .border(1.dp, PrimaryBlue.copy(alpha = 0.25f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = liveRingPreview,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = PrimaryBlue
                        )
                    }
                }
            }

            // ── Schedule Section ──
            Column {
                NexSectionHeader(title = S.scheduleSection, trailing = previewScheduleText)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .nexGlassSurface(NexCornerRadius.card)
                        .padding(vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // One-tap quick schedule presets for effortless setup
                    val quickPresets = remember(selectedFolderId, isAppEnglish) {
                        buildList {
                            if (selectedFolderId == null) {
                                add(S.once to emptyList<Int>())
                            }
                            add(S.weekdays to listOf(1, 2, 3, 4, 5))
                            add(S.weekend to listOf(6, 7))
                            add(S.everyDay to listOf(1, 2, 3, 4, 5, 6, 7))
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickPresets.forEach { (presetLabel, presetDays) ->
                            val isSelectedPreset = scheduledDate == null && repeatDays.sorted() == presetDays
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (isSelectedPreset) AccentDim else DarkCard)
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelectedPreset) PrimaryBlue else DarkBorder.copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(999.dp)
                                    )
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        scheduledDate = null
                                        dateError = false
                                        repeatDays = presetDays
                                        isRecurring = presetDays.isNotEmpty()
                                    }
                                    .padding(vertical = 7.dp, horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = presetLabel,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelectedPreset) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isSelectedPreset) PrimaryBlue else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (1..7).forEach { day ->
                            val sel = day in repeatDays
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(NexCornerRadius.compact))
                                    .background(if (sel) PrimaryBlue else DarkCard)
                                    .border(
                                        width = 1.dp,
                                        color = if (sel) PrimaryBlue else DarkBorder.copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(NexCornerRadius.compact)
                                    )
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        scheduledDate = null
                                        dateError = false
                                        repeatDays = if (sel) repeatDays - day else repeatDays + day
                                        isRecurring = repeatDays.isNotEmpty()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = S.weekdayShort(day),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (sel) TextOnPrimary else TextSecondary
                                )
                            }
                        }
                    }

                    if (selectedFolderId == null) {
                        EditDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showDatePicker = true }
                                .padding(horizontal = 18.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(S.alarmDate, fontSize = 15.sp, color = TextPrimary)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = scheduledDate ?: S.nextOccurrence,
                                    fontSize = 14.sp,
                                    color = if (scheduledDate != null) PrimaryBlue else TextSecondary
                                )
                                if (scheduledDate != null) {
                                    Text(
                                        text = S.clearDate,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = DangerRed,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable {
                                                scheduledDate = null
                                                dateError = false
                                            }
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                } else {
                                    Icon(
                                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = TextTertiary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        if (dateError) {
                            Text(
                                text = S.datePassed,
                                color = DangerRed,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 18.dp)
                            )
                        }
                    }
                }
            }

            // ── Label & Group Card ──
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .nexGlassSurface(NexCornerRadius.card)
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(
                        text = S.alarmLabelField,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextTertiary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        placeholder = { Text(S.alarmTitleHint, color = TextTertiary, fontSize = 14.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(NexCornerRadius.control),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = DarkCard,
                            focusedContainerColor = DarkCard,
                            unfocusedBorderColor = DarkBorder.copy(alpha = 0.5f),
                            focusedBorderColor = PrimaryBlue,
                            cursorColor = PrimaryBlue,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                }

                EditDivider()

                Box {
                    EditRow(
                        label = S.folderLabel,
                        value = selectedFolder?.name ?: S.noneLabel,
                        showArrow = true,
                        onClick = { showFolderMenu = true }
                    )
                    DropdownMenu(
                        expanded = showFolderMenu,
                        onDismissRequest = { showFolderMenu = false },
                        containerColor = DarkCard
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    S.noneLabel,
                                    color = if (selectedFolderId == null) PrimaryBlue else TextPrimary,
                                    fontSize = 14.sp
                                )
                            },
                            trailingIcon = if (selectedFolderId == null) {
                                { Icon(Icons.Default.Check, null, tint = PrimaryBlue, modifier = Modifier.size(16.dp)) }
                            } else null,
                            onClick = {
                                selectedFolderId = null
                                showFolderMenu = false
                            }
                        )
                        userFolders.forEach { f ->
                            DropdownMenuItem(
                                leadingIcon = {
                                    ScheduleGroupIcon(
                                        savedValue = f.emoji,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = if (selectedFolderId == f.id) PrimaryBlue else TextSecondary
                                    )
                                },
                                text = {
                                    Text(
                                        f.name,
                                        color = if (selectedFolderId == f.id) PrimaryBlue else TextPrimary,
                                        fontSize = 14.sp
                                    )
                                },
                                trailingIcon = if (selectedFolderId == f.id) {
                                    { Icon(Icons.Default.Check, null, tint = PrimaryBlue, modifier = Modifier.size(16.dp)) }
                                } else null,
                                onClick = {
                                    selectedFolderId = f.id
                                    scheduledDate = null
                                    if (repeatDays.isEmpty()) {
                                        repeatDays = (1..7).toList()
                                        isRecurring = true
                                    }
                                    showFolderMenu = false
                                }
                            )
                        }
                    }
                }
            }

            // ── Sound & Snooze Section ──
            Column {
                NexSectionHeader(title = S.soundAndAlertSection)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .nexGlassSurface(NexCornerRadius.card)
                ) {
                    EditRow(S.ringtoneLabel, ringtoneTitle, showArrow = true) {
                        val existingUri = when {
                            ringtoneUri == SILENT_RINGTONE_URI -> null
                            ringtoneUri.isNotBlank() -> Uri.parse(ringtoneUri)
                            else -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                        }
                        val pickerIntent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                            putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, S.ringtonePickerTitle)
                            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
                            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                            putExtra(
                                RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,
                                existingUri ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                            )
                            putExtra(
                                RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI,
                                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                            )
                        }
                        ringtonePickerLauncher.launch(pickerIntent)
                    }

                    EditDivider()
                    EditToggleRow(S.vibrateOnlyLabel, S.vibrateOnlySubtitle, vibrateOnly) { vibrateOnly = it }

                    EditDivider()
                    EditToggleRow(S.snoozeLabel, S.snoozeSubtitle, snoozeEnabled) { snoozeEnabled = it }

                    AnimatedVisibility(visible = snoozeEnabled) {
                        Column {
                            EditDivider()
                            Box {
                                EditRow(S.snoozeIntervalLabel, S.minutesSuffix(snoozeDelay), showArrow = true) {
                                    showSnoozeDelayMenu = true
                                }
                                DropdownMenu(
                                    expanded = showSnoozeDelayMenu,
                                    onDismissRequest = { showSnoozeDelayMenu = false },
                                    containerColor = DarkCard
                                ) {
                                    listOf(5, 10, 15, 20, 30).forEach { mins ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    S.minutesSuffix(mins),
                                                    color = if (snoozeDelay == mins) PrimaryBlue else TextPrimary,
                                                    fontSize = 14.sp
                                                )
                                            },
                                            onClick = { snoozeDelay = mins; showSnoozeDelayMenu = false }
                                        )
                                    }
                                }
                            }
                            EditDivider()
                            Box {
                                EditRow(
                                    S.maxSnoozeCountLabel,
                                    if (maxSnoozeCount == 0) S.unlimited else S.times(maxSnoozeCount),
                                    showArrow = true
                                ) {
                                    showMaxSnoozeMenu = true
                                }
                                DropdownMenu(
                                    expanded = showMaxSnoozeMenu,
                                    onDismissRequest = { showMaxSnoozeMenu = false },
                                    containerColor = DarkCard
                                ) {
                                    listOf(1, 3, 5, 10, 0).forEach { count ->
                                        DropdownMenuItem(
                                            text = {
                                                val label = if (count == 0) S.unlimited else S.times(count)
                                                Text(
                                                    label,
                                                    color = if (maxSnoozeCount == count) PrimaryBlue else TextPrimary,
                                                    fontSize = 14.sp
                                                )
                                            },
                                            onClick = { maxSnoozeCount = count; showMaxSnoozeMenu = false }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (selectedFolderId == null && !isRecurring) {
                        EditDivider()
                        EditToggleRow(S.keepAfterRingingLabel, S.keepAfterRingingSubtitle, keepAfterRinging) {
                            keepAfterRinging = it
                        }
                    }
                }
            }

            if (isEditing && onDelete != null && alarm != null) {
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(48.dp),
                    shape = RoundedCornerShape(NexCornerRadius.control),
                    border = androidx.compose.foundation.BorderStroke(1.dp, DangerRed.copy(alpha = 0.35f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = DangerRed.copy(alpha = 0.08f),
                        contentColor = DangerRed
                    )
                ) {
                    ThemeAssetIcon(
                        asset = LocalThemePack.current.icons.delete,
                        contentDescription = null,
                        tint = DangerRed,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(S.deleteAlarmLabel, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showDeleteConfirm && onDelete != null && alarm != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = DarkSurface,
            shape = RoundedCornerShape(NexCornerRadius.card),
            title = {
                Text(S.deleteAlarmLabel, color = TextPrimary, fontWeight = FontWeight.SemiBold)
            },
            text = {
                Text(
                    if (isAppEnglish) "Delete this alarm permanently?" else "確定要刪除此鬧鐘嗎？",
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(alarm)
                    }
                ) {
                    Text(S.deleteAlarmLabel, color = DangerRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(S.cancel, color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun EditRow(
    label: String,
    value: String,
    showArrow: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 15.sp, color = TextPrimary)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(start = 16.dp)
        ) {
            Text(
                text = value,
                fontSize = 14.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (showArrow) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = TextTertiary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun EditToggleRow(
    label: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(label, fontSize = 15.sp, color = TextPrimary)
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, fontSize = 12.sp, color = TextSecondary)
            }
        }
        NexToggle(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun EditDivider() {
    HorizontalDivider(
        color = DarkBorder.copy(alpha = 0.45f),
        thickness = 0.75.dp,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

private fun getRingtoneDisplayName(context: android.content.Context, ringtoneUri: String): String {
    if (ringtoneUri.isBlank()) return S.ringtoneDefault
    if (ringtoneUri == SILENT_RINGTONE_URI) return S.ringtoneSilent

    val uri = runCatching { Uri.parse(ringtoneUri) }.getOrNull() ?: return S.ringtoneDefault
    val title = runCatching { RingtoneManager.getRingtone(context, uri)?.getTitle(context) }.getOrNull()

    return if (title.isNullOrBlank()) S.ringtoneDefault else title
}
