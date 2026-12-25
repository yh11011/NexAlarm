package com.nexalarm.app.ui.screens

import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nexalarm.app.ui.components.NexTopBar
import com.nexalarm.app.ui.components.WheelPicker
import com.nexalarm.app.ui.components.rememberNotificationPermissionAction
import com.nexalarm.app.ui.theme.*
import com.nexalarm.app.viewmodel.TimerViewModel
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TimerScreen(
    viewModel: TimerViewModel = viewModel(),
    showTopBar: Boolean = true,
) {
    val openMenu = LocalMenuAction.current
    val totalSec by viewModel.totalSeconds.collectAsState()
    val remainingSec by viewModel.remainingSeconds.collectAsState()
    val isRunning by viewModel.isRunning.collectAsState()
    val isFinished by viewModel.isFinished.collectAsState()

    val isSetup = !isRunning && remainingSec == totalSec && !isFinished
    val toggleWithPermission = rememberNotificationPermissionAction { viewModel.toggle() }

    val context = LocalContext.current
    LaunchedEffect(isFinished) {
        if (isFinished) {
            playTimerFinishAlert(context)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (showTopBar) {
            NexTopBar(title = S.timer, onMenuClick = openMenu)
        }

        AnimatedContent(
            targetState = isSetup,
            modifier = Modifier.weight(1f),
            transitionSpec = {
                if (targetState) {
                    (fadeIn(tween(300)) + scaleIn(initialScale = 0.94f, animationSpec = tween(300)))
                        .togetherWith(fadeOut(tween(250)) + scaleOut(targetScale = 1.06f, animationSpec = tween(250)))
                } else {
                    (fadeIn(tween(300)) + scaleIn(initialScale = 1.06f, animationSpec = tween(300)))
                        .togetherWith(fadeOut(tween(250)) + scaleOut(targetScale = 0.94f, animationSpec = tween(250)))
                }
            },
            label = "timerTransition"
        ) { setup ->
            if (setup) {
                TimerSetupContent(
                    totalSec = totalSec,
                    onStart = { hours, minutes, seconds ->
                        val total = hours * 3600 + minutes * 60 + seconds
                        if (total > 0) {
                            viewModel.setDuration(total)
                            toggleWithPermission()
                        }
                    },
                    onPresetSelected = { seconds -> viewModel.setDuration(seconds) }
                )
            } else {
                TimerRunningContent(
                    totalSec = totalSec,
                    remainingSec = remainingSec,
                    isRunning = isRunning,
                    isFinished = isFinished,
                    onToggle = toggleWithPermission,
                    onReset = { viewModel.reset() },
                    onEditDuration = { viewModel.setDuration(it) },
                    onAddOneMinute = { viewModel.addOneMinute() }
                )
            }
        }
    }
}

@Composable
private fun TimerSetupContent(
    totalSec: Int,
    onStart: (hours: Int, minutes: Int, seconds: Int) -> Unit,
    onPresetSelected: (seconds: Int) -> Unit
) {
    var selectedHour by remember(totalSec) { mutableIntStateOf(totalSec / 3600) }
    var selectedMinute by remember(totalSec) { mutableIntStateOf((totalSec % 3600) / 60) }
    var selectedSecond by remember(totalSec) { mutableIntStateOf(totalSec % 60) }
    val currentTotal = selectedHour * 3600 + selectedMinute * 60 + selectedSecond

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WheelPicker(
                        items = (0..23).toList(),
                        selectedItem = selectedHour,
                        onItemSelected = { selectedHour = it },
                        label = S.hourLabel,
                        backgroundColor = DarkBackground,
                        itemHeightDp = 56.dp,
                        selectedFontSize = 48.sp,
                        otherFontSize = 26.sp,
                        showDividers = false,
                        pickerWidth = 88.dp
                    )
                    Text(
                        text = ":",
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Light,
                        color = TextTertiary,
                        modifier = Modifier.padding(horizontal = 4.dp).offset(y = 10.dp)
                    )
                    WheelPicker(
                        items = (0..59).toList(),
                        selectedItem = selectedMinute,
                        onItemSelected = { selectedMinute = it },
                        label = S.minuteLabel,
                        backgroundColor = DarkBackground,
                        itemHeightDp = 56.dp,
                        selectedFontSize = 48.sp,
                        otherFontSize = 26.sp,
                        showDividers = false,
                        pickerWidth = 88.dp
                    )
                    Text(
                        text = ":",
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Light,
                        color = TextTertiary,
                        modifier = Modifier.padding(horizontal = 4.dp).offset(y = 10.dp)
                    )
                    WheelPicker(
                        items = (0..59).toList(),
                        selectedItem = selectedSecond,
                        onItemSelected = { selectedSecond = it },
                        label = S.secondLabel,
                        backgroundColor = DarkBackground,
                        itemHeightDp = 56.dp,
                        selectedFontSize = 48.sp,
                        otherFontSize = 26.sp,
                        showDividers = false,
                        pickerWidth = 88.dp
                    )
                }

                // Balanced 3x2 preset grid so all 6 quick durations are comfortably visible at once
                val haptic = LocalHapticFeedback.current
                val presets = remember {
                    listOf(1 to 60, 5 to 300, 10 to 600, 15 to 900, 30 to 1800, 60 to 3600)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 340.dp)
                        .padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.chunked(3).forEach { rowPresets ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowPresets.forEach { (mins, seconds) ->
                                val isCurrentPreset = currentTotal == seconds
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (isCurrentPreset) AccentDim else DarkSurface.copy(alpha = CurrentThemeVisualSpec.surfaceAlpha))
                                        .border(
                                            width = 1.dp,
                                            color = if (isCurrentPreset) PrimaryBlue else DarkBorder.copy(alpha = 0.5f),
                                            shape = RoundedCornerShape(999.dp)
                                        )
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onPresetSelected(seconds)
                                        }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = S.timerPreset(mins),
                                        fontSize = 13.sp,
                                        fontWeight = if (isCurrentPreset) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isCurrentPreset) PrimaryBlue else TextSecondary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 40.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Button(
                onClick = { onStart(selectedHour, selectedMinute, selectedSecond) },
                enabled = currentTotal > 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(NexCornerRadius.control),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryBlue,
                    contentColor = TextOnPrimary,
                    disabledContainerColor = DarkSurface,
                    disabledContentColor = TextTertiary
                )
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = S.start,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(S.start, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun TimerRunningContent(
    totalSec: Int,
    remainingSec: Int,
    isRunning: Boolean,
    isFinished: Boolean,
    onToggle: () -> Unit,
    onReset: () -> Unit,
    onEditDuration: (Int) -> Unit,
    onAddOneMinute: () -> Unit
) {
    val progress = if (totalSec > 0) remainingSec.toFloat() / totalSec.toFloat() else 1f
    val ringColor = if (isFinished) LapFast else PrimaryBlue
    val trackColor = DarkBorder.copy(alpha = 0.45f)
    var showEditDialog by remember { mutableStateOf(false) }

    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 950, easing = LinearEasing),
        label = "timerProgress"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(284.dp)
                    .drawBehind {
                        val strokeWidth = 7.dp.toPx()
                        val ringRadius = size.minDimension / 2f - strokeWidth / 2f - 4.dp.toPx()
                        val topLeft = Offset(center.x - ringRadius, center.y - ringRadius)
                        val ringSize = Size(ringRadius * 2f, ringRadius * 2f)

                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                            topLeft = topLeft,
                            size = ringSize
                        )

                        val sweepAngle = 360f * animatedProgress
                        if (sweepAngle > 0f) {
                            // Subtle outer ambient halo behind the active progress arc
                            drawArc(
                                color = ringColor.copy(alpha = 0.16f),
                                startAngle = -90f,
                                sweepAngle = sweepAngle,
                                useCenter = false,
                                style = Stroke(width = strokeWidth + 8.dp.toPx(), cap = StrokeCap.Round),
                                topLeft = topLeft,
                                size = ringSize
                            )
                            drawArc(
                                color = ringColor,
                                startAngle = -90f,
                                sweepAngle = sweepAngle,
                                useCenter = false,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                                topLeft = topLeft,
                                size = ringSize
                            )

                            val dotAngleRad = Math.toRadians(-90.0 + 360.0 * animatedProgress)
                            val dotX = center.x + ringRadius * cos(dotAngleRad).toFloat()
                            val dotY = center.y + ringRadius * sin(dotAngleRad).toFloat()
                            drawCircle(
                                color = ringColor,
                                radius = strokeWidth / 2f + 2.dp.toPx(),
                                center = Offset(dotX, dotY)
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = if (!isRunning && !isFinished) {
                        Modifier
                            .clip(RoundedCornerShape(NexCornerRadius.control))
                            .clickable { showEditDialog = true }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    } else {
                        Modifier
                    }
                ) {
                    val typographySpec = LocalThemePack.current.typography
                    Text(
                        text = formatTimer(remainingSec),
                        fontSize = 46.sp,
                        fontFamily = typographySpec.displayFontFamily,
                        fontWeight = typographySpec.clockWeightActive,
                        color = TextPrimary,
                        letterSpacing = typographySpec.clockLetterSpacingSp.sp,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "lnum, tnum")
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = when {
                            isFinished -> S.timeUp
                            !isRunning -> S.tapToEdit
                            else -> formatTotalDuration(totalSec)
                        },
                        fontSize = 13.sp,
                        color = if (isFinished) LapFast else TextSecondary
                    )
                }
            }
        }

        if (isRunning) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(AccentDim)
                        .clickable { onAddOneMinute() }
                        .padding(horizontal = 22.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = S.addOneMinute,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryBlue
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 56.dp, end = 56.dp, top = 8.dp, bottom = 28.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .nexGlassSurface(34.dp, elevated = true)
                    .clickable { onReset() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Stop,
                    contentDescription = S.reset,
                    tint = TextPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(PrimaryBlue)
                    .clickable { onToggle() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isRunning) S.pause else S.start,
                    tint = TextOnPrimary,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }

    if (showEditDialog) {
        TimeEditDialog(
            currentSeconds = totalSec,
            onConfirm = { onEditDuration(it) },
            onDismiss = { showEditDialog = false }
        )
    }
}

