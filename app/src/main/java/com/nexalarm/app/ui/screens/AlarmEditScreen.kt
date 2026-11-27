package com.nexalarm.app.ui.screens

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexalarm.app.data.model.AlarmEntity
import com.nexalarm.app.data.model.FolderEntity
import com.nexalarm.app.ui.components.NexToggle
import com.nexalarm.app.ui.components.WheelPicker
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
    key(alarm) { AlarmEditContent(alarm, isEditing, folders, defaultFolderId, onSave, onBack, onDelete) }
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
    var showFolderPicker by remember { mutableStateOf(false) }
    var showSnoozeDelayMenu by remember { mutableStateOf(false) }
    var showMaxSnoozeMenu by remember { mutableStateOf(false) }

    // 選單只顯示非系統資料夾
    val userFolders = remember(folders) { folders.filter { !it.isSystem } }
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
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        scheduledDate = java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneOffset.UTC).toLocalDate().toString()
                        repeatDays = emptyList()
                        isRecurring = false
                        dateError = false
                    }
                    showDatePicker = false
                }, enabled = state.selectedDateMillis != null) { Text(S.confirm) }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text(S.cancel) } }
        ) { DatePicker(state = state) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 頂部導航列
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack, S.back,
                        tint = TextPrimary, modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    if (isEditing) S.editAlarm else S.newAlarm,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = {
                    val candidate = AlarmEntity(
                            id = alarm?.id ?: 0,
                            hour = hour,
                            minute = minute,
                            title = title,
                            isEnabled = if (selectedFolderId != null) true else alarm?.isEnabled ?: true,
                            scheduledDate = scheduledDate,
                            timePolicy = alarm?.timePolicy ?: "device_local",
                            isRecurring = if (selectedFolderId != null) true else isRecurring,
                            repeatDays = if (isRecurring) repeatDays else emptyList(),
                            folderId = selectedFolderId,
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
                }) {
                    Text(S.save, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = PrimaryBlue)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                // 時間選擇區（滾輪）
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .nexGlassSurface(NexCornerRadius.card, elevated = true)
                        .padding(vertical = 12.dp),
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
                            label = S.hourFullLabel
                        )
                        Text(
                            text = ":",
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Light,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                        WheelPicker(
                            items = (0..59).toList(),
                            selectedItem = minute,
                            onItemSelected = { minute = it },
                            label = S.minuteFullLabel
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // 標題輸入
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = { Text(S.alarmTitleHint, color = TextTertiary) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(NexCornerRadius.control),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = DarkSurface,
                        focusedContainerColor = DarkSurface,
                        unfocusedBorderColor = Color.Transparent,
                        focusedBorderColor = PrimaryBlue,
                        cursorColor = PrimaryBlue,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                Spacer(modifier = Modifier.height(14.dp))

                // 資料夾選擇
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .nexGlassSurface(NexCornerRadius.card)
                        .clickable { showFolderPicker = !showFolderPicker }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 15.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(S.folderLabel, fontSize = 15.sp, color = TextPrimary)
                        Text(
                            (userFolders.find { it.id == selectedFolderId }?.name ?: S.noneLabel) + " >",
                            fontSize = 14.sp,
                            color = TextSecondary
                        )
                    }
                }
                if (showFolderPicker) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .background(DarkCard, RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp))
                            .padding(horizontal = 18.dp, vertical = 8.dp)
                    ) {
                        // 「無」= 一般鬧鐘
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(NexCornerRadius.compact))
                                .clickable { selectedFolderId = null; showFolderPicker = false }
                                .padding(vertical = 10.dp)
                        ) {
                            Text(
                                S.noneLabel,
                                fontSize = 14.sp,
                                color = if (selectedFolderId == null) SecondaryBlue else TextSecondary
                            )
                        }
                        // 只顯示使用者建立的資料夾（不含系統資料夾）
                        userFolders.forEach { f ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(NexCornerRadius.compact))
                                    .clickable { selectedFolderId = f.id; showFolderPicker = false }
                                    .padding(vertical = 10.dp)
                            ) {
                                Text(
                                    f.name,
                                    fontSize = 14.sp,
                                    color = if (selectedFolderId == f.id) SecondaryBlue else TextSecondary
                                )
                            }
                        }
                    }
                }

                // 行程群組可包含每週班表、課表與多段行程。
                Spacer(modifier = Modifier.height(14.dp))
                if (selectedFolderId == null) {
                    EditRow(S.alarmDate, scheduledDate ?: S.nextOccurrence, true) { showDatePicker = true }
                    if (scheduledDate != null) {
                        TextButton(onClick = { scheduledDate = null; dateError = false }) { Text(S.clearDate) }
                    }
                    if (dateError) Text(S.datePassed, color = DangerRed, modifier = Modifier.padding(horizontal = 16.dp))
                }
                EditLabel(S.repeatDaysLabel)
                Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        listOf("一", "二", "三", "四", "五", "六", "日").forEachIndexed { i, lbl ->
                            val day = i + 1
                            val sel = day in repeatDays
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(NexCornerRadius.compact))
                                    .background(if (sel) AccentDim else DarkSurface)
                                    .clickable {
                                        scheduledDate = null
                                        repeatDays = if (day in repeatDays) repeatDays - day else repeatDays + day
                                        isRecurring = repeatDays.isNotEmpty()
                                    }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    lbl, fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (sel) SecondaryBlue else TextSecondary
                                )
                            }
                        }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 設定區塊
                EditLabel(S.settings)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .nexGlassSurface(NexCornerRadius.card)
                ) {
                    EditToggleRow(S.snoozeLabel, S.snoozeSubtitle, snoozeEnabled) { snoozeEnabled = it }
                    EditDiv()
                    // 貪睡間隔 — 點擊展開下拉選單
                    Box {
                        EditRow(S.snoozeIntervalLabel, S.minutesSuffix(snoozeDelay), true) {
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
                                            color = if (snoozeDelay == mins) SecondaryBlue else TextPrimary,
                                            fontSize = 14.sp
                                        )
                                    },
                                    onClick = { snoozeDelay = mins; showSnoozeDelayMenu = false }
                                )
                            }
                        }
                    }
                    EditDiv()
                    EditRow(S.ringtoneLabel, ringtoneTitle, true) {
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
                    EditDiv()
                    // 最多貪睡次數 — 點擊展開下拉選單
                    Box {
                        EditRow(
                            S.maxSnoozeCountLabel,
                            if (maxSnoozeCount == 0) S.unlimited else S.times(maxSnoozeCount),
                            true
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
                                            color = if (maxSnoozeCount == count) SecondaryBlue else TextPrimary,
                                            fontSize = 14.sp
                                        )
                                    },
                                    onClick = { maxSnoozeCount = count; showMaxSnoozeMenu = false }
                                )
                            }
                        }
                    }
                    EditDiv()
                    EditToggleRow(S.keepAfterRingingLabel, S.keepAfterRingingSubtitle, keepAfterRinging) { keepAfterRinging = it }
                    EditDiv()
                    EditToggleRow(S.vibrateOnlyLabel, S.vibrateOnlySubtitle, vibrateOnly) { vibrateOnly = it }
                }

                // 刪除按鈕
                if (isEditing && onDelete != null && alarm != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .background(
                                DangerRed.copy(alpha = 0.1f),
                                RoundedCornerShape(NexCornerRadius.control)
                            )
                            .clickable { onDelete(alarm) }
                            .padding(vertical = 15.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(S.deleteAlarmLabel, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = DangerRed)
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        }

    }
}

@Composable
private fun EditLabel(text: String) {
    Text(
        text, fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.09.sp,
        color = TextTertiary,
        modifier = Modifier.padding(start = 18.dp, bottom = 8.dp)
    )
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
            .padding(horizontal = 18.dp, vertical = 15.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 15.sp, color = TextPrimary)
        Text(if (showArrow) "$value >" else value, fontSize = 14.sp, color = TextSecondary)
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
            .padding(horizontal = 18.dp, vertical = 15.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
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
private fun EditDiv() {
    HorizontalDivider(color = DarkBorder, thickness = 1.dp)
}

private fun getRingtoneDisplayName(context: android.content.Context, ringtoneUri: String): String {
    if (ringtoneUri.isBlank()) return S.ringtoneDefault
    if (ringtoneUri == SILENT_RINGTONE_URI) return S.ringtoneSilent

    val uri = runCatching { Uri.parse(ringtoneUri) }.getOrNull() ?: return S.ringtoneDefault
    val title = runCatching { RingtoneManager.getRingtone(context, uri)?.getTitle(context) }.getOrNull()

    return if (title.isNullOrBlank()) S.ringtoneDefault else title
}