@Composable
private fun TimeEditDialog(
    currentSeconds: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedHour by remember { mutableIntStateOf(currentSeconds / 3600) }
    var selectedMinute by remember { mutableIntStateOf((currentSeconds % 3600) / 60) }
    var selectedSecond by remember { mutableIntStateOf(currentSeconds % 60) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(NexCornerRadius.card),
        title = {
            Text(
                S.setTime,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                WheelPicker(
                    items = (0..23).toList(),
                    selectedItem = selectedHour,
                    onItemSelected = { selectedHour = it },
                    label = S.hourLabel,
                    backgroundColor = DarkSurface,
                    pickerWidth = 72.dp
                )
                Text(
                    text = ":",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Light,
                    color = TextSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                WheelPicker(
                    items = (0..59).toList(),
                    selectedItem = selectedMinute,
                    onItemSelected = { selectedMinute = it },
                    label = S.minuteLabel,
                    backgroundColor = DarkSurface,
                    pickerWidth = 72.dp
                )
                Text(
                    text = ":",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Light,
                    color = TextSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                WheelPicker(
                    items = (0..59).toList(),
                    selectedItem = selectedSecond,
                    onItemSelected = { selectedSecond = it },
                    label = S.secondLabel,
                    backgroundColor = DarkSurface,
                    pickerWidth = 72.dp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val total = selectedHour * 3600 + selectedMinute * 60 + selectedSecond
                if (total > 0) onConfirm(total)
                onDismiss()
            }) {
                Text(S.confirm, color = PrimaryBlue, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(S.cancel, color = TextSecondary)
            }
        },
        containerColor = DarkSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextPrimary
    )
}

private fun formatTimer(totalSeconds: Int): String {
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)
}

private fun formatTotalDuration(totalSeconds: Int): String = S.totalDuration(totalSeconds)

private fun playTimerFinishAlert(context: Context) {
    if (com.nexalarm.app.util.FocusModeScheduler.syncIfNeeded(context)) return

    try {
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val ringtone = RingtoneManager.getRingtone(context, uri)
        ringtone?.apply {
            audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            play()
        }
    } catch (_: Exception) { }

    try {
        val vibrator = context.getSystemService(Vibrator::class.java) ?: return
        vibrator.vibrate(
            VibrationEffect.createWaveform(longArrayOf(0, 300, 200, 300), -1)
        )
    } catch (_: Exception) { }
}
